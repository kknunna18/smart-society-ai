package com.example.smartsocietyai.ai.controller;


import com.example.smartsocietyai.ai.dto.ChatRequest;
import com.example.smartsocietyai.ai.dto.ChatResponse;
import com.example.smartsocietyai.ai.service.AIService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
public class AIController {

    private final AIService aiService;
    private final ChatMemory chatMemory;

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {

        String conversationId = request.conversationId();

        // Generate ID for the first message
        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        List<Message> messages = chatMemory.get(conversationId);

        messages.forEach(message ->
                log.info("Conversation history: {}", message.getText())
        );

        String answer = aiService.chat(
                new ChatRequest(conversationId,
                request.message())
        );

        return new ChatResponse(conversationId, answer);
    }
}

