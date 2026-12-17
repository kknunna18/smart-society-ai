
package com.example.smartsocietyai.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ChatRequest(

        @Size(max = 100, message = "Conversation ID is too long")
        String conversationId,

        @NotNull(message = "Society ID is required")
        @Positive(message = "Society ID must be positive")
        Long societyId,

        @NotBlank(message = "Message is required")
        @Size(max = 4000, message = "Message is too long")
        String message

) {
}
