package ai.cortex.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateNoteRequest(
        @Size(max = 255) String title,
        @NotBlank String content
) {}
