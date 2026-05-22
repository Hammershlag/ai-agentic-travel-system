package com.travelaide.langchain.agents.transportation.subagents.walk;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import com.travelaide.langchain.agents.transportation.subagents.DirectionsAgentResponse;

@AiAgent(name = "walk-subagent")
public class WalkAgent extends AbstractFormattedAgent<DirectionsAgentResponse> {
}
