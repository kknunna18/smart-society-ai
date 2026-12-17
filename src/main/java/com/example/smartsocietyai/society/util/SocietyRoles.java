package com.example.smartsocietyai.society.util;

import java.util.List;

public final class SocietyRoles {

    private SocietyRoles() {
    }

    public static final String ADMIN = "ADMIN";
    public static final String MANAGER = "MANAGER";
    public static final String RESIDENT = "RESIDENT";

    public static final List<String> ALL_MEMBERS =
            List.of(ADMIN, MANAGER, RESIDENT);

    public static final List<String> MANAGEMENT =
            List.of(ADMIN, MANAGER);
}
