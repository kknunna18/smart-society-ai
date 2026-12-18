package com.example.smartsocietyai.ai.agent.intent;

/**
 * Structured, advisory classification of a user's latest message.
 */
public record IntentClassification(
        AgentIntent intent,
        double confidence,
        boolean requiresTools,
        boolean requiresClarification
) {
    public IntentClassification {
        if (intent == null) {
            intent = AgentIntent.UNKNOWN;
        }
        if (!Double.isFinite(confidence) || confidence < 0.0 || confidence > 1.0) {
            confidence = 0.0;
        }
        if (requiresClarification) {
            // Do not advertise tool execution while required information is missing.
            requiresTools = false;
        }
    }

    public static IntentClassification unknown() {
        return new IntentClassification(AgentIntent.UNKNOWN, 0.0, false, false);
    }
}
