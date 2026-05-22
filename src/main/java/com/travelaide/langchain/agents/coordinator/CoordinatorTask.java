package com.travelaide.langchain.agents.coordinator;

import com.travelaide.langchain.agents.AgentTask;

public enum CoordinatorTask implements AgentTask {
    REFINE_PREFERENCES,
    SPLIT_DOMAINS
}
