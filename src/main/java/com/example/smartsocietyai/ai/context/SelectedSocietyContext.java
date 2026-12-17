package com.example.smartsocietyai.ai.context;

public final class SelectedSocietyContext {
    private static final ThreadLocal<Long> SELECTED_SOCIETY_ID = new ThreadLocal<>();
    private SelectedSocietyContext() {}
    public static void set(Long societyId) {
        if (societyId == null || societyId <= 0) {
            throw new IllegalArgumentException("A valid selected society is required.");
        }
        SELECTED_SOCIETY_ID.set(societyId);
    }
    public static Long getRequired() {
        Long societyId = SELECTED_SOCIETY_ID.get();
        if (societyId == null) {
            throw new IllegalStateException("Selected society context is not available.");
        }
        return societyId;
    }
    public static void clear() { SELECTED_SOCIETY_ID.remove(); }
}
