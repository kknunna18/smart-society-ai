package com.example.smartsocietyai.ai.agent.plan;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Explicit allowlist of supported local and MCP tool names.
 * This catalog is advisory; actual tool registration and backend authorization remain authoritative.
 */
public final class AgentToolCatalog {

    private static final Map<String, String> TOOLS = Map.of(
            "getSocietyDetails", "Read details of the selected society.",
            "getResidentCount", "Read active resident count for the selected society.",
            "getPendingPaymentCount", "Read pending maintenance payment count.",
            "prepareMaintenancePayment", "Prepare (but do not create) a maintenance payment.",
            "prepare_resident_registration", "Validate and prepare resident details for review; does not create.",
            "confirm_resident_registration", "Create a resident only after explicit user confirmation."
    );

    private AgentToolCatalog() {}

    public static boolean contains(String toolName) {
        return toolName != null && TOOLS.containsKey(toolName);
    }

    public static Set<String> toolNames() {
        return TOOLS.keySet();
    }

    public static String promptDescription() {
        return TOOLS.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> "- " + entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining("\n"));
    }
}
