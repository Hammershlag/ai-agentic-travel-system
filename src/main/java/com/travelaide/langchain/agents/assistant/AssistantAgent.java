package com.travelaide.langchain.agents.assistant;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import com.travelaide.langchain.agents.memory.ConversationMemoryStore;

@AiAgent(name = "assistant")
public class AssistantAgent extends AbstractFormattedAgent<AssistantAgentResponse> {
  public AssistantAgent(
      ConversationMemoryStore memoryStore) {
    super(memoryStore);
  }
}
