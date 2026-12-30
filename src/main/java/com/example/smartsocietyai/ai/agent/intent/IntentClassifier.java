package com.example.smartsocietyai.ai.agent.intent;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component @Slf4j
public class IntentClassifier {
    private static final String CLASSIFICATION_PROMPT="""
        Classify Smart Society assistant requests. Return only the structured classification.
        Supported intents: GET_SOCIETY_DETAILS, GET_RESIDENT_COUNT, GET_PENDING_PAYMENT_COUNT,
        PREPARE_MAINTENANCE_PAYMENT, REGISTER_RESIDENT (add, onboard or register a resident),
        MULTI_STEP_QUERY, GENERAL_QUESTION, CLARIFICATION_REQUIRED, UNSUPPORTED_REQUEST, UNKNOWN.
        Use conversation context when supplied. Never invent IDs or facts. The application selects
        the society; never infer one. Set requiresClarification=true when information is missing or
        ambiguous. Set requiresTools=true only for supported business operations. Confidence is 0 to 1.
        """;
    private final ChatClient classificationClient;
    public IntentClassifier(ChatClient.Builder builder){this.classificationClient=builder.build();}
    public IntentClassification classify(String message){
        if(message==null||message.isBlank())return IntentClassification.unknown();
        try {IntentClassification result=classificationClient.prompt().system(CLASSIFICATION_PROMPT).user(message).call().entity(IntentClassification.class);return result==null?IntentClassification.unknown():result;}
        catch(RuntimeException ex){log.warn("Intent classification failed; continuing with UNKNOWN. Cause: {}",ex.getClass().getSimpleName());return IntentClassification.unknown();}
    }
}