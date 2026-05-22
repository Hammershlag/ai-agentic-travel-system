package com.travelaide.langchain.agents.preference;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import com.travelaide.langchain.agents.memory.ConversationMemoryStore;
import com.travelaide.langchain.preferences.Preferences;


@AiAgent(name = "preference")
public class PreferenceAgent extends AbstractFormattedAgent<Preferences> {
   public PreferenceAgent(
      ConversationMemoryStore memoryStore) {
    super(memoryStore);
  }
}
