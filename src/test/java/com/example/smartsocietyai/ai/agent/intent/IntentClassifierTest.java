package com.example.smartsocietyai.ai.agent.intent;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IntentClassifierTest {

    @Test
    void parsesPlainJsonClassification() {
        IntentClassification result = IntentClassifier.parseClassification("""
                {"confidence":0.99,"intent":"REGISTER_RESIDENT","requiresClarification":false,"requiresTools":true}
                """);
        assertEquals(AgentIntent.REGISTER_RESIDENT, result.intent());
        assertEquals(0.99, result.confidence());
        assertTrue(result.requiresTools());
        assertFalse(result.requiresClarification());
    }

    @Test
    void parsesJsonInsideMarkdownFence() {
        IntentClassification result = IntentClassifier.parseClassification("""
                ```json
                {"confidence":0.8,"intent":"GET_RESIDENT_COUNT","requiresClarification":false,"requiresTools":true}
                ```
                """);
        assertEquals(AgentIntent.GET_RESIDENT_COUNT, result.intent());
    }

    @Test
    void malformedOrIncompleteJsonFailsClosed() {
        assertEquals(AgentIntent.UNKNOWN, IntentClassifier.parseClassification("not json").intent());
        assertEquals(AgentIntent.UNKNOWN,
                IntentClassifier.parseClassification("{\"intent\":\"REGISTER_RESIDENT\"}").intent());
    }

    @Test
    void unknownClassificationNeverAdvertisesToolExecution() {
        IntentClassification result = IntentClassification.unknown();
        assertEquals(AgentIntent.UNKNOWN, result.intent());
        assertFalse(result.requiresTools());
    }
}
