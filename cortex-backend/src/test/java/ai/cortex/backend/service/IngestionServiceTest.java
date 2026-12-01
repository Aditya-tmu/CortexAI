package ai.cortex.backend.service;

import ai.cortex.backend.dto.NoteResponse;
import ai.cortex.backend.ingestion.TesseractOcrExtractor;
import ai.cortex.backend.ingestion.TikaExtractor;
import ai.cortex.backend.ingestion.WhisperTranscriber;
import ai.cortex.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestionServiceTest {

    @Mock
    private TikaExtractor tikaExtractor;
    @Mock
    private TesseractOcrExtractor tesseractOcrExtractor;
    @Mock
    private WhisperTranscriber whisperTranscriber;
    @Mock
    private SupabaseStorageClient supabaseStorageClient;
    @Mock
    private NoteService noteService;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private IngestionService ingestionService;

    @Test
    void ingestPdfExtractsUploadsAndCreatesNote() {
        UUID userId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        UUID sourceId = UUID.randomUUID();
        byte[] content = "dummy pdf bytes".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", content);

        when(userRepository.existsById(userId)).thenReturn(true);
        when(tikaExtractor.extract(content, "notes.pdf")).thenReturn("Extracted PDF text");
        when(supabaseStorageClient.upload(userId, "notes.pdf", "application/pdf", content))
                .thenReturn("cortex-uploads/path/notes.pdf");
        when(noteService.createIngestedNote(
                userId, "pdf", "notes.pdf", "cortex-uploads/path/notes.pdf", "Extracted PDF text", null))
                .thenReturn(new NoteResponse(
                        noteId, "notes.pdf", "Extracted PDF text", sourceId, "pdf", "notes.pdf", 1, Instant.now(), Instant.now()));

        NoteResponse response = ingestionService.ingest(userId, file, "PDF", null);

        assertThat(response.id()).isEqualTo(noteId);
        assertThat(response.sourceId()).isEqualTo(sourceId);
        verify(tikaExtractor).extract(content, "notes.pdf");
    }

    @Test
    void ingestImageRoutesToTesseract() {
        UUID userId = UUID.randomUUID();
        byte[] imgBytes = new byte[]{1, 2, 3};
        MockMultipartFile file = new MockMultipartFile("file", "shot.png", "image/png", imgBytes);

        when(userRepository.existsById(userId)).thenReturn(true);
        when(tesseractOcrExtractor.extract(imgBytes)).thenReturn("OCR text");
        when(supabaseStorageClient.upload(userId, "shot.png", "image/png", imgBytes)).thenReturn(null);
        when(noteService.createIngestedNote(userId, "image", "shot.png", null, "OCR text", "Screenshot"))
                .thenReturn(new NoteResponse(
                        UUID.randomUUID(), "Screenshot", "OCR text", UUID.randomUUID(), "image", "shot.png", 1, Instant.now(), Instant.now()));

        NoteResponse response = ingestionService.ingest(userId, file, "image", "Screenshot");

        assertThat(response.title()).isEqualTo("Screenshot");
        verify(tesseractOcrExtractor).extract(imgBytes);
    }

    @Test
    void ingestAudioRoutesToWhisper() {
        UUID userId = UUID.randomUUID();
        byte[] audioBytes = new byte[]{4, 5, 6};
        MockMultipartFile file = new MockMultipartFile("file", "memo.mp3", "audio/mpeg", audioBytes);

        when(userRepository.existsById(userId)).thenReturn(true);
        when(whisperTranscriber.transcribe(audioBytes, "memo.mp3", "audio/mpeg")).thenReturn("Voice transcript");
        when(supabaseStorageClient.upload(userId, "memo.mp3", "audio/mpeg", audioBytes)).thenReturn(null);
        when(noteService.createIngestedNote(userId, "audio", "memo.mp3", null, "Voice transcript", null))
                .thenReturn(new NoteResponse(
                        UUID.randomUUID(), "memo.mp3", "Voice transcript", UUID.randomUUID(), "audio", "memo.mp3", 1, Instant.now(), Instant.now()));

        NoteResponse response = ingestionService.ingest(userId, file, "audio", null);

        assertThat(response.content()).isEqualTo("Voice transcript");
        verify(whisperTranscriber).transcribe(audioBytes, "memo.mp3", "audio/mpeg");
    }

    @Test
    void ingestRejectsUnsupportedTypeAndEmptyExtractedText() {
        UUID userId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile("file", "doc.txt", "text/plain", "hi".getBytes());

        assertThatThrownBy(() -> ingestionService.ingest(userId, file, "video", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        MockMultipartFile emptyPdf = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[]{1});
        when(userRepository.existsById(userId)).thenReturn(true);
        when(tikaExtractor.extract(new byte[]{1}, "empty.pdf")).thenReturn("   ");

        assertThatThrownBy(() -> ingestionService.ingest(userId, emptyPdf, "pdf", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY));
    }
}
