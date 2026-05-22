package com.travelaide.langchain.agents.activities.classification;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;

@AiAgent(name = "activity-classifier")
public class ActivityClassifierAgent extends AbstractFormattedAgent<ActivitiesSpecification> {
}
