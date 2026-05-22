package com.travelaide.langchain.graphs.accommodation;

import com.travelaide.langchain.graphs.domainSubGraph.AccommodationSubGraphNode;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.node.state.Node;
import com.travelaide.node.state.NodeInformation;
import com.travelaide.node.state.NodeInformationStore;
import com.travelaide.node.state.NodeState;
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
public class AccommodationCollectorNode extends Node<AccommodationSubGraph.AccommodationSubGraphState, JsonParsableMap> {

  private final ExecutorService graphExecutorService;

  public static final String NODE_ID = "accommodation_collector";
  private final NodeInformationStore nodeInformationStore;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(
      AccommodationSubGraph.AccommodationSubGraphState state) {
    return CompletableFuture.supplyAsync(
        () -> {
          log.info("[AccommodationCollector] Collecting accommodation provider responses");
          nodeInformationStore.updateNodeInformation(
              AccommodationCollectorNode.NODE_ID, NodeState.RUNNING);

          JsonParsableMap aggregated = new JsonParsableMap(new ArrayList<>());

          var hotelResponses = state.getHotelResponse();
          String hotelValue = String.valueOf(hotelResponses);
          aggregated.getEntries().add(new JsonParsableMap.Entry("hotel", hotelValue));

          log.info("[AccommodationCollector] Aggregated keys: {}", aggregated);
          nodeInformationStore.updateNodeInformation(
              AccommodationCollectorNode.NODE_ID, NodeState.COMPLETED);

          return Map.of(
              AccommodationSubGraph.AccommodationSubGraphState.ACCOMMODATION_KEY, aggregated);
        },
        graphExecutorService);
  }

    @Override
    protected String getResponseKey() {
        return AccommodationSubGraph.AccommodationSubGraphState.ACCOMMODATION_KEY;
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
        .name("Accommodation Collector Node")
        .description("Collects accommodation provider responses.")
        .parentNodeId(AccommodationSubGraphNode.NODE_ID)
        .prev(List.of(HotelAgentNode.NODE_ID))
        .next(List.of("END"))
        .build();
  }
}
