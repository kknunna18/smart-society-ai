package com.example.smartsocietyai.knowledge.dto;

import java.util.List;

public record RagQueryResponse(
        String answer,
        List<String> sourceDocuments
) {
}
