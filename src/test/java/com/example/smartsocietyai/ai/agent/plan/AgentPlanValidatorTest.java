package com.example.smartsocietyai.ai.agent.plan;

import com.example.smartsocietyai.ai.agent.intent.AgentIntent;
import com.example.smartsocietyai.ai.agent.intent.IntentClassification;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentPlanValidatorTest {

    private final AgentPlanValidator validator = new AgentPlanValidator();

    @Test
    void shouldAcceptAllowlistedMultiStepPlan() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.MULTI_STEP_QUERY, 0.95, true, false);
        AgentPlan plan = new AgentPlan("Get society overview", List.of(
                new AgentPlanStep("residents", "getResidentCount",
                        "Read active resident count", List.of()),
                new AgentPlanStep("payments", "getPendingPaymentCount",
                        "Read pending payment count", List.of())
        ), false, "");

        assertTrue(validator.validate(plan, classification).valid());
    }

    @Test
    void shouldRejectMultiStepIntentWithOnlyOneStep() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.MULTI_STEP_QUERY, 0.9, true, false);
        AgentPlan plan = new AgentPlan("Get society overview", List.of(
                step("residents", "getResidentCount")
        ), false, "");

        assertFalse(validator.validate(plan, classification).valid());
    }

    @Test
    void shouldRejectUnknownTool() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.MULTI_STEP_QUERY, 0.9, true, false);
        AgentPlan plan = new AgentPlan("Unknown operation", List.of(
                new AgentPlanStep("step-1", "deleteAllResidents",
                        "Delete residents", List.of())
        ), false, "");

        assertFalse(validator.validate(plan, classification).valid());
    }

    @Test
    void shouldRejectForwardDependency() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.MULTI_STEP_QUERY, 0.9, true, false);
        AgentPlan plan = new AgentPlan("Invalid dependency", List.of(
                new AgentPlanStep("first", "getResidentCount",
                        "Read residents", List.of("second")),
                new AgentPlanStep("second", "getPendingPaymentCount",
                        "Read pending payments", List.of())
        ), false, "");

        assertFalse(validator.validate(plan, classification).valid());
    }

    @Test
    void shouldRejectMoreThanFiveSteps() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.MULTI_STEP_QUERY, 0.9, true, false);
        AgentPlan plan = new AgentPlan("Too many steps", List.of(
                step("one", "getResidentCount"),
                step("two", "getResidentCount"),
                step("three", "getResidentCount"),
                step("four", "getResidentCount"),
                step("five", "getResidentCount"),
                step("six", "getResidentCount")
        ), false, "");

        assertFalse(validator.validate(plan, classification).valid());
    }

    @Test
    void shouldRequireExactToolForSingleOperationIntent() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.GET_RESIDENT_COUNT, 0.9, true, false);
        AgentPlan plan = new AgentPlan("Count residents", List.of(
                step("society", "getSocietyDetails")
        ), false, "");

        assertFalse(validator.validate(plan, classification).valid());
    }

    @Test
    void shouldRejectPaymentPreparationInsideMultiStepReadPlan() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.MULTI_STEP_QUERY, 0.9, true, false);
        AgentPlan plan = new AgentPlan("Mixed plan", List.of(
                step("residents", "getResidentCount"),
                step("payment", "prepareMaintenancePayment")
        ), false, "");

        assertFalse(validator.validate(plan, classification).valid());
    }

    @Test
    void shouldAcceptClarificationPlanWithoutSteps() {
        IntentClassification classification =
                new IntentClassification(AgentIntent.MULTI_STEP_QUERY, 0.9, true, false);
        AgentPlan plan = AgentPlan.clarification(
                "Prepare a payment", "Which apartment should be used?");

        assertTrue(validator.validate(plan, classification).valid());
    }

    private AgentPlanStep step(String id, String toolName) {
        return new AgentPlanStep(id, toolName, "Test operation", List.of());
    }
}
