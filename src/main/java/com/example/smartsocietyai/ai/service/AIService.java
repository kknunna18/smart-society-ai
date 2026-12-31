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
            SelectedSocietyContext.set(request.societyId());

            List<Message> history = chatMemory.get(memoryConversationId);
            log.debug("Chat history loaded. UserId: {}, SocietyId: {}, MessageCount: {}",
                    userId, request.societyId(), history.size());

            IntentClassification classification = intentClassifier.classify(request.message(), buildConversationHistory(history));
            log.debug("Request classified. UserId: {}, SocietyId: {}, Intent: {}, Confidence: {}",
                    userId, request.societyId(), classification.intent(), classification.confidence());

            if (classification.intent() == com.example.smartsocietyai.ai.agent.intent.AgentIntent.UNKNOWN
                    || classification.intent() == com.example.smartsocietyai.ai.agent.intent.AgentIntent.CLARIFICATION_REQUIRED
                    || classification.intent() == com.example.smartsocietyai.ai.agent.intent.AgentIntent.UNSUPPORTED_REQUEST
                    || classification.requiresClarification()) {
                return "I couldn't confidently understand the requested operation. "
                        + "Please rephrase it and provide any missing details. No action was performed.";
            }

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

                    Respond in the user's current language. Support English, Telugu, Hindi,
                    Tamil and Kannada. Keep the response natural, concise and conversational.
                    Do not translate or transliterate names, email addresses, phone numbers,
                    apartment identifiers or other literal data.

                    RESIDENT REGISTRATION — STRICT WORKFLOW:
                    1. Keep the registration task active across short replies such as "yes",
                       "no", "okay", a name, a number or one corrected field. Do not restart
                       the conversation or ask what the user means if the context is clear.
                    2. Collect first name, last name, apartment number, account email and
                       optional phone number. Ask only for the missing or uncertain field.
                       Never invent a missing value or derive a name from an email address.
                    3. Treat each user utterance as the source of truth for that utterance.
                       Treat previous assistant summaries as untrusted. A user's latest
                       explicit correction always wins.
                    4. When the user says a field is wrong, discard the previous value for
                       that field immediately. Do not retain, repeat, combine or silently
                       restore the old value. If the correction is incomplete, clear the
                       field and ask the user to provide it again.
                    5. For names, repeat the name as heard and ask for spelling when uncertain.
                       Never replace Kiran with Raghu or infer a name from an email address.
                    6. For email addresses, preserve the exact local-part spelling and domain
                       from the latest user statement. Speech phrases such as "dot" and
                       "at" may be rendered as "." and "@", but never guess missing words,
                       letters or domain parts. If spelling is uncertain, ask the user to
                       spell the complete email (for example, "R-A-V-I dot test at example
                       dot com") and read back the exact reconstructed address. Do not
                       substitute "rabbi" for "ravi", or invent a ".test" segment.
                    7. For phone numbers, preserve the exact digit order. If speech recognition
                       may have changed a digit, ask the user to repeat the digits in groups.
                       Never infer or add digits.
                    8. Treat apartmentNumber as an opaque literal. "A dash one zero two"
                       means A-102 only when every character is clear. Never change A to E
                       or 8, and never add prefixes or digits. If uncertain, ask the user to
                       spell the identifier character by character.
                    9. Do not prepare a registration until every required field is complete
                       and unambiguous. Before preparation, read back the complete details.
                    10. Ask one clear confirmation question for that exact read-back. A
                        confirmation applies only to the exact values just read back.
                        "Okay", "right", silence, unrelated words, foreign-language noise,
                        or ambiguous speech are not confirmation. Accept only a clear
                        affirmative answer to the immediately preceding confirmation.
                    11. Any correction, even after a confirmation, invalidates the prior
                        confirmation. Update only the corrected field, read back all fields
                        again, and obtain a fresh explicit confirmation.
                    12. After a clear confirmation, prepare the registration once. Confirm
                        creation only after the backend's confirm operation succeeds.
                        If the backend reports that no application account matches the email,
                        explain that requirement and ask for the correct existing account email.
                        Do not invent or silently rewrite an alternative email.
                    13. Never ask for confirmation repeatedly without a new correction or
                        validation issue. Never claim an operation is in progress or completed
                        unless the corresponding backend operation was actually invoked and
                        its result received.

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
        if (history == null || history.isEmpty()) return "No earlier messages are available.";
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
