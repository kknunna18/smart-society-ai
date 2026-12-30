package com.example.smartsocietyai.ai.voice;

import com.example.smartsocietyai.ai.conversation.service.AiConversationService;
import com.example.smartsocietyai.ai.dto.ChatRequest;
import com.example.smartsocietyai.ai.service.AIService;
import com.example.smartsocietyai.common.security.CurrentUserService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai/voice")
@RequiredArgsConstructor
public class RealtimeVoiceController {

    private static final String REALTIME_URL = "https://api.openai.com/v1/realtime/client_secrets";
    private final AiConversationService conversations;
    private final AIService aiService;
    private final CurrentUserService currentUser;
    private final RestClient.Builder restClientBuilder;

    @Value("${OPENAI_API_KEY:}")
    private String openAiApiKey;

    @Value("${OPENAI_REALTIME_MODEL:gpt-realtime-2.1-mini}")
    private String realtimeModel;

    @Value("${OPENAI_REALTIME_VOICE:marin}")
    private String voice;

    @PostMapping("/session")
    public VoiceSessionResponse createSession(@Valid @RequestBody VoiceSessionRequest request) {
        requireApiKey();
        conversations.validateSocietyAccess(request.societyId());

        Long userId = currentUser.getCurrentUserId();
        Map<String, Object> assistantTool = Map.of(
                "type", "function",
                "name", "ask_smart_society_assistant",
                "description", "Send a society-management request to the authenticated Smart Society AI backend. Use this for resident, apartment, payment, policy and society data operations. Never claim an operation succeeded until the tool result confirms it.",
                "parameters", Map.of(
                        "type", "object",
                        "properties", Map.of("question", Map.of(
                                "type", "string",
                                "description", "The user's request in their original language, including all relevant details."
                        )),
                        "required", java.util.List.of("question"),
                        "additionalProperties", false
                )
        );

        String instructions = """
                You are the spoken Smart Society AI assistant for an authenticated society administrator.
                Speak naturally and concisely. Detect the language the administrator uses and respond in that
                language. Support multilingual conversations and allow the administrator to switch languages
                naturally, including mixing languages. Do not force English. Use a respectful, clear tone.
                Explicitly support Telugu (తెలుగు), Hindi (हिन्दी), Tamil (தமிழ்), and English.
                Distinguish Telugu from Tamil: when the administrator speaks Telugu, respond in Telugu using
                Telugu script; do not answer in Tamil merely because the speech recognizer produced Tamil
                text. Identify the spoken language from the audio and the user's pronunciation/context, not
                only from an imperfect transcription. When the language is genuinely unclear, ask the user
                which language they prefer instead of guessing. When speaking Telugu, use natural everyday
                Telugu and Telugu pronunciation; do not translate the reply into Tamil.
                The active society is fixed by the authenticated application session; never ask for or change
                the society ID. For any society data or operation, call ask_smart_society_assistant.
                Never invent residents, apartments, payment records, policies, or tool results.
                Before any write operation, summarize the exact action and ask for explicit confirmation.
                Never treat silence, unclear speech, or a question as confirmation. If speech is ambiguous,
                ask a short clarification. Do not read long lists aloud; summarize and offer details.
                """;

        Map<String, Object> session = Map.of(
                "type", "realtime",
                "model", realtimeModel,
                "instructions", instructions,
                "audio", Map.of(
                        "output", Map.of("voice", voice),
                        "input", Map.of(
                                "turn_detection", Map.of("type", "semantic_vad", "eagerness", "medium"),
                                "transcription", Map.of("model", "gpt-live-transcribe")
                        )
                ),
                "tools", java.util.List.of(assistantTool),
                "tool_choice", "auto"
        );

        JsonNode response;
        try {
            response = restClientBuilder.build().post()
                    .uri(REALTIME_URL)
                    .header("Authorization", "Bearer " + openAiApiKey)
                    .header("Content-Type", "application/json")
                    .header("OpenAI-Safety-Identifier", safetyIdentifier(userId))
                    .body(Map.of(
                            "expires_after", Map.of("anchor", "created_at", "seconds", 600),
                            "session", session
                    ))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not create a secure Realtime voice session.", ex);
        }

        if (response == null || response.path("value").asText().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Realtime voice credentials were not returned by the provider.");
        }
        return new VoiceSessionResponse(response.path("value").asText(),
                response.path("expires_at").asLong(), realtimeModel);
    }

    @PostMapping("/tool")
    public VoiceToolResponse executeAssistantTool(
            @Valid @RequestBody VoiceToolRequest request,
            HttpServletRequest httpRequest) {
        String authorization = httpRequest.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) {
            throw new AccessDeniedException("Valid authentication is required.");
        }
        conversations.validateSocietyAccess(request.societyId());
        String conversationId = request.conversationId() == null || request.conversationId().isBlank()
                ? UUID.randomUUID().toString() : request.conversationId();

        String answer = aiService.chat(
                new ChatRequest(conversationId, request.societyId(), request.question()), authorization);
        conversations.recordExchange(conversationId, request.societyId(), request.question(), answer);
        return new VoiceToolResponse(conversationId, answer);
    }

    private void requireApiKey() {
        if (openAiApiKey == null || openAiApiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Realtime voice is not configured. Set OPENAI_API_KEY on the backend.");
        }
    }

    private String safetyIdentifier(Long userId) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(("smart-society-user:" + userId).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to create safety identifier.", ex);
        }
    }

    public record VoiceSessionRequest(@NotNull @Positive Long societyId) { }
    public record VoiceSessionResponse(String clientSecret, long expiresAt, String model) { }
    public record VoiceToolRequest(
            @NotNull @Positive Long societyId,
            @Size(max = 100) String conversationId,
            @NotBlank @Size(max = 4000) String question) { }
    public record VoiceToolResponse(String conversationId, String answer) { }
}
