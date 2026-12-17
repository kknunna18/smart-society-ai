package com.example.smartsocietyai.ai.context;

/**
 * Carries the current user's bearer token to synchronous outbound MCP HTTP calls.
 * The value is set only for the duration of one AI chat request and always cleared.
 */
public final class McpAuthorizationContext {

    private static final ThreadLocal<String> AUTHORIZATION = new ThreadLocal<>();

    private McpAuthorizationContext() {
    }

    public static void set(String authorizationHeader) {
        AUTHORIZATION.set(authorizationHeader);
    }

    public static String get() {
        return AUTHORIZATION.get();
    }

    public static void clear() {
        AUTHORIZATION.remove();
    }
}
