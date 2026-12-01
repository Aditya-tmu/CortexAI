package ai.cortex.backend.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConversationSummary(
        UUID id,
        String question,
        String answer,
        List<SourceNoteRef> sources,
        Instant createdAt
) {}
