package com.travelaide.langchain.agents.domain;

import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import dev.langchain4j.model.chat.ChatModel;

public abstract class DomainAgent extends AbstractFormattedAgent<DomainEvaluationResponse> {
      protected DomainAgent(String systemMessage, ChatModel chatModel) {
    super(systemMessage, chatModel);
  }
  protected DomainAgent() {
      super(null, null);
  }
}
