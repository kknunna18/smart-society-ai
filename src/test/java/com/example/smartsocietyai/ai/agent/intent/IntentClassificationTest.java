package com.example.smartsocietyai.ai.agent.intent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntentClassificationTest {

    @Test
    void shouldUseUnknownWhenIntentIsNull() {
        IntentClassification classification =
                new IntentClassification(null, 0.8, true, false);

        assertEquals(AgentIntent.UNKNOWN, classification.intent());
    }

    @Test
    void shouldNormalizeInvalidConfidence() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.GET_RESIDENT_COUNT, Double.NaN, true, false);

        assertEquals(0.0, classification.confidence());
    }

    @Test
    void shouldDisableToolExecutionWhenClarificationIsRequired() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.CLARIFICATION_REQUIRED, 0.9, true, true);

        assertTrue(classification.requiresClarification());
        assertFalse(classification.requiresTools());
    }

    @Test
    void shouldCreateSafeUnknownFallback() {
        IntentClassification classification = IntentClassification.unknown();

        assertEquals(AgentIntent.UNKNOWN, classification.intent());
        assertEquals(0.0, classification.confidence());
        assertFalse(classification.requiresTools());
        assertFalse(classification.requiresClarification());
    }
}
