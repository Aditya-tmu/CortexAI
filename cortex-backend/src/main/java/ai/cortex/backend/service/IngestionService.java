package ai.cortex.backend.service;

import ai.cortex.backend.dto.NoteResponse;
import ai.cortex.backend.ingestion.TesseractOcrExtractor;
import ai.cortex.backend.ingestion.TikaExtractor;
import ai.cortex.backend.ingestion.WhisperTranscriber;
import ai.cortex.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class IngestionService {

    private static final Set<String> SUPPORTED_TYPES = Set.of("pdf", "image", "audio");

    private final TikaExtractor tikaExtractor;
    private final TesseractOcrExtractor tesseractOcrExtractor;
    private final WhisperTranscriber whisperTranscriber;
    private final SupabaseStorageClient supabaseStorageClient;
    private final NoteService noteService;
    private final UserRepository userRepository;

    public IngestionService(
            TikaExtractor tikaExtractor,
            TesseractOcrExtractor tesseractOcrExtractor,
            WhisperTranscriber whisperTranscriber,
            SupabaseStorageClient supabaseStorageClient,
            NoteService noteService,
            UserRepository userRepository) {
        this.tikaExtractor = tikaExtractor;
        this.tesseractOcrExtractor = tesseractOcrExtractor;
        this.whisperTranscriber = whisperTranscriber;
        this.supabaseStorageClient = supabaseStorageClient;
        this.noteService = noteService;
        this.userRepository = userRepository;
    }

    public NoteResponse ingest(UUID userId, MultipartFile file, String type, String title) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uploaded file must not be empty");
        }

        String normalizedType = normalizeAndValidateType(type);
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found");
        }

        byte[] bytes = readBytes(file);
        String originalFilename = file.getOriginalFilename();
        String extractedText = extractText(normalizedType, bytes, originalFilename, file.getContentType());

        if (extractedText == null || extractedText.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "No text could be extracted from the uploaded " + normalizedType + " file");
        }

        String storageUrl;
        try {
            storageUrl = supabaseStorageClient.upload(userId, originalFilename, file.getContentType(), bytes);
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Failed to upload file to storage: " + ex.getMessage(),
                    ex);
        }

        return noteService.createIngestedNote(
                userId, normalizedType, originalFilename, storageUrl, extractedText, title);
    }

    private String extractText(String type, byte[] bytes, String filename, String contentType) {
        try {
            return switch (type) {
                case "pdf" -> tikaExtractor.extract(bytes, filename);
                case "image" -> tesseractOcrExtractor.extract(bytes);
                case "audio" -> whisperTranscriber.transcribe(bytes, filename, contentType);
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported type: " + type);
            };
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Failed to extract text from " + type + ": " + ex.getMessage(),
                    ex);
        }
    }

    private static String normalizeAndValidateType(String type) {
        if (type == null || type.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter 'type' is required (pdf, image, audio)");
        }
        String normalized = type.trim().toLowerCase(Locale.ROOT);
        if (!SUPPORTED_TYPES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported upload type '" + type + "'. Expected one of: pdf, image, audio");
        }
        return normalized;
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failed to read uploaded file", ex);
        }
    }
}
