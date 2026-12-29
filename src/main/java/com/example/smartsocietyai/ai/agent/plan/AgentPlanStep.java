package com.example.smartsocietyai.ai.agent.plan;

import java.util.List;

/**
 * One proposed operation in an agent plan. A step describes work only;
 * it does not invoke a tool.
 */
public record AgentPlanStep(
        String id,
        String toolName,
        String description,
        List<String> dependsOn
) {
    public AgentPlanStep {
        dependsOn = dependsOn == null ? List.of() : List.copyOf(dependsOn);
    }
}
