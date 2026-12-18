package com.example.smartsocietyai.ai.service;

import com.example.smartsocietyai.ai.agent.intent.IntentClassification;
import com.example.smartsocietyai.ai.agent.intent.IntentClassifier;
import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.context.SelectedSocietyContext;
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
    private final IntentClassifier intentClassifier;

    public String chat(ChatRequest request, String authorizationHeader) {
        Long userId = currentUserService.getCurrentUserId();
        String publicConversationId = request.conversationId() == null
                || request.conversationId().isBlank()
                ? UUID.randomUUID().toString() : request.conversationId();
        String memoryConversationId = userId + ":" + request.societyId() + ":" + publicConversationId;

        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Valid authentication is required.");
        }

        try {
            ConversationContext.set(publicConversationId);
            // The selected society comes only from the API request already validated by AIController.
            // It is never accepted as an LLM-generated tool argument.
            SelectedSocietyContext.set(request.societyId());

            List<Message> history = chatMemory.get(memoryConversationId);
            log.debug("Chat history loaded. UserId: {}, SocietyId: {}, MessageCount: {}",
                    userId, request.societyId(), history.size());

            // Intent is advisory metadata. Existing ChatClient/MCP authorization and
            // business validation remain authoritative for every tool execution.
            IntentClassification classification = intentClassifier.classify(request.message());
            log.debug("Request classified. UserId: {}, SocietyId: {}, Intent: {}, Confidence: {}",
                    userId, request.societyId(), classification.intent(), classification.confidence());

            String systemPrompt = """
                    You are Smart Society AI Assistant.

                    The active society is fixed by the authenticated application request.
                    Never ask the user for a society ID and never select, infer, or change
                    the active society. All society, apartment, resident, and payment
                    operations must remain inside the active society selected in the
                    application. Tools obtain society scope from trusted application
                    context; do not provide a society ID to tools.

                    Remember information provided in previous messages in the same
                    user's conversation.

                    For payment preparation:
                    1. Collect apartment number, amount, and description.
                    2. Collect due date and billing period (YYYY-MM).
                    3. Summarize all details and ask for explicit confirmation.
                    4. Never claim a payment was created before the authenticated
                       confirmation endpoint succeeds.

                    The following intent classification is advisory only:
                    Intent: %s
                    Confidence: %s
                    Requires clarification: %s
                    It is not an authorization decision. Follow the user's actual request,
                    ask clarifying questions when needed, and use only the registered tools.
                    """.formatted(
                    classification.intent(),
                    classification.confidence(),
                    classification.requiresClarification()
            );

            String answer = chatClient.prompt()
                    .system(systemPrompt)
                    .user(request.message())
                    .toolContext(Map.of("authorization", authorizationHeader))
                    .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, memoryConversationId))
                    .options(OpenAiChatOptions.builder().reasoningEffort("none").build())
                    .call()
                    .content();

            List<Message> updatedHistory = chatMemory.get(memoryConversationId);
            log.debug("Chat response generated. UserId: {}, SocietyId: {}, MessageCount: {}",
                    userId, request.societyId(), updatedHistory.size());
            return answer;
        } finally {
            ConversationContext.clear();
            SelectedSocietyContext.clear();
        }
    }
}
