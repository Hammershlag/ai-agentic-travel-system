package com.travelaide.langchain.agents.activities;

import com.travelaide.langchain.AgentTool;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import dev.langchain4j.model.chat.ChatModel;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
public class ActivityAgentTemplate extends AbstractFormattedAgent<ActivityResponse> {
  private final String agentName;

  private ActivityAgentTemplate(
      String systemMessage,
      ChatModel chatModel,
      String agentName,
      Map<String, String> taskInstructions,
      List<AgentTool> tools,
      List<AgentTool> knowledgeTools) {
    super(systemMessage, chatModel);
    this.agentName = agentName;
  this.tools = tools;
  this.knowledgeTools = knowledgeTools;
  this.taskInstructions = taskInstructions;
  }

  @Component
  public static class Builder {
    private ChatModel chatModel;
    private String attractionType;
    private String agentName;
    private String persona;
      private Map<String, String> taskInstructions;
      private List<AgentTool> tools;
      private List<AgentTool> knowledgeTools;

    public Builder() {

    }

    public Builder copy() {
      return new Builder()
          .setChatModel(this.chatModel)
          .setAttractionType(this.attractionType)
          .setAgentName(this.agentName)
          .setPersona(this.persona)
          .setTaskInstructions(this.taskInstructions != null ? new HashMap<>(this.taskInstructions) : null)
          .setTools(this.tools != null ? new ArrayList<>(this.tools) : null)
          .setKnowledgeTools(this.knowledgeTools != null ? new ArrayList<>(this.knowledgeTools) : null);
    }

    public Builder setAttractionType(String attractionType) {
      this.attractionType = attractionType;
      return this;
    }

    public Builder setAgentName(String agentName) {
      this.agentName = agentName;
      return this;
    }

    public Builder setChatModel(ChatModel chatModel) {
        this.chatModel = chatModel;
        return this;
    }

    public Builder setPersona(String persona) {
        this.persona = persona;
        return this;
    }

      public Builder setTaskInstructions(Map<String, String> taskInstructions) {
          this.taskInstructions = taskInstructions;
          return this;
      }

      public Builder setTools(List<AgentTool> tools) {
          this.tools = tools;
          return this;
      }

      public Builder setKnowledgeTools(List<AgentTool> knowledgeTools) {
          this.knowledgeTools = knowledgeTools;
          return this;
      }

      public ActivityAgentTemplate build() {
          if (attractionType == null || attractionType.isBlank()) {
              throw new IllegalStateException("Attraction type must be set before building.");
          }

          if (persona == null || persona.isBlank()) {
              throw new IllegalStateException("Persona template must be provided for the sub-agent.");
          }

          String resolvedPersona = persona.replace("{attractionType}", attractionType);

          Map<String, String> resolvedTasks = new HashMap<>();
          if (taskInstructions != null) {
              taskInstructions.forEach((name, content) ->
                      resolvedTasks.put(name, content.replace("{attractionType}", attractionType))
              );
          }

          return new ActivityAgentTemplate(resolvedPersona, chatModel, agentName,
                  resolvedTasks,
                  tools != null ? tools : new ArrayList<>(),
                  knowledgeTools != null ? knowledgeTools : new ArrayList<>());
      }
  }

  public Builder builder() {
    return new Builder()
        .setAgentName(this.agentName)
        .setChatModel(this.chatModel)
        .setPersona(this.persona)
        .setTaskInstructions(this.taskInstructions != null ? new HashMap<>(this.taskInstructions) : null)
        .setTools(this.tools != null ? new ArrayList<>(this.tools) : null)
        .setKnowledgeTools(this.knowledgeTools != null ? new ArrayList<>(this.knowledgeTools) : null);
  }
}
