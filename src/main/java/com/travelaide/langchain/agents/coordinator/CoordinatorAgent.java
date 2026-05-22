package com.travelaide.langchain.agents.coordinator;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;

@AiAgent(name = "coordinator")
public class CoordinatorAgent extends AbstractFormattedAgent<CoordinatorResponse> {
}
