package ai.cortex.backend.dto;

import java.util.List;

public record DashboardResponse(
        String displayName,
        String email,
        String planTier,
        long totalNotes,
        long totalChunks,
        long embeddedChunks,
        long totalSources,
        long totalQuestions,
        List<NoteResponse> recentNotes,
        List<ConversationSummary> recentConversations
) {}
