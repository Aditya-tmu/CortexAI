package ai.cortex.backend.dto;

import java.util.List;
import java.util.UUID;

public record AskResponse(
        UUID conversationId,
        String question,
        String answer,
        List<SourceNoteRef> sources,
        String provider
) {}
