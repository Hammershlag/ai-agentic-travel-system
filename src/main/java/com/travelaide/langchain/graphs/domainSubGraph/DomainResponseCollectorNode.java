package com.travelaide.langchain.graphs.domainSubGraph;

import com.travelaide.langchain.graphs.activities.ActivitiesSubAgentsNode;
import com.travelaide.langchain.graphs.main.DomainsSubGraphNode;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.node.state.Node;
import com.travelaide.node.state.NodeInformation;
import com.travelaide.node.state.NodeInformationStore;
import com.travelaide.node.state.NodeState;
import com.travelaide.node.state.NodeType;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@CustomLog
@Component
@RequiredArgsConstructor
public class DomainResponseCollectorNode extends Node<DomainsSubGraph.DomainSubGraphState, Map> {
  private final ExecutorService graphExecutorService;
  public static final String NODE_ID = "domain_response_collector_node";
  private final NodeInformationStore nodeInformationStore;
  private final MockWrapper mockWrapper;
  private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(DomainsSubGraph.DomainSubGraphState state) {
    return CompletableFuture.supplyAsync(
        () -> {
          nodeInformationStore.updateNodeInformation(
              DomainResponseCollectorNode.NODE_ID, NodeState.RUNNING);
          var accommodationResponse = state.getAccommodationResponse();
          var activityResponse = state.getActivityResponse();
          var transportationResponse = state.getTransportationResponse();
          log.info("--- Collecting results from all domain subgraphs ---");
          log.info("Accommodation: {}", accommodationResponse);
          log.info("Activities: {}", activityResponse);
          log.info("Transportation: {}", transportationResponse);
          log.info("--- All domain subgraphs completed ---");
          nodeInformationStore.updateNodeInformation(
              DomainResponseCollectorNode.NODE_ID, NodeState.COMPLETED);
          return Map.of(
              DomainsSubGraph.DomainSubGraphState.ACTIVITIES_RESPONSE_KEY,
              activityResponse,
              DomainsSubGraph.DomainSubGraphState.ACCOMMODATION_RESPONSE_KEY,
              accommodationResponse,
              DomainsSubGraph.DomainSubGraphState.TRANSPORTATION_RESPONSE_KEY,
              transportationResponse);
        },
        graphExecutorService);
  }

  public static NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(NODE_ID)
        .name("Domain Response Collector Node")
        .description("Collects and logs responses from all domain subgraphs.")
        .type(NodeType.NODE)
        .parentNodeId(DomainsSubGraphNode.NODE_ID)
        .prev(
            List.of(
                AccommodationSubGraphNode.NODE_ID,
                ActivitiesSubAgentsNode.NODE_ID,
                TransportationSubGraphNode.NODE_ID))
        .next(List.of(NegotiationsSubGraphNode.NODE_ID))
        .build();
  }

    @Override
    protected String getResponseKey() {
        return "aggregated_domain_responses";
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
}
