package com.travelaide.langchain.graphs.accommodation;

import com.travelaide.langchain.agents.accommodation.subagents.HotelAgent;
import com.travelaide.langchain.agents.accommodation.subagents.HotelAgentResponse;
import com.travelaide.langchain.graphs.domainSubGraph.AccommodationSubGraphNode;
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
public class HotelAgentNode extends Node<AccommodationSubGraph.AccommodationSubGraphState, HotelAgentResponse> {

  private final HotelAgent hotelAgent;
  public static final String NODE_ID = "hotel";
  private final NodeInformationStore nodeInformationStore;
  private final ExecutorService graphExecutorService;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(
      AccommodationSubGraph.AccommodationSubGraphState state) {

    return CompletableFuture.supplyAsync(
        () -> {
          log.info("[AccommodationProvider:{}] Started", NODE_ID);
          nodeInformationStore.updateNodeInformation(NODE_ID, NodeState.RUNNING);

          if (hotelAgent == null) {
            log.warn(
                "[AccommodationProvider:{}] HotelAgent is null. Returning empty result.", NODE_ID);
            nodeInformationStore.updateNodeInformation(NODE_ID, NodeState.FAILED);
            return Map.of(
                AccommodationSubGraph.AccommodationSubGraphState.HOTEL_RESPONSE_KEY,
                Map.of(
                    "providerId", NODE_ID, "results", null, "error", "HotelAgent not initialized"));
          }

          var generalPreferences = state.getGeneralPreferences();
          var hotelPreferences = state.getHotelPreferences();

          String prompt =
              String.format(
                  "Current user hotel preferences: %s; General preferences: %s; Current date and time: %s - plan dates no older than the current date",
                  hotelPreferences.toString(),
                  generalPreferences.toString(),
                      LocalDateTime.now());

          var response = hotelAgent.process(state.getConversationId(), prompt);

          log.info("[AccommodationProvider:{}] Finished", NODE_ID);
          nodeInformationStore.updateNodeInformation(NODE_ID, NodeState.COMPLETED);

          return Map.of(
              AccommodationSubGraph.AccommodationSubGraphState.HOTEL_RESPONSE_KEY,
              Map.of(
                  "providerId", NODE_ID,
                  "results", response));
        },
        graphExecutorService);
  }

    @Override
    protected String getResponseKey() {
        return AccommodationSubGraph.AccommodationSubGraphState.HOTEL_RESPONSE_KEY;
    }

    @Override
    protected MockWrapper getMockWrapper() { return mockWrapper; }

    @Override
    protected GraphMockService getMockService() { return mockService; }

  @Override
  public String getNodeId() {
    return NODE_ID;
  }

  public static NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(NODE_ID)
        .name("Hotel Agent Node")
        .description("Node that processes hotel accommodation requests using HotelAgent.")
        .parentNodeId(AccommodationSubGraphNode.NODE_ID)
        .prev(List.of(AccommodationDomainSplitPreferencesNode.NODE_ID))
        .next(List.of(AccommodationCollectorNode.NODE_ID))
        .build();
  }
}
