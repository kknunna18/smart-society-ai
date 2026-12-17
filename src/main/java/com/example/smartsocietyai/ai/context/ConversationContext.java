package com.example.smartsocietyai.ai.context;

public final class ConversationContext {

    private static final ThreadLocal<String> CURRENT_CONVERSATION =
            new ThreadLocal<>();

    private ConversationContext() {
    }

    public static void set(String conversationId) {
        CURRENT_CONVERSATION.set(conversationId);
    }

    public static String get() {
        String conversationId = CURRENT_CONVERSATION.get();

        if (conversationId == null) {
            throw new IllegalStateException(
                    "Conversation ID is not available"
            );
        }

        return conversationId;
    }

    public static void clear() {
        CURRENT_CONVERSATION.remove();
    }

    public static String getOrNull() {
        return CURRENT_CONVERSATION.get();
    }
}
