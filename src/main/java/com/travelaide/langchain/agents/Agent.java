package com.travelaide.langchain.agents;

import com.travelaide.langchain.AgentTool;
import dev.langchain4j.model.chat.ChatModel;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Abstract base class for agents that process input text using a chat model and optional tools.
 */
@RequiredArgsConstructor
public abstract class Agent {

  protected final String persona;

  protected final ChatModel chatModel;

    protected Map<String, String> taskInstructions = new HashMap<>();

  /** Tools available to the agent during processing. */
  protected List<AgentTool> tools;

  /** Tools that will provide an agent with additional context before processing. */
  protected List<AgentTool> knowledgeTools;

  public abstract Object process(String conversationId, String inputText);
  public abstract Object process(String conversationId, String inputText, AgentTask task);
}
