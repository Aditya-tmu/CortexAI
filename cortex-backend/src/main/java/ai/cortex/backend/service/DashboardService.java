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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class DashboardService {

    private static final int RECENT_NOTES_LIMIT = 6;
    private static final int RECENT_CONVERSATIONS_LIMIT = 4;

    private final UserRepository userRepository;
    private final NoteRepository noteRepository;
    private final NoteChunkRepository noteChunkRepository;
    private final SourceRepository sourceRepository;
    private final ConversationRepository conversationRepository;
    private final NoteService noteService;
    private final RagService ragService;

    public DashboardService(
            UserRepository userRepository,
            NoteRepository noteRepository,
            NoteChunkRepository noteChunkRepository,
            SourceRepository sourceRepository,
            ConversationRepository conversationRepository,
            NoteService noteService,
            RagService ragService) {
        this.userRepository = userRepository;
        this.noteRepository = noteRepository;
        this.noteChunkRepository = noteChunkRepository;
        this.sourceRepository = sourceRepository;
        this.conversationRepository = conversationRepository;
        this.noteService = noteService;
        this.ragService = ragService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        long totalNotes = noteRepository.countByUserId(userId);
        long totalChunks = noteChunkRepository.countByUserId(userId);
        long embeddedChunks = noteChunkRepository.countEmbeddedByUserId(userId);
        long totalSources = sourceRepository.countByUserId(userId);
        long totalQuestions = conversationRepository.countByUserId(userId);

        List<Note> allNotes = noteRepository.findWithSourceByUserIdOrderByCreatedAtDesc(userId);
        List<Note> topNotes = allNotes.size() > RECENT_NOTES_LIMIT
                ? allNotes.subList(0, RECENT_NOTES_LIMIT)
                : allNotes;
        List<NoteResponse> recentNotes = noteService.toResponsesWithChunkCounts(topNotes);
        List<ConversationSummary> recentConversations = ragService.getHistory(userId, RECENT_CONVERSATIONS_LIMIT);

        return new DashboardResponse(
                user.getDisplayName(),
                user.getEmail(),
                user.getPlanTier(),
                totalNotes,
                totalChunks,
                embeddedChunks,
                totalSources,
                totalQuestions,
                recentNotes,
                recentConversations
        );
    }
}
