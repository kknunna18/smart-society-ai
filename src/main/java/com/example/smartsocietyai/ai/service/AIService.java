
package com.example.smartsocietyai.ai.service;

import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.dto.ChatRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class AIService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public AIService(
            ChatClient chatClient,
            ChatMemory chatMemory) {

        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
    }

    public String chat(ChatRequest request) {

        String conversationId =
                request.conversationId() == null
                        || request.conversationId().isBlank()
                        ? UUID.randomUUID().toString()
                        : request.conversationId();


        try {
            ConversationContext.set(conversationId);
            // Check previous conversation messages
            List<Message> history = chatMemory.get(conversationId);

            log.info("========== CHAT MEMORY DEBUG ==========");
            log.info("Conversation ID: {}", conversationId);
            log.info("History before request: {}", history.size());

            for (Message historyMessage : history) {
                log.info("Role: {}, Message: {}",
                        historyMessage.getMessageType(),
                        historyMessage.getText());
            }

            log.info("=======================================");

            String answer = chatClient.prompt()

                    .system("""
                            You are Smart Society AI Assistant.
                            
                            Remember information provided in previous messages
                            in the same conversation.
                            
                            For payment creation:
                            1. Collect apartment number.
                            2. Collect payment amount.
                            3. Collect description.
                            4. Collect due date.
                            5. Summarize all details.
                            6. Ask for explicit confirmation.
                            7. Create payment only after confirmation.
                            """)

                    .user(request.message())

                    .advisors(advisor -> advisor.param(
                            ChatMemory.CONVERSATION_ID,
                            conversationId
                    ))

                    .options(
                            OpenAiChatOptions.builder()
                                    .reasoningEffort("none")
                                    .build()
                    )

                    // SocietyAiTools is already registered
                    // through AIConfig.defaultTools()
                    .call()
                    .content();

            // Check history after response
            List<Message> updatedHistory = chatMemory.get(conversationId);

            log.info("History after request: {}", updatedHistory.size());

            return answer;
        } finally {
            ConversationContext.clear();
        }
    }
}