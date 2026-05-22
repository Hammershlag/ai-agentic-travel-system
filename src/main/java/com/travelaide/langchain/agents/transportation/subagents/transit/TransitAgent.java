package com.travelaide.langchain.agents.transportation.subagents.transit;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import com.travelaide.langchain.agents.transportation.subagents.DirectionsAgentResponse;

@AiAgent(name = "transit-subagent")
public class TransitAgent extends AbstractFormattedAgent<DirectionsAgentResponse> {
}
