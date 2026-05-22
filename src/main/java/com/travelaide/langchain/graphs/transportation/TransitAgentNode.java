package com.travelaide.langchain.graphs.transportation;

import com.travelaide.langchain.agents.transportation.subagents.DirectionsAgentResponse;
import com.travelaide.langchain.agents.transportation.subagents.transit.TransitAgent;
import com.travelaide.langchain.graphs.domainSubGraph.TransportationSubGraphNode;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.node.state.Node;
import com.travelaide.node.state.NodeInformation;
import com.travelaide.node.state.NodeInformationStore;
import com.travelaide.node.state.NodeState;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@CustomLog
@Component
@RequiredArgsConstructor
public class TransitAgentNode extends Node<TransportationSubGraph.TransportationSubGraphState, DirectionsAgentResponse> {
  private final TransitAgent transitAgent;
  public static final String NODE_ID = "googleDirectionsTransit";
  private final NodeInformationStore nodeInformationStore;
  private final ExecutorService graphExecutorService;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(
      TransportationSubGraph.TransportationSubGraphState state) {

    return CompletableFuture.supplyAsync(
        () -> {
          log.info("[TransportationProvider:{}] Started", NODE_ID);
          nodeInformationStore.updateNodeInformation(TransitAgentNode.NODE_ID, NodeState.RUNNING);

          if (transitAgent == null) {
            log.warn(
                "[TransportationProvider:{}] TransitAgent is null. Returning empty result.",
                NODE_ID);
            nodeInformationStore.updateNodeInformation(TransitAgentNode.NODE_ID, NodeState.FAILED);
            return Map.of(
                TransportationSubGraph.TransportationSubGraphState.TRANSIT_RESPONSE_KEY,
                "Error processing transit agent: TransitAgent is not initialized");
          }

          var prefreces = state.getTransitResponse();

          String prompt =
              String.format(
                  "Current user transportation preferences: %s; Current date and time: %s - plan dates no older than the current date",
                  prefreces.toString(), LocalDateTime.now());

          var response = transitAgent.process(state.getConversationId(), prompt);

          log.info("[TransportationProvider:{}] Finished", NODE_ID);
          nodeInformationStore.updateNodeInformation(TransitAgentNode.NODE_ID, NodeState.COMPLETED);

          return Map.of(
              TransportationSubGraph.TransportationSubGraphState.TRANSIT_RESPONSE_KEY, response);
        },
        graphExecutorService);
  }

    @Override
    protected String getResponseKey() {
        return TransportationSubGraph.TransportationSubGraphState.TRANSIT_RESPONSE_KEY;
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
        .name("Google Directions Transit Agent")
        .description("Agent that provides transit directions using Google Directions API")
        .parentNodeId(TransportationSubGraphNode.NODE_ID)
        .prev(List.of(TransportationDomainSplitPreferencesNode.NODE_ID))
        .next(List.of(TransportationCollectorNode.NODE_ID))
        .build();
  }
}
