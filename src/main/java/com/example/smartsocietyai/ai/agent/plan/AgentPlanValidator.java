package com.example.smartsocietyai.ai.agent.plan;

import com.example.smartsocietyai.ai.agent.intent.AgentIntent;
import com.example.smartsocietyai.ai.agent.intent.IntentClassification;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates untrusted structured output from the planning LLM.
 */
@Component
public class AgentPlanValidator {

    private static final int MAX_STEPS = 5;
    private static final int MAX_GOAL_LENGTH = 300;
    private static final int MAX_DESCRIPTION_LENGTH = 300;
    private static final Pattern STEP_ID_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,40}");

    public AgentPlanValidationResult validate(AgentPlan candidate,
                                               IntentClassification classification) {
        if (candidate == null) {
            return AgentPlanValidationResult.invalid("Planner returned no plan.");
        }
        if (classification == null) {
            return AgentPlanValidationResult.invalid("Intent classification is missing.");
        }
        if (candidate.goal().isBlank() || candidate.goal().length() > MAX_GOAL_LENGTH) {
            return AgentPlanValidationResult.invalid("Plan goal is empty or too long.");
        }
        if (candidate.steps().size() > MAX_STEPS) {
            return AgentPlanValidationResult.invalid("Plan exceeds the maximum of " + MAX_STEPS + " steps.");
        }
        if (candidate.requiresClarification()) {
            if (!candidate.steps().isEmpty()) {
                return AgentPlanValidationResult.invalid("A clarification plan cannot contain executable steps.");
            }
            if (candidate.clarificationQuestion().isBlank()
                    || candidate.clarificationQuestion().length() > MAX_DESCRIPTION_LENGTH) {
                return AgentPlanValidationResult.invalid("Clarification question is missing or too long.");
            }
            return AgentPlanValidationResult.valid(candidate);
        }
        if (candidate.steps().isEmpty()) {
            return AgentPlanValidationResult.invalid("A tool-requiring request produced an empty plan.");
        }
        if (classification.intent() == AgentIntent.MULTI_STEP_QUERY
                && candidate.steps().size() < 2) {
            return AgentPlanValidationResult.invalid(
                    "A multi-step request must contain at least two steps.");
        }

        String expectedSingleTool = switch (classification.intent()) {
            case GET_SOCIETY_DETAILS -> "getSocietyDetails";
            case GET_RESIDENT_COUNT -> "getResidentCount";
            case GET_PENDING_PAYMENT_COUNT -> "getPendingPaymentCount";
            case PREPARE_MAINTENANCE_PAYMENT -> "prepareMaintenancePayment";
            default -> null;
        };
        if (expectedSingleTool != null
                && (candidate.steps().size() != 1
                || candidate.steps().getFirst() == null
                || !expectedSingleTool.equals(candidate.steps().getFirst().toolName()))) {
            return AgentPlanValidationResult.invalid(
                    "The plan does not match the classified single-operation intent.");
        }
        if (classification.intent() == AgentIntent.MULTI_STEP_QUERY
                && candidate.steps().stream()
                .anyMatch(step -> step != null && "prepareMaintenancePayment".equals(step.toolName()))) {
            return AgentPlanValidationResult.invalid(
                    "Payment preparation cannot be mixed into a multi-step read plan.");
        }

        Set<String> seenIds = new HashSet<>();
        for (AgentPlanStep step : candidate.steps()) {
            if (step == null || step.id() == null || !STEP_ID_PATTERN.matcher(step.id()).matches()) {
                return AgentPlanValidationResult.invalid("A plan step has an invalid ID.");
            }
            if (!seenIds.add(step.id())) {
                return AgentPlanValidationResult.invalid("Plan step IDs must be unique.");
            }
            if (!AgentToolCatalog.contains(step.toolName())) {
                return AgentPlanValidationResult.invalid("Plan contains an unsupported tool: " + step.toolName());
            }
            if (step.description() == null || step.description().isBlank()
                    || step.description().length() > MAX_DESCRIPTION_LENGTH) {
                return AgentPlanValidationResult.invalid("A plan step description is empty or too long.");
            }

            Set<String> dependencies = new HashSet<>();
            for (String dependency : step.dependsOn()) {
                // Dependencies must point to an earlier step, which prevents cycles
                // and guarantees that the returned order is topological.
                if (dependency == null || !seenIds.contains(dependency) || dependency.equals(step.id())) {
                    return AgentPlanValidationResult.invalid(
                            "Step dependencies must reference an earlier, different step.");
                }
                if (!dependencies.add(dependency)) {
                    return AgentPlanValidationResult.invalid("A step contains duplicate dependencies.");
                }
            }
        }

        return AgentPlanValidationResult.valid(candidate);
    }
}
