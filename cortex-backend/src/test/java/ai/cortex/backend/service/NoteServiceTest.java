package ai.cortex.backend.service;

import ai.cortex.backend.dto.CreateNoteRequest;
import ai.cortex.backend.dto.NoteResponse;
import ai.cortex.backend.entity.Note;
import ai.cortex.backend.entity.NoteChunk;
import ai.cortex.backend.entity.User;
import ai.cortex.backend.repository.NoteChunkRepository;
import ai.cortex.backend.repository.NoteRepository;
import ai.cortex.backend.repository.SourceRepository;
import ai.cortex.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock
    private NoteRepository noteRepository;
    @Mock
    private NoteChunkRepository noteChunkRepository;
    @Mock
    private SourceRepository sourceRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmbeddingService embeddingService;

    @InjectMocks
    private NoteService noteService;

    @Test
    void createNoteSavesNoteGeneratesAutoTitleAndEmbedsChunks() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(noteRepository.saveAndFlush(any(Note.class))).thenAnswer(inv -> {
            Note n = inv.getArgument(0);
            n.setId(UUID.randomUUID());
            n.setCreatedAt(Instant.now());
            n.setUpdatedAt(Instant.now());
            return n;
        });
        when(embeddingService.embedAndStoreChunks(any(Note.class))).thenReturn(2);

        NoteResponse response = noteService.createNote(
                userId, new CreateNoteRequest("  ", "First line becomes title\nSecond line body"));

        assertThat(response.title()).isEqualTo("First line becomes title");
        assertThat(response.chunkCount()).isEqualTo(2);
        verify(embeddingService).embedAndStoreChunks(any(Note.class));
    }

    @Test
    void listNotesUsesBatchChunkCounts() {
        UUID userId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        Note note = new Note();
        note.setId(noteId);
        note.setTitle("Test");
        note.setContent("Body");
        note.setCreatedAt(Instant.now());
        note.setUpdatedAt(Instant.now());

        when(noteRepository.findWithSourceByUserIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(note));
        when(noteChunkRepository.countByNoteIds(List.of(noteId)))
                .thenReturn(Collections.singletonList(new Object[]{noteId, 3L}));

        List<NoteResponse> notes = noteService.listNotes(userId);

        assertThat(notes).hasSize(1);
        assertThat(notes.get(0).chunkCount()).isEqualTo(3L);
        assertThat(notes.get(0).sourceType()).isEqualTo("text");
    }

    @Test
    void getNoteThrowsNotFoundWhenNotOwned() {
        UUID userId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        when(noteRepository.findByIdAndUserId(noteId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.getNote(userId, noteId))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deleteNoteDeletesOwnedNote() {
        UUID userId = UUID.randomUUID();
        UUID noteId = UUID.randomUUID();
        Note note = new Note();
        note.setId(noteId);

        when(noteRepository.findByIdAndUserId(noteId, userId)).thenReturn(Optional.of(note));

        noteService.deleteNote(userId, noteId);

        verify(noteRepository).delete(note);
    }
}
