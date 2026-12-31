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
}