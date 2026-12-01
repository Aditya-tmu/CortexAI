package ai.cortex.backend.dto;

import java.time.Instant;
import java.util.UUID;

public record NoteResponse(
        UUID id,
        String title,
        String content,
        UUID sourceId,
        String sourceType,
        String originalFilename,
        long chunkCount,
        Instant createdAt,
        Instant updatedAt
) {}
