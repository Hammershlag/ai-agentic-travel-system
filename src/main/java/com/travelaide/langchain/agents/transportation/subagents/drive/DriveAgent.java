package com.travelaide.langchain.agents.transportation.subagents.drive;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import com.travelaide.langchain.agents.transportation.subagents.DirectionsAgentResponse;

@AiAgent(name = "drive-subagent")
public class DriveAgent extends AbstractFormattedAgent<DirectionsAgentResponse> {
}
