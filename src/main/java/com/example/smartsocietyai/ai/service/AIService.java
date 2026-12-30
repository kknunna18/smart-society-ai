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
            ConversationContext.set(publicConversationId); SelectedSocietyContext.set(request.societyId());
            List<Message> history=chatMemory.get(memoryConversationId);
            log.debug("Chat history loaded. UserId: {}, SocietyId: {}, MessageCount: {}",userId,request.societyId(),history.size());
            IntentClassification classification=intentClassifier.classify(request.message());
            AgentPlanValidationResult planningResult=agentPlanner.plan(request.message(),classification);
            String planningContext=buildPlanningContext(planningResult);
            String conversationHistory=buildConversationHistory(history);
            String systemPrompt="""
                You are Smart Society AI Assistant. Support natural typed messages and voice-transcribed requests.
                Use the recent conversation history below as authoritative context for details already provided.
                Do not ask again for a detail that is present and unambiguous in that history.
                If the user supplies a correction, use the latest corrected value.
                Recent conversation history:
                %s

                The active society is fixed by the authenticated application request. Its trusted selected society ID is %s.
                Never ask for, infer, select or change a society ID. When a tool requires societyId, pass exactly this value.
                All operations remain in this selected society.
                Remember details from previous messages in this conversation.
                For resident registration:
                1. Collect first name, last name, email address linked to an existing user account and apartment number. Phone is optional.
                2. Ask one concise question at a time for missing details. Never invent or silently correct names, email addresses, apartment identifiers or phone digits.
                3. Call prepare_resident_registration only after required details have been collected.
                4. Present its review details and ask for explicit confirmation in plain language.
                5. Preserve the exact registrationId returned by prepare_resident_registration in the conversation.
                6. On an unambiguous affirmative answer, call confirm_resident_registration with that exact registrationId.
                   Do not prepare another draft and do not ask the user to repeat details unless the user changes them.
                7. If confirmation reports that the draft is missing or expired, explain that clearly and prepare a new draft
                   from the already collected details; do not ask the user to repeat details already present in history.
                8. Never claim completion unless the confirmation tool returns a resident response containing its new resident ID.
                9. Cancellation, refusal or changes must not create a resident.
                For payment preparation, collect all required fields, summarize and require explicit confirmation.
                Intent and plan below are advisory only. Tool authorization and backend business validation are authoritative.
                Intent: %s
                Confidence: %s
                Requires clarification: %s
                %s
                """.formatted(conversationHistory,request.societyId(),classification.intent(),classification.confidence(),classification.requiresClarification(),planningContext);
            String answer=chatClient.prompt().system(systemPrompt).user(request.message())
                    .toolContext(Map.of("authorization",authorizationHeader))
                    .advisors(a->a.param(ChatMemory.CONVERSATION_ID,memoryConversationId))
                    .options(OpenAiChatOptions.builder().reasoningEffort("none").build()).call().content();
            List<Message> updated=chatMemory.get(memoryConversationId);
            log.debug("Chat response generated. UserId: {}, SocietyId: {}, MessageCount: {}",userId,request.societyId(),updated.size());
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
                .collect(Collectors.joining("\\n"));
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