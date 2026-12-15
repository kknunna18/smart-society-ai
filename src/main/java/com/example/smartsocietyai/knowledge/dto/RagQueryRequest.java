package com.example.smartsocietyai.knowledge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RagQueryRequest(

        @NotBlank
        String conversationId,

        @NotNull
        Long societyId,

        @NotBlank
        @Size(max = 2000)
        String question

) {
}