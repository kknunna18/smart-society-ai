package com.example.smartsocietyai.ai.agent.intent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Uses a tool-free ChatClient to classify the user's request.
 * Classification is advisory and is never an authorization decision.
 */
@Component
@Slf4j
public class IntentClassifier {

    private static final String CLASSIFICATION_PROMPT = """
            You classify requests for Smart Society AI Assistant.
            Return exactly one JSON object and no markdown or surrounding text:
            {"intent":"REGISTER_RESIDENT","confidence":0.99,"requiresTools":true,"requiresClarification":false}

            Supported intents:
            GET_SOCIETY_DETAILS, GET_RESIDENT_COUNT, GET_PENDING_PAYMENT_COUNT,
            PREPARE_MAINTENANCE_PAYMENT, REGISTER_RESIDENT, MULTI_STEP_QUERY,
            GENERAL_QUESTION, CLARIFICATION_REQUIRED, UNSUPPORTED_REQUEST, UNKNOWN.

            Rules:
            1. Classify the latest message using supplied conversation context if present.
            2. Never invent IDs, society names, apartment numbers, dates, amounts, or facts.
            3. Never infer or choose a society. The authenticated application selects the society.
            4. Set requiresClarification=true when a required detail is missing or ambiguous.
            5. Set requiresTools=true only when a supported Smart Society data operation is needed.
            6. Confidence must be between 0.0 and 1.0.
            7. Use the exact JSON property names shown in the example.
            """;

    private static final ObjectMapper JSON = new ObjectMapper();
    private final ChatClient classificationClient;

    public IntentClassifier(ChatClient.Builder chatClientBuilder) {
        this.classificationClient = chatClientBuilder.build();
    }

    public IntentClassification classify(String userMessage) { return classify(userMessage, "No prior conversation context."); }

    public IntentClassification classify(String userMessage, String conversationHistory) {
        if (userMessage == null || userMessage.isBlank()) {
            return IntentClassification.unknown();
        }
        try {
            String raw = classificationClient.prompt()
                    .system(CLASSIFICATION_PROMPT + "\n\nConversation history (context only):\n" + conversationHistory)
                    .user(userMessage)
                    .call()
                    .content();
            return parseClassification(raw);
        } catch (RuntimeException exception) {
            log.warn("Intent classification failed; treating request as unsafe UNKNOWN. Cause: {}",
                    exception.getClass().getSimpleName());
            return IntentClassification.unknown();
        }
    }

    static IntentClassification parseClassification(String raw) {
        if (raw == null || raw.isBlank()) return IntentClassification.unknown();
        try {
            String json = raw.trim();
            if (json.startsWith("```")) {
                int firstLineBreak = json.indexOf('\n');
                if (firstLineBreak < 0) return IntentClassification.unknown();
                json = json.substring(firstLineBreak + 1).trim();
                int closingFence = json.lastIndexOf("```");
                if (closingFence >= 0) json = json.substring(0, closingFence).trim();
            }
            JsonNode node = JSON.readTree(json);
            if (node == null || !node.isObject()
                    || !node.hasNonNull("intent")
                    || !node.has("confidence")
                    || !node.has("requiresTools")
                    || !node.has("requiresClarification")) {
                return IntentClassification.unknown();
            }
            AgentIntent intent = AgentIntent.valueOf(node.path("intent").asText().trim().toUpperCase());
            if (!node.path("confidence").isNumber()
                    || !node.path("requiresTools").isBoolean()
                    || !node.path("requiresClarification").isBoolean()) {
                return IntentClassification.unknown();
            }
            return new IntentClassification(intent, node.path("confidence").asDouble(),
                    node.path("requiresTools").asBoolean(),
                    node.path("requiresClarification").asBoolean());
        } catch (Exception exception) {
            log.warn("Intent classification response was not valid JSON; treating request as UNKNOWN.");
            return IntentClassification.unknown();
        }
    }
}
