package com.example.smartsocietyai.ai.agent.plan;

import com.example.smartsocietyai.ai.agent.intent.AgentIntent;
import com.example.smartsocietyai.ai.agent.intent.IntentClassification;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AgentPlannerTest {

    @Test
    void shouldBuildSingleOperationPlanWithoutCallingPlanningModel() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient planningClient = mock(ChatClient.class);
        when(builder.build()).thenReturn(planningClient);

        AgentPlanner planner = new AgentPlanner(builder, new AgentPlanValidator());
        IntentClassification classification =
                new IntentClassification(AgentIntent.GET_RESIDENT_COUNT, 0.99, true, false);

        AgentPlanValidationResult result = planner.plan("How many residents?", classification);

        assertTrue(result.valid());
        assertEquals(1, result.plan().steps().size());
        assertEquals("getResidentCount", result.plan().steps().getFirst().toolName());
        verifyNoInteractions(planningClient);
    }

    @Test
    void shouldNotCreatePlanForGeneralQuestion() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        ChatClient planningClient = mock(ChatClient.class);
        when(builder.build()).thenReturn(planningClient);

        AgentPlanner planner = new AgentPlanner(builder, new AgentPlanValidator());
        IntentClassification classification =
                new IntentClassification(AgentIntent.GENERAL_QUESTION, 0.99, false, false);

        AgentPlanValidationResult result = planner.plan("What is Spring Boot?", classification);

        assertTrue(result.valid());
        assertTrue(result.plan().steps().isEmpty());
        verifyNoInteractions(planningClient);
    }
}
