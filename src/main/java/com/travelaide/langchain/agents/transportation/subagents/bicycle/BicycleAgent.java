package com.travelaide.langchain.agents.transportation.subagents.bicycle;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import com.travelaide.langchain.agents.transportation.subagents.DirectionsAgentResponse;

@AiAgent(name = "bicycle-subagent")
public class BicycleAgent extends AbstractFormattedAgent<DirectionsAgentResponse> {
}
