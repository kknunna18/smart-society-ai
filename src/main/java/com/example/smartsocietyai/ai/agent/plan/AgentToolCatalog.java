package com.example.smartsocietyai.ai.agent.plan;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class AgentToolCatalog {
    private static final Map<String,String> TOOLS=Map.of(
        "getSocietyDetails","Read selected society details.",
        "getResidentCount","Read active resident count.",
        "getPendingPaymentCount","Read pending maintenance payment count.",
        "prepareMaintenancePayment","Prepare a payment, without creating before confirmation.",
        "prepare_resident_registration","Validate and prepare resident details for review; does not create.",
        "confirm_resident_registration","Create a resident only after explicit confirmation."
    );
    private AgentToolCatalog(){}
    public static boolean contains(String name){return name!=null&&TOOLS.containsKey(name);}
    public static Set<String> toolNames(){return TOOLS.keySet();}
    public static String promptDescription(){return TOOLS.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(e->"- "+e.getKey()+": "+e.getValue()).collect(Collectors.joining("\n"));}
}