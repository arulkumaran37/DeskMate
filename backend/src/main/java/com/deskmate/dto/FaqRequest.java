package com.deskmate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FaqRequest(
    @NotBlank(message = "Question is required.")
    @Size(max = 500, message = "Question must be 500 characters or fewer.")
    String question,

    @NotBlank(message = "Answer is required.")
    @Size(max = 5000, message = "Answer must be 5000 characters or fewer.")
    String answer
) {
}
