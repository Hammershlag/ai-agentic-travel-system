package com.travelaide.langchain.agents;

import java.util.Locale;

public interface AgentTask {
    String name();

    default String toTaskName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
