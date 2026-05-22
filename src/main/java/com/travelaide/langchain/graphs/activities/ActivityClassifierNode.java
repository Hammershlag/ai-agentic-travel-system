package com.travelaide.langchain.graphs.activities;

import com.travelaide.langchain.agents.activities.ActivityAgentFactory;
import com.travelaide.langchain.agents.activities.classification.ActivitiesSpecification;
import com.travelaide.langchain.agents.activities.classification.ActivityClassifierAgent;
import com.travelaide.langchain.graphs.domainSubGraph.ActivitiesSubGraphNode;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.node.state.Node;
import com.travelaide.node.state.NodeInformation;
import com.travelaide.node.state.NodeInformationStore;
import com.travelaide.node.state.NodeState;
import com.travelaide.node.state.NodeType;
import com.travelaide.utils.jsonschema.JsonParsableMap;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@CustomLog
@Component
@RequiredArgsConstructor
public class ActivityClassifierNode extends Node<ActivitiesSubGraph.ActivitiesSubGraphState, List> {

  private final ExecutorService graphExecutorService;
  private final ActivityClassifierAgent activityClassifierAgent;
  private final ActivityAgentFactory activityAgentFactory;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  public static final String NODE_ID = "activity_classifier";
  private final NodeInformationStore nodeInformationStore;

  @Override
  public CompletableFuture<Map<String, Object>> execute(
      ActivitiesSubGraph.ActivitiesSubGraphState state) {
    return CompletableFuture.supplyAsync(
        () -> {
          log.info("[ActivityClassifier] Starting classification of activities");
          nodeInformationStore.updateNodeInformation(
              ActivityClassifierNode.NODE_ID, NodeState.RUNNING);

          var generalPreferences = state.getGeneralPreferences();
          var activitiesPreferences = state.getActivitiesPreferences();

          log.info("[ActivityClassifier] General preferences: {}", generalPreferences);
          log.info("[ActivityClassifier] Activities preferences: {}", activitiesPreferences);

          JsonParsableMap generalPrefsMap;
          JsonParsableMap activitiesPrefsMap;

          if (generalPreferences instanceof JsonParsableMap) {
            generalPrefsMap = (JsonParsableMap) generalPreferences;
          } else {
            generalPrefsMap = new JsonParsableMap(new ArrayList<>());
            generalPrefsMap
                .getEntries()
                .add(new JsonParsableMap.Entry("general", generalPreferences.toString()));
          }

          if (activitiesPreferences instanceof JsonParsableMap) {
            activitiesPrefsMap = (JsonParsableMap) activitiesPreferences;
          } else {
            activitiesPrefsMap = new JsonParsableMap(new ArrayList<>());
            activitiesPrefsMap
                .getEntries()
                .add(new JsonParsableMap.Entry("activities", activitiesPreferences.toString()));
          }

          var joinedContext = JsonParsableMap.join(generalPrefsMap, activitiesPrefsMap);

          // Use classifier agent to determine which activity agents to create
          log.info(
              "[ActivityClassifier] Joined context for classifier: {}", joinedContext.toString());
          var specification =
              activityClassifierAgent.process(state.getConversationId(), joinedContext.toString());
          log.info("[ActivityClassifier] Classifier specification result: {}", specification);

          if (specification == null
              || specification.getAgentsSpecifications() == null
              || specification.getAgentsSpecifications().isEmpty()) {
            log.warn("[ActivityClassifier] No agent specifications returned by classifier");
            nodeInformationStore.updateNodeInformation(
                ActivityClassifierNode.NODE_ID, NodeState.FAILED);
            return Map.of(
                ActivitiesSubGraph.ActivitiesSubGraphState.ACTIVITY_AGENTS_KEY, new ArrayList<>());
          }

          log.info(
              "[ActivityClassifier] Attraction types determined by classifier: {}",
              specification.getAgentsSpecifications().stream()
                  .map(ActivitiesSpecification.AttractionAgentSpecification::getAttractionType)
                  .toList());

          // Create activity agents based on specification
          List<String> activityAgentNames =
              activityAgentFactory.createAttractionAgentsFromSpecificationAndGetNames(
                  specification);

          log.info("[ActivityClassifier] Created activity agents: {}", activityAgentNames);
          nodeInformationStore.updateNodeInformation(
              ActivityClassifierNode.NODE_ID, NodeState.COMPLETED);

          return Map.of(
              ActivitiesSubGraph.ActivitiesSubGraphState.ACTIVITY_AGENTS_KEY,
              new ArrayList<>(activityAgentNames));
        },
        graphExecutorService);
  }

    @Override
    protected String getResponseKey() {
        return ActivitiesSubGraph.ActivitiesSubGraphState.ACTIVITY_AGENTS_KEY;
    }

    @Override
    protected MockWrapper getMockWrapper() {
        return mockWrapper;
    }

    @Override
    protected GraphMockService getMockService() {
        return mockService;
    }

  @Override
  public String getNodeId() {
    return NODE_ID;
  }

  public static NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(NODE_ID)
        .name("Activity Classifier")
        .description("Classifies user preferences to determine which activity agents to create")
        .type(NodeType.NODE)
        .parentNodeId(ActivitiesSubGraphNode.NODE_ID)
        .prev(List.of("START"))
        .next(List.of(ActivitiesSubAgentsNode.NODE_ID))
        .build();
  }
}
