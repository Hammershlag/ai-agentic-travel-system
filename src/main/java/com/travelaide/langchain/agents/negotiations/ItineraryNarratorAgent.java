package com.travelaide.langchain.agents.negotiations;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;

@AiAgent(name = "narrator")
public class ItineraryNarratorAgent extends AbstractFormattedAgent<NarratedItineraryResponse> {
  public ItineraryNarratorAgent() {
    super(null, null);
  }
}
