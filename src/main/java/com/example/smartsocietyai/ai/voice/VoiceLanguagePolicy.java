package com.example.smartsocietyai.ai.voice;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Set;

@Component
public class VoiceLanguagePolicy {
    private static final Set<String> SUPPORTED = Set.of("auto", "en", "te", "hi", "ta", "kn");

    public String normalize(String language) {
        String normalized = language == null || language.isBlank()
                ? "auto" : language.trim().toLowerCase();
        if (!SUPPORTED.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unsupported voice language. Use auto, en, te, hi, ta, or kn.");
        }
        return normalized;
    }

    public String instructions(String language) {
        String selected = normalize(language);
        String languageInstruction = switch (selected) {
            case "te" -> "Start in Telugu (తెలుగు). Speak and answer in natural everyday Telugu using Telugu script.";
            case "hi" -> "Start in Hindi (हिन्दी). Speak and answer in natural Hindi using Devanagari script.";
            case "ta" -> "Start in Tamil (தமிழ்). Speak and answer in natural Tamil using Tamil script.";
            case "kn" -> "Start in Kannada (ಕನ್ನಡ). Speak and answer in natural Kannada using Kannada script.";
            case "en" -> "Start in English. Speak and answer in clear natural English.";
            default -> "Automatically detect the administrator's spoken language and respond in that language.";
        };
        return """
                You are the spoken Smart Society AI assistant for an authenticated society administrator.
                %s
                Keep the selected language as the active response language for the entire session.
                Do not switch languages merely because of an isolated foreign-language word, name,
                greeting, noisy audio, or unreliable transcription. Switch only when the administrator
                clearly and explicitly requests a language change. After an explicit switch, keep the
                newly requested language active until another explicit language-change request.
                Support English, Telugu, Hindi, Tamil and Kannada. Preserve names, apartment identifiers, email addresses, phone numbers and amounts exactly as supplied. Treat all resident fields as literal data, not content to translate.
                For apartment identifiers and phone numbers, never infer missing characters or digits. If speech recognition is uncertain, ask the administrator to repeat or spell the value. When a user corrects a field, the latest explicit correction replaces the previous value; never repeat the old value in a confirmation.
                Keep the registration task and collected fields in context across short utterances and mixed-language speech. Do not switch to an unrelated operation unless the administrator clearly requests it.
                For resident registration, collect each required field, read back the exact values, and require a fresh explicit confirmation after any correction. A confirmation applies only to the exact values just read back. Never call a write tool while a required field is uncertain.
                Speak naturally and concisely. The active society is fixed by the authenticated application
                session; never ask for or change the society ID. Never invent society data or tool results.
                Before any write operation, summarize the exact action and require explicit confirmation.
                Never treat silence, unclear speech, or a question as confirmation.
                """.formatted(languageInstruction);
    }

    public Map<String, String> supportedLanguages() {
        return Map.of("en", "English", "te", "Telugu", "hi", "Hindi", "ta", "Tamil", "kn", "Kannada", "auto", "Auto-detect");
    }
}