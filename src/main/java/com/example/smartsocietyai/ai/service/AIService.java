package com.example.smartsocietyai.ai.service;

import com.example.smartsocietyai.ai.agent.intent.IntentClassification;
import com.example.smartsocietyai.ai.agent.intent.IntentClassifier;
import com.example.smartsocietyai.ai.agent.plan.AgentPlan;
import com.example.smartsocietyai.ai.agent.plan.AgentPlanStep;
import com.example.smartsocietyai.ai.agent.plan.AgentPlanValidationResult;
import com.example.smartsocietyai.ai.agent.plan.AgentPlanner;
import com.example.smartsocietyai.ai.context.ConversationContext;
import com.example.smartsocietyai.ai.context.SelectedSocietyContext;
import com.example.smartsocietyai.ai.dto.ChatRequest;
import com.example.smartsocietyai.common.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final CurrentUserService currentUserService;
    private final IntentClassifier intentClassifier;
    private final AgentPlanner agentPlanner;

    public String chat(ChatRequest request, String authorizationHeader) {
        Long userId = currentUserService.getCurrentUserId();
        String publicConversationId = request.conversationId() == null
                || request.conversationId().isBlank()
                ? UUID.randomUUID().toString() : request.conversationId();
        String memoryConversationId = userId + ":" + request.societyId() + ":" + publicConversationId;

        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Valid authentication is required.");
        }

        try {
            ConversationContext.set(publicConversationId);
            // The selected society comes only from the API request already validated by AIController.
            // It is never accepted as an LLM-generated tool argument.
            SelectedSocietyContext.set(request.societyId());

            List<Message> history = chatMemory.get(memoryConversationId);
            log.debug("Chat history loaded. UserId: {}, SocietyId: {}, MessageCount: {}",
                    userId, request.societyId(), history.size());

            // Intent is advisory metadata. Existing ChatClient/MCP authorization and
            // business validation remain authoritative for every tool execution.
            IntentClassification classification = intentClassifier.classify(request.message());
            log.debug("Request classified. UserId: {}, SocietyId: {}, Intent: {}, Confidence: {}",
                    userId, request.societyId(), classification.intent(), classification.confidence());

            // Phase 2 creates and validates a plan only. It never invokes a business tool.
            AgentPlanValidationResult planningResult = agentPlanner.plan(request.message(), classification);
            log.debug("Agent planning completed. UserId: {}, SocietyId: {}, Valid: {}, StepCount: {}",
                    userId, request.societyId(), planningResult.valid(),
                    planningResult.plan().steps().size());

            String planningContext = buildPlanningContext(planningResult);
            String systemPrompt = """
                    You are Smart Society AI Assistant.

                    The active society is fixed by the authenticated application request.
                    Never ask the user for a society ID and never select, infer, or change
                    the active society. All society, apartment, resident, and payment
                    operations must remain inside the active society selected in the
                    application. Tools obtain society scope from trusted application
                    context; do not provide a society ID to tools.

                    Remember information provided in previous messages in the same
                    user's conversation.
                    Respond in the language used by the user. Support multilingual input,
                    natural language switching, and mixed-language requests. Preserve names,
                    apartment identifiers, dates, amounts, and other entities exactly as supplied.

                    For payment preparation:
                    1. Collect apartment number, amount, and description.
                    2. Collect due date and billing period (YYYY-MM).
                    3. Summarize all details and ask for explicit confirmation.
                    4. Never claim a payment was created before the authenticated
                       confirmation endpoint succeeds.

                    The following intent classification is advisory only:
                    Intent: %s
                    Confidence: %s
                    Requires clarification: %s

                    The following task plan is also advisory metadata, not an execution
                    result or authorization decision. Use only tools actually registered
                    with this assistant. Never invent tool names or claim a planned step
                    has executed. Backend authorization, selected-society context and
                    business validation remain authoritative.

                    %s
                    """.formatted(
                    classification.intent(),
                    classification.confidence(),
                    classification.requiresClarification(),
                    planningContext
            );

            String answer = chatClient.prompt()
                    .system(systemPrompt)
                    .user(request.message())
                    .toolContext(Map.of("authorization", authorizationHeader))
                    .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, memoryConversationId))
                    .options(OpenAiChatOptions.builder().reasoningEffort("none").build())
                    .call()
                    .content();

            List<Message> updatedHistory = chatMemory.get(memoryConversationId);
            log.debug("Chat response generated. UserId: {}, SocietyId: {}, MessageCount: {}",
                    userId, request.societyId(), updatedHistory.size());
            return answer;
        } finally {
            ConversationContext.clear();
            SelectedSocietyContext.clear();
        }
    }

    private String buildPlanningContext(AgentPlanValidationResult result) {
        if (result == null || !result.valid()) {
            return "Task planning status: UNAVAILABLE. Continue the existing assistant flow; "
                    + "do not assume that a plan exists. Reason: "
                    + (result == null ? "No planning result." : safeText(result.reason()));
        }

        AgentPlan plan = result.plan();
        if (plan.requiresClarification()) {
            return "Task planning status: CLARIFICATION_REQUIRED. Ask the user this question "
                    + "before attempting the planned operation: "
                    + safeText(plan.clarificationQuestion());
        }
        if (plan.steps().isEmpty()) {
            return "Task planning status: NO_PLAN_REQUIRED.";
        }

        String steps = plan.steps().stream()
                .map(this::formatStep)
                .collect(Collectors.joining("\n"));
        return "Task planning status: VALIDATED_PROPOSAL (not executed).\n"
                + "Goal: " + safeText(plan.goal()) + "\n"
                + "Proposed steps:\n" + steps;
    }

    private String formatStep(AgentPlanStep step) {
        String dependencies = step.dependsOn().isEmpty()
                ? "none" : String.join(", ", step.dependsOn());
        return "- " + safeText(step.id()) + ": tool=" + safeText(step.toolName())
                + "; purpose=" + safeText(step.description())
                + "; dependsOn=" + dependencies;
    }

    private String safeText(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.replaceAll("[\\r\\n\\t]", " ").trim();
        return normalized.length() > 300 ? normalized.substring(0, 300) : normalized;
    }
}
