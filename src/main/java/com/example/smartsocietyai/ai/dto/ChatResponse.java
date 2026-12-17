package com.example.smartsocietyai.ai.dto;

public record ChatResponse(
        String conversationId,
        String answer,
        PendingPaymentActionSummary pendingPaymentAction
) {
    /** Keeps source compatibility for callers that construct a response without an action. */
    public ChatResponse(String conversationId, String answer) {
        this(conversationId, answer, null);
    }
}
