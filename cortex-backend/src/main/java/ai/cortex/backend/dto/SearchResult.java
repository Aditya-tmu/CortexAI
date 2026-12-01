package ai.cortex.backend.dto;

import java.util.UUID;

public record SearchResult(
        UUID noteId,
        String noteTitle,
        UUID chunkId,
        int chunkIndex,
        String chunkText,
        double similarity
) {}
