package com.example.smartsocietyai.ai.agent.plan;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Explicit allowlist of existing local SocietyAiTools methods.
 *
 * The planner may reference only these names. It cannot invent MCP methods,
 * endpoints, or arbitrary Java methods. The ChatClient remains responsible
 * for actual tool selection and the backend remains responsible for auth.
 */
public final class AgentToolCatalog {

    private static final Map<String, String> TOOLS = Map.of(
            "getSocietyDetails", "Read details of the authenticated, currently selected society.",
            "getResidentCount", "Read the active resident count for the currently selected society.",
            "getPendingPaymentCount", "Read the pending maintenance payment count for the currently selected society.",
            "prepareMaintenancePayment", "Prepare (but do not create) a maintenance payment after required details are collected."
    );

    private AgentToolCatalog() {
    }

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
