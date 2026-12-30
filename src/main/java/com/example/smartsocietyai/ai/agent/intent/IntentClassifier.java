package com.example.smartsocietyai.ai.agent.intent;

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
            Return only a structured classification matching the requested response type.

            Supported intents:
            - GET_SOCIETY_DETAILS: asks for details about the currently selected society.
            - GET_RESIDENT_COUNT: asks for the number of residents.
            - GET_PENDING_PAYMENT_COUNT: asks how many maintenance payments are pending.
            - PREPARE_MAINTENANCE_PAYMENT: asks to prepare a maintenance payment.
            - REGISTER_RESIDENT: asks to add, onboard or register a resident.
            - MULTI_STEP_QUERY: asks for two or more Smart Society data operations.
            - GENERAL_QUESTION: asks a general informational question.
            - CLARIFICATION_REQUIRED: the requested operation is unclear or required information is missing.
            - UNSUPPORTED_REQUEST: asks for an operation outside the assistant's supported scope.
            - UNKNOWN: the intent cannot be determined reliably.

            Rules:
            1. Classify the latest message using supplied conversation context if present.
            2. Never invent IDs, society names, apartment numbers, dates, amounts, or facts.
            3. Never infer or choose a society. The authenticated application selects the society.
            4. Set requiresClarification=true when a required detail is missing or ambiguous.
            5. Set requiresTools=true only when a supported Smart Society data operation is needed.
            6. Confidence must be between 0.0 and 1.0.
            """;

    private final ChatClient classificationClient;

    public IntentClassifier(ChatClient.Builder chatClientBuilder) {
        this.classificationClient = chatClientBuilder.build();
    }

    public IntentClassification classify(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            return IntentClassification.unknown();
        }
        try {
            IntentClassification result = classificationClient.prompt()
                    .system(CLASSIFICATION_PROMPT)
                    .user(userMessage)
                    .call()
                    .entity(IntentClassification.class);
            return result == null ? IntentClassification.unknown() : result;
        } catch (RuntimeException exception) {
            log.warn("Intent classification failed; continuing with UNKNOWN intent. Cause: {}",
                    exception.getClass().getSimpleName());
            return IntentClassification.unknown();
        }
    }
}
