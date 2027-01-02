package com.example.smartsocietyai.ai.agent.intent;

/**
 * High-level intent categories understood by the Smart Society assistant.
 *
 * These values are advisory routing metadata only. They never grant permission
 * to execute a business operation.
 */
public enum AgentIntent {
    GET_SOCIETY_DETAILS,
    GET_RESIDENT_COUNT,
    GET_PENDING_PAYMENT_COUNT,
    PREPARE_MAINTENANCE_PAYMENT,
    REGISTER_RESIDENT,
    MULTI_STEP_QUERY,
    GENERAL_QUESTION,
    CLARIFICATION_REQUIRED,
    UNSUPPORTED_REQUEST,
    UNKNOWN
}
