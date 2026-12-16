
package com.example.smartsocietyai.ai.controller;

import com.example.smartsocietyai.ai.dto.ChatRequest;
import com.example.smartsocietyai.ai.dto.ChatResponse;
import com.example.smartsocietyai.ai.service.AIService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final AIService aiService;

    @PostMapping("/chat")
    public ChatResponse chat(
            @Valid @RequestBody ChatRequest request,
            HttpServletRequest httpRequest) {

        String authorization =
                httpRequest.getHeader("Authorization");

        if (authorization == null
                || !authorization.startsWith("Bearer ")
                || authorization.length() <= 7) {

            throw new AccessDeniedException(
                    "Valid authentication is required."
            );
        }

        String conversationId = request.conversationId();

        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        ChatRequest updatedRequest = new ChatRequest(
                conversationId,
                request.societyId(),
                request.message()
        );

        String answer = aiService.chat(
                updatedRequest,
                authorization
        );

        return new ChatResponse(conversationId, answer);
    }
}
