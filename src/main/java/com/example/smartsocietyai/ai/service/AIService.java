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

@Service @RequiredArgsConstructor @Slf4j
public class AIService {
    private final ChatClient chatClient; private final ChatMemory chatMemory;
    private final CurrentUserService currentUserService; private final IntentClassifier intentClassifier;
    private final AgentPlanner agentPlanner;

    public String chat(ChatRequest request,String authorizationHeader) {
        Long userId=currentUserService.getCurrentUserId();
        String publicConversationId=request.conversationId()==null||request.conversationId().isBlank()?UUID.randomUUID().toString():request.conversationId();
        String memoryConversationId=userId+":"+request.societyId()+":"+publicConversationId;
        if(authorizationHeader==null||!authorizationHeader.startsWith("Bearer "))throw new IllegalArgumentException("Valid authentication is required.");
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
            IntentClassification classification = intentClassifier.classify(request.message(), buildConversationHistory(history));
            log.debug("Request classified. UserId: {}, SocietyId: {}, Intent: {}, Confidence: {}",
                    userId, request.societyId(), classification.intent(), classification.confidence());

            // Fail closed: malformed/unknown/ambiguous classifications must never reach
            // the tool-enabled assistant, where a second model pass could still invoke a write tool.
            if (classification.intent() == com.example.smartsocietyai.ai.agent.intent.AgentIntent.UNKNOWN
                    || classification.intent() == com.example.smartsocietyai.ai.agent.intent.AgentIntent.CLARIFICATION_REQUIRED
                    || classification.intent() == com.example.smartsocietyai.ai.agent.intent.AgentIntent.UNSUPPORTED_REQUEST
                    || classification.requiresClarification()) {
                return "I couldn't confidently understand the requested operation. "
                        + "Please rephrase it and provide any missing details. No action was performed.";
            }

            // Phase 2 creates and validates a plan only. It never invokes a business tool.
            AgentPlanValidationResult planningResult = agentPlanner.plan(request.message(), classification);
            log.debug("Agent planning completed. UserId: {}, SocietyId: {}, Valid: {}, StepCount: {}",
                    userId, request.societyId(), planningResult.valid(),
                    planningResult.plan().steps().size());

            String planningContext = buildPlanningContext(planningResult);
            String systemPrompt = """
                    You are Smart Society AI Assistant.

                    The active society is fixed by the authenticated application request.
                    Its validated society ID is %s. Never ask the user for a society ID and
                    never select, infer, or change the active society. All society, apartment,
                    resident, and payment operations must remain inside this selected society.
                    If an MCP tool explicitly requires a societyId argument, pass exactly the
                    validated ID above. Never omit it, substitute zero/null, or invent another ID.
                    The backend independently validates user access for every tool request.

                    Remember information provided in previous messages in the same
                    user's conversation.
                    Respond in the language used by the user. Support multilingual input,
                    natural language switching, and mixed-language requests.

                    CRITICAL IDENTIFIER INTEGRITY RULES:
                    - Treat apartmentNumber as an opaque literal string, never as prose to translate,
                      autocorrect, expand, infer, or paraphrase.
                    - Preserve the exact letter(s), separators and digits from the user's latest
                      explicit statement. For example, "A dash one zero one", "alphabet A dash
                      one zero one", and "A-101" all mean exactly "A-101".
                    - Never change A to E or 8, and never add/remove a prefix or separator.
                    - When a user corrects an apartment number, discard the previous value and
                      use only the latest clearly stated value.
                    - Before preparing a registration, repeat the apartment identifier character
                      by character in a concise summary. If any character is uncertain, ask the
                      user to spell it again; do not call the registration tool.
                    - If the spoken transcript and prior assistant summary conflict, trust the
                      user's latest explicit correction, not the assistant's previous summary.
                    - Never claim registration details are ready or ask for confirmation while
                      any required identifier remains ambiguous.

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
                    request.societyId(),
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
        } finally {ConversationContext.clear();SelectedSocietyContext.clear();}
    }
    private String buildConversationHistory(List<Message> history) {
        if (history == null || history.isEmpty()) {
            return "No earlier messages are available.";
        }
        int start = Math.max(0, history.size() - 12);
        return history.subList(start, history.size()).stream()
                .map(message -> safeText(String.valueOf(message.getMessageType()))
                        + ": " + safeText(message.getText()))
                .collect(Collectors.joining("\n"));
    }

    private String buildPlanningContext(AgentPlanValidationResult result) {
        if(result==null||!result.valid())return "Task planning unavailable; do not assume a plan exists.";
        AgentPlan plan=result.plan();
        if(plan.requiresClarification())return "Clarification required: "+safeText(plan.clarificationQuestion());
        if(plan.steps().isEmpty())return "No plan required.";
        return "Validated proposal (not executed): Goal: "+safeText(plan.goal())+"\n"+plan.steps().stream().map(this::formatStep).collect(Collectors.joining("\n"));
    }
    private String formatStep(AgentPlanStep step){return "- "+safeText(step.id())+": "+safeText(step.toolName())+"; "+safeText(step.description())+"; dependencies="+String.join(",",step.dependsOn());}
    private String safeText(String value){if(value==null)return "";String s=value.replaceAll("[\\r\\n\\t]"," ").trim();return s.length()>300?s.substring(0,300):s;}
}