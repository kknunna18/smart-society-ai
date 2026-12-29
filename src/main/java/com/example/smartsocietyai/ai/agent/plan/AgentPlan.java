package com.example.smartsocietyai.ai.agent.plan;

import java.util.List;

/**
 * Proposed, validated execution plan. Phase 2 only creates this structure;
 * Phase 3 will be responsible for executing it.
 */
public record AgentPlan(
        String goal,
        List<AgentPlanStep> steps,
        boolean requiresClarification,
        String clarificationQuestion
) {
    public AgentPlan {
        goal = goal == null ? "" : goal;
        steps = steps == null ? List.of() : List.copyOf(steps);
        clarificationQuestion = clarificationQuestion == null ? "" : clarificationQuestion;
    }

    public static AgentPlan empty(String goal) {
        return new AgentPlan(goal, List.of(), false, "");
    }

    public static AgentPlan clarification(String goal, String question) {
        return new AgentPlan(goal, List.of(), true, question);
    }
}
