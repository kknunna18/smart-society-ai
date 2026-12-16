package com.example.smartsocietyai.ai.service;

import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.dto.ChatRequest;
import com.example.smartsocietyai.common.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final CurrentUserService currentUserService;

    public String chat(ChatRequest request, String authorizationHeader) {
        Long userId = currentUserService.getCurrentUserId();
        String publicConversationId = request.conversationId() == null
                || request.conversationId().isBlank()
                ? UUID.randomUUID().toString()
                : request.conversationId();

        // ChatMemory IDs are user-scoped; a different user cannot reuse another user's history.
        String memoryConversationId = userId + ":" + publicConversationId;

        try {
            // Business confirmation records continue to use the public conversation ID.
            ConversationContext.set(publicConversationId);

            List<Message> history = chatMemory.get(memoryConversationId);
            log.debug("Chat history loaded. UserId: {}, MessageCount: {}", userId, history.size());

            String answer = chatClient.prompt()
                    .system("""
                            You are Smart Society AI Assistant.
                            
                            Remember information provided in previous messages
                            in the same user's conversation.
                            
                            For payment creation:
                            1. Collect apartment number and society ID.
                            2. Collect payment amount.
                            3. Collect description.
                            4. Collect due date and billing period (YYYY-MM).
                            5. Summarize all details.
                            6. Ask for explicit confirmation.
                            7. Never claim a payment was created before the authenticated
                               confirmation endpoint succeeds.
                            """)
                    .user(request.message())
                    .toolContext(Map.of("authorization", authorizationHeader))
                    .advisors(advisor -> advisor.param(
                            ChatMemory.CONVERSATION_ID, memoryConversationId))
                    .options(OpenAiChatOptions.builder()
                            .reasoningEffort("none")
                            .build())
                    .call()
                    .content();

            List<Message> updatedHistory = chatMemory.get(memoryConversationId);
            log.debug("Chat response generated. UserId: {}, MessageCount: {}",
                    userId, updatedHistory.size());
            return answer;
        } finally {
            ConversationContext.clear();
        }
    }
}
