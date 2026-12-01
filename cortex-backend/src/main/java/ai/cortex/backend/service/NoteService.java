package ai.cortex.backend.service;

import ai.cortex.backend.dto.CreateNoteRequest;
import ai.cortex.backend.dto.NoteResponse;
import ai.cortex.backend.entity.Note;
import ai.cortex.backend.entity.Source;
import ai.cortex.backend.entity.User;
import ai.cortex.backend.repository.NoteChunkRepository;
import ai.cortex.backend.repository.NoteRepository;
import ai.cortex.backend.repository.SourceRepository;
import ai.cortex.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class NoteService {

    private static final int AUTO_TITLE_MAX_LENGTH = 60;

    private final NoteRepository noteRepository;
    private final NoteChunkRepository noteChunkRepository;
    private final SourceRepository sourceRepository;
    private final UserRepository userRepository;
    private final EmbeddingService embeddingService;

    public NoteService(
            NoteRepository noteRepository,
            NoteChunkRepository noteChunkRepository,
            SourceRepository sourceRepository,
            UserRepository userRepository,
            EmbeddingService embeddingService) {
        this.noteRepository = noteRepository;
        this.noteChunkRepository = noteChunkRepository;
        this.sourceRepository = sourceRepository;
        this.userRepository = userRepository;
        this.embeddingService = embeddingService;
    }

    @Transactional
    public NoteResponse createNote(UUID userId, CreateNoteRequest request) {
        return saveNoteWithChunks(userId, null, request.title(), request.content());
    }

    @Transactional
    public NoteResponse createIngestedNote(
            UUID userId,
            String sourceType,
            String originalFilename,
            String storageUrl,
            String extractedText,
            String title) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        Source source = new Source();
        source.setUser(user);
        source.setType(sourceType);
        source.setOriginalFilename(originalFilename);
        source.setStorageUrl(storageUrl);
        source.setRawText(extractedText);
        Source savedSource = sourceRepository.save(source);

        String fallbackTitle = (title != null && !title.isBlank()) ? title : originalFilename;
        return saveNoteWithChunks(user, savedSource, fallbackTitle, extractedText);
    }

    private NoteResponse saveNoteWithChunks(UUID userId, Source source, String rawTitle, String rawContent) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        return saveNoteWithChunks(user, source, rawTitle, rawContent);
    }

    private NoteResponse saveNoteWithChunks(User user, Source source, String rawTitle, String rawContent) {
        String content = rawContent.trim();
        String title = resolveTitle(rawTitle, content);

        Note note = new Note();
        note.setUser(user);
        note.setSource(source);
        note.setTitle(title);
        note.setContent(content);

        // Flush first so the parent row exists before native chunk inserts reference note_id.
        Note saved = noteRepository.saveAndFlush(note);
        int chunkCount = embeddingService.embedAndStoreChunks(saved);

        return toResponse(saved, chunkCount);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listNotes(UUID userId) {
        List<Note> notes = noteRepository.findWithSourceByUserIdOrderByCreatedAtDesc(userId);
        return toResponsesWithChunkCounts(notes);
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> toResponsesWithChunkCounts(List<Note> notes) {
        if (notes.isEmpty()) {
            return List.of();
        }

        List<UUID> noteIds = notes.stream().map(Note::getId).toList();
        Map<UUID, Long> chunkCounts = new HashMap<>();
        for (Object[] row : noteChunkRepository.countByNoteIds(noteIds)) {
            chunkCounts.put((UUID) row[0], ((Number) row[1]).longValue());
        }

        return notes.stream()
                .map(note -> toResponse(note, chunkCounts.getOrDefault(note.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public NoteResponse getNote(UUID userId, UUID noteId) {
        Note note = findOwnedNote(userId, noteId);
        long chunkCount = noteChunkRepository.findByNoteIdOrderByChunkIndexAsc(note.getId()).size();
        return toResponse(note, chunkCount);
    }

    @Transactional
    public void deleteNote(UUID userId, UUID noteId) {
        Note note = findOwnedNote(userId, noteId);
        noteRepository.delete(note);
    }

    private Note findOwnedNote(UUID userId, UUID noteId) {
        return noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
    }

    private String resolveTitle(String rawTitle, String content) {
        if (rawTitle != null && !rawTitle.isBlank()) {
            return rawTitle.trim();
        }
        String firstLine = content.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .findFirst()
                .orElse("Untitled Note");
        if (firstLine.length() <= AUTO_TITLE_MAX_LENGTH) {
            return firstLine;
        }
        return firstLine.substring(0, AUTO_TITLE_MAX_LENGTH - 3).trim() + "...";
    }

    private NoteResponse toResponse(Note note, long chunkCount) {
        Source source = note.getSource();
        UUID sourceId = source != null ? source.getId() : null;
        String sourceType = source != null ? source.getType() : "text";
        String originalFilename = source != null ? source.getOriginalFilename() : null;
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                sourceId,
                sourceType,
                originalFilename,
                chunkCount,
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
