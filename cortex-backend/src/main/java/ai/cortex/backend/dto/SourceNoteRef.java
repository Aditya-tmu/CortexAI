package ai.cortex.backend.dto;

import java.util.UUID;

public record SourceNoteRef(
        UUID id,
        String title
) {}
