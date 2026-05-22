package com.travelaide.langchain.agents.activities;

import com.travelaide.config.langchain.AiAgent;
import com.travelaide.langchain.AgentTool;
import com.travelaide.langchain.agents.activities.classification.ActivitiesSpecification;
import com.travelaide.langchain.agents.activities.storage.ActivityAgentStore;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import dev.langchain4j.model.chat.ChatModel;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@AiAgent(name = "activity-subagent")
@CustomLog
@Service
@RequiredArgsConstructor
public class ActivityAgentFactory {

  private final ActivityAgentTemplate.Builder attractionAgentBuilder;
  private final ActivityAgentStore activityAgentStore;

    /**
     * The AiAgentProcessor will automatically inject the model defined
     * in YAML for "activity-subagent" into this field.
     */
    protected ChatModel chatModel;
    protected String persona;
    protected Map<String, String> taskInstructions = new HashMap<>();

    protected List<AgentTool> tools;
    protected List<AgentTool> knowledgeTools;

  public AbstractFormattedAgent<ActivityResponse> createAttractionAgent(String attractionType) {
    var attractionAgent =
        attractionAgentBuilder
            .copy()
            .setChatModel(chatModel)
            .setPersona(persona)
            .setTaskInstructions(taskInstructions)
            .setAttractionType(attractionType.toLowerCase())
            .setAgentName(attractionType)
                .setTools(tools)
                .setKnowledgeTools(knowledgeTools)
            .build();
    activityAgentStore.put(attractionType.toLowerCase(), attractionAgent);
    return attractionAgent;
  }

  public List<AbstractFormattedAgent<ActivityResponse>> createAttractionAgentsFromSpecification(
      ActivitiesSpecification specification) {
    log.info(
        "Creating attraction agents from specification {}",
        specification.getAgentsSpecifications().stream()
            .map(ActivitiesSpecification.AttractionAgentSpecification::getAttractionType)
            .map(String::toLowerCase)
            .toList());
    if (specification.getAgentsSpecifications() == null) {
      return List.of();
    }

    return specification.getAgentsSpecifications().stream()
        .map(ActivitiesSpecification.AttractionAgentSpecification::getAttractionType)
        .map(
            (attractionType) -> {
              if (activityAgentStore.containsKey(attractionType.toLowerCase())) {
                log.info("Found attraction agent with type {}", attractionType);
                return activityAgentStore.get(attractionType);
              }
              return createAttractionAgent(attractionType);
            })
        .toList();
  }

  public List<String> createAttractionAgentsFromSpecificationAndGetNames(
      ActivitiesSpecification specification) {
    log.info(
        "Creating attraction agents from specification {}",
        specification.getAgentsSpecifications().stream()
            .map(ActivitiesSpecification.AttractionAgentSpecification::getAttractionType)
            .map(String::toLowerCase)
            .toList());
    if (specification.getAgentsSpecifications() == null) {
      return List.of();
    }

    List<String> agentNames = new ArrayList<>();

    var agents =
        specification.getAgentsSpecifications().stream()
            .map(ActivitiesSpecification.AttractionAgentSpecification::getAttractionType)
            .map(
                (attractionType) -> {
                  agentNames.add(attractionType);
                  if (activityAgentStore.containsKey(attractionType.toLowerCase())) {
                    log.info("Found attraction agent with type {}", attractionType);
                    return activityAgentStore.get(attractionType);
                  }
                  return createAttractionAgent(attractionType);
                })
            .toList();

    return agentNames;
  }
}
