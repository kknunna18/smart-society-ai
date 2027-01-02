package com.example.smartsocietyai.ai.voice;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class VoiceLanguagePolicyTest {
    private final VoiceLanguagePolicy policy = new VoiceLanguagePolicy();

    @Test
    void supportsAllConfiguredLanguagesIncludingKannada() {
        for (String language : new String[]{"auto", "en", "te", "hi", "ta", "kn"}) {
            assertEquals(language, policy.normalize(language));
            assertFalse(policy.instructions(language).isBlank());
        }
    }

    @Test
    void defaultsBlankLanguageToAutoDetect() {
        assertEquals("auto", policy.normalize(" "));
    }

    @Test
    void rejectsUnsupportedLanguage() {
        assertThrows(ResponseStatusException.class, () -> policy.normalize("fr"));
    }

    @Test
    void keepsExplicitLanguagePolicyStable() {
        String instructions = policy.instructions("te");
        assertTrue(instructions.contains("Telugu"));
        assertTrue(instructions.contains("Switch only"));
    }

    @Test
    void registrationInstructionsRequireExactCorrectionsAndFreshConfirmation() {
        String instructions = policy.instructions("en");
        assertTrue(instructions.contains("immediately discard the old"));
        assertTrue(instructions.contains("never guess letters"));
        assertTrue(instructions.contains("Any correction after read-back invalidates"));
        assertTrue(instructions.contains("Never silently substitute a guessed email"));
    }

    @Test
    void teluguInstructionsPrioritizeNaturalSpokenLanguage() {
        String instructions = policy.instructions("te");
        assertTrue(instructions.contains("fluent, natural everyday Telugu"));
        assertTrue(instructions.contains("Avoid unnatural translations"));
        assertTrue(instructions.contains("Do not emit multiple consecutive assistant messages"));
    }
}
