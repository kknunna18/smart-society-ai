package com.example.smartsocietyai.ai.voice;

import com.example.smartsocietyai.ai.conversation.service.AiConversationService;
import com.example.smartsocietyai.ai.dto.ChatRequest;
import com.example.smartsocietyai.ai.service.AIService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceAgentOrchestrator {
    private final AiConversationService conversations;
    private final AIService aiService;

    public VoiceAgentResult handle(String suppliedConversationId, Long societyId,
                                   String question, String authorizationHeader) {
        conversations.validateSocietyAccess(societyId);
        String conversationId = suppliedConversationId == null || suppliedConversationId.isBlank()
                ? UUID.randomUUID().toString() : suppliedConversationId.trim();

        long started = System.nanoTime();
        try {
            String answer = aiService.chat(
                    new ChatRequest(conversationId, societyId, question), authorizationHeader);
            // Full voice turns are persisted from Realtime transcription events via /message.
            // Do not save this tool request/response as a second, duplicate transcript exchange.
            return new VoiceAgentResult(conversationId, answer);
        } finally {
            log.info("Voice tool request completed. SocietyId={}, ConversationId={}, DurationMs={}",
                    societyId, conversationId, (System.nanoTime() - started) / 1_000_000);
        }
    }

    public record VoiceAgentResult(String conversationId, String answer) { }
}