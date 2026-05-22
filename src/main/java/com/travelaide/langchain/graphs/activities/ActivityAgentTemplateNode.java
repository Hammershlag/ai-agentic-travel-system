package com.travelaide.langchain.graphs.activities;

import com.travelaide.langchain.agents.activities.ActivityResponse;
import com.travelaide.langchain.agents.activities.storage.ActivityAgentStore;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.node.state.Node;
import com.travelaide.node.state.NodeInformation;
import com.travelaide.node.state.NodeInformationStore;
import com.travelaide.node.state.NodeState;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@CustomLog
@RequiredArgsConstructor
public class ActivityAgentTemplateNode extends Node<ActivitiesSubAgentsGraph.ActivitiesSubAgentGraphState, Map> {

  private final String agentName;
  private final ActivityAgentStore activityAgentStore;
  private final NodeInformationStore nodeInformationStore;
  private final ExecutorService executorService;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  public static final String NODE_ID = "activity_provider";

  @Override
  public String getNodeId() {
    return NODE_ID + "_" + agentName;
  }

  @Override
  public CompletableFuture<Map<String, Object>> execute(
      ActivitiesSubAgentsGraph.ActivitiesSubAgentGraphState state) {
    return CompletableFuture.supplyAsync(
        () -> {
          log.info("[ActivityProvider:{}] Started", getNodeId());
          nodeInformationStore.updateNodeInformation(getNodeId(), NodeState.RUNNING);

          var activityAgent = activityAgentStore.get(agentName.toLowerCase());

          if (activityAgent == null) {
            log.warn(
                "[ActivityProvider:{}] No agent found in store. Returning empty result.",
                getNodeId());
            nodeInformationStore.updateNodeInformation(getNodeId(), NodeState.FAILED);
            return Map.of(
                ActivitiesSubAgentsGraph.ActivitiesSubAgentGraphState.ACTIVITY_RESPONSES_KEY,
                Map.of(
                    "providerId",
                    agentName,
                    "results",
                    null,
                    "error",
                    "Agent not found for provider: " + agentName));
          }

          log.info("[ActivityProvider:{}] Created agent of type {}", agentName, agentName);

          var activityPreferences = state.getActivitiesPreferences();
          var generalPreferences = state.getGeneralPreferences();

          String prompt =
              String.format(
                  "Current user activity preferences: %s; General context %s",
                  activityPreferences, generalPreferences);

          ActivityResponse response = activityAgent.process(state.getConversationId(), prompt);

          log.info(
              "[ActivityProvider:{}] Completed processing with results: {}", getNodeId(), response);
          nodeInformationStore.updateNodeInformation(getNodeId(), NodeState.COMPLETED);

          return Map.of(
              ActivitiesSubAgentsGraph.ActivitiesSubAgentGraphState.ACTIVITY_RESPONSES_KEY,
              Map.of(
                  "providerId", agentName,
                  "results", response));
        },
        executorService);
  }

    @Override
    protected String getResponseKey() {
        return ActivitiesSubAgentsGraph.ActivitiesSubAgentGraphState.ACTIVITY_RESPONSES_KEY;
    }

    @Override
    protected MockWrapper getMockWrapper() {
        return mockWrapper;
    }

    @Override
    protected GraphMockService getMockService() {
        return mockService;
    }

  public NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(getNodeId())
        .name("Activity Provider Node - " + agentName)
        .description(
            "Node that processes activity preferences using the " + agentName + " activity agent.")
        .parentNodeId(ActivitiesSubAgentsNode.NODE_ID)
        .prev(List.of("START"))
        .next(List.of(ActivityCollectorNode.NODE_ID))
        .build();
  }
}
