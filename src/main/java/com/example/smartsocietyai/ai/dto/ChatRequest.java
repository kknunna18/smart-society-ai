package com.example.smartsocietyai.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(

        String conversationId,
        @NotBlank(message = "Message is required")
        @Size(max = 4000, message = "Message is too long")
        String message

) {
}
