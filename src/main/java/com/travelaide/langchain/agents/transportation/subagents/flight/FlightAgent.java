package com.travelaide.langchain.agents.transportation.subagents.flight;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;

@AiAgent(name = "flight-subagent")
public class FlightAgent extends AbstractFormattedAgent<FlightAgentResponse> {
}
