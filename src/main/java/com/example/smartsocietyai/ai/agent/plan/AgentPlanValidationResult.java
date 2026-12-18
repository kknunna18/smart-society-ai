package com.example.smartsocietyai.ai.agent.plan;

/**
 * Result of validating model-generated planning output.
 */
public record AgentPlanValidationResult(
        boolean valid,
        AgentPlan plan,
        String reason
) {
    public static AgentPlanValidationResult valid(AgentPlan plan) {
        return new AgentPlanValidationResult(true, plan, "");
    }

    public static AgentPlanValidationResult invalid(String reason) {
        return new AgentPlanValidationResult(false, AgentPlan.empty("Planning unavailable"), reason);
    }
}
