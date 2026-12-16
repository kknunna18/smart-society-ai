package com.example.smartsocietyai.knowledge.controller;

import com.example.smartsocietyai.knowledge.dto.RagQueryRequest;
import com.example.smartsocietyai.knowledge.dto.RagQueryResponse;
import com.example.smartsocietyai.knowledge.service.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeQueryController {

    private final RagService ragService;

    @PostMapping("/ask")
    public ResponseEntity<RagQueryResponse> askQuestion(
            @Valid @RequestBody RagQueryRequest request) {

        RagQueryResponse response =
                ragService.askQuestion(
                        request.conversationId(),
                        request.societyId(),
                        request.question()
                );

        return ResponseEntity.ok(response);
    }
}