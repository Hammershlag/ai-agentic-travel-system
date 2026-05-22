package com.travelaide.langchain.agents.accommodation.subagents;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;

@AiAgent(name = "hotel-subagent")
public class HotelAgent extends AbstractFormattedAgent<HotelAgentResponse> {
}
