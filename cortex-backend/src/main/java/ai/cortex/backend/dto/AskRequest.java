package ai.cortex.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record AskRequest(
        @NotBlank String question
) {}
