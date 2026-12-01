package ai.cortex.backend.service;

import ai.cortex.backend.dto.ConversationSummary;
import ai.cortex.backend.dto.DashboardResponse;
import ai.cortex.backend.dto.NoteResponse;
import ai.cortex.backend.entity.Note;
import ai.cortex.backend.entity.User;
import ai.cortex.backend.repository.ConversationRepository;
import ai.cortex.backend.repository.NoteChunkRepository;
import ai.cortex.backend.repository.NoteRepository;
import ai.cortex.backend.repository.SourceRepository;
import ai.cortex.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private NoteChunkRepository noteChunkRepository;
    @Mock
    private SourceRepository sourceRepository;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private NoteService noteService;
    @Mock
    private RagService ragService;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void getDashboardAggregatesUserMetricsAndRecentActivity() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setDisplayName("Aditya");
        user.setEmail("aditya@example.com");
        user.setPlanTier("free");

        Note note = new Note();
        note.setId(UUID.randomUUID());

        NoteResponse recentNote = new NoteResponse(
                note.getId(), "Architecture", "Content", null, "text", null, 2, Instant.now(), Instant.now());
        ConversationSummary recentConv = new ConversationSummary(
                UUID.randomUUID(), "What is Cortex?", "A PKM platform.", List.of(), Instant.now());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(noteRepository.countByUserId(userId)).thenReturn(5L);
        when(noteChunkRepository.countByUserId(userId)).thenReturn(12L);
        when(noteChunkRepository.countEmbeddedByUserId(userId)).thenReturn(11L);
        when(sourceRepository.countByUserId(userId)).thenReturn(2L);
        when(conversationRepository.countByUserId(userId)).thenReturn(4L);
        when(noteRepository.findWithSourceByUserIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(note));
        when(noteService.toResponsesWithChunkCounts(List.of(note))).thenReturn(List.of(recentNote));
        when(ragService.getHistory(userId, 4)).thenReturn(List.of(recentConv));

        DashboardResponse response = dashboardService.getDashboard(userId);

        assertThat(response.displayName()).isEqualTo("Aditya");
        assertThat(response.totalNotes()).isEqualTo(5L);
        assertThat(response.totalChunks()).isEqualTo(12L);
        assertThat(response.embeddedChunks()).isEqualTo(11L);
        assertThat(response.totalSources()).isEqualTo(2L);
        assertThat(response.totalQuestions()).isEqualTo(4L);
        assertThat(response.recentNotes()).containsExactly(recentNote);
        assertThat(response.recentConversations()).containsExactly(recentConv);
    }
}
