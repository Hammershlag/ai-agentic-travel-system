package com.travelaide.langchain.graphs.domainSubGraph;

import com.travelaide.langchain.graphs.accommodation.AccommodationSubGraph;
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
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.RunnableConfig;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Component
@CustomLog
@RequiredArgsConstructor
public class AccommodationSubGraphNode extends Node<DomainsSubGraph.DomainSubGraphState, List> {
  private final ExecutorService graphExecutorService;
  public static final String NODE_ID = "accommodation_subgraph";
  private final CompiledGraph<AccommodationSubGraph.AccommodationSubGraphState>
      accommodationSubGraph;
  private final NodeInformationStore nodeInformationStore;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(DomainsSubGraph.DomainSubGraphState state) {
    return CompletableFuture.supplyAsync(
        () -> {

          log.info("--- AccommodationSubGraphNode started ---");
          nodeInformationStore.updateNodeInformation(
              AccommodationSubGraphNode.NODE_ID, NodeState.RUNNING);
          var conversationId = state.getConversationId();
          Map<String, Object> initialData =
              Map.of(
                  AccommodationSubGraph.AccommodationSubGraphState.ACCOMMODATION_PREFERENCES_KEY,
                  state.getAccommodationPreferences(),
                  AccommodationSubGraph.AccommodationSubGraphState.GENERAL_PREFERENCES_KEY,
                  state.getGeneralPreferences(),
                  AccommodationSubGraph.AccommodationSubGraphState.CONVERSATION_ID_KEY,
                  List.of(state.getConversationId()));
          RunnableConfig config = RunnableConfig.builder().threadId(conversationId).build();
          var accommodationState = accommodationSubGraph.invoke(initialData, config).orElseThrow();
          log.info("--- AccommodationSubGraphNode finished ---");
          nodeInformationStore.updateNodeInformation(
              AccommodationSubGraphNode.NODE_ID, NodeState.COMPLETED);

          return Map.of(
              DomainsSubGraph.DomainSubGraphState.ACCOMMODATION_RESPONSE_KEY,
              List.of(accommodationState.getAccommodationResponse()));
        },
        graphExecutorService);
  }

  public static NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(NODE_ID)
        .name("Accommodation SubGraph Node")
        .description("Processes accommodation preferences using the Accommodation SubGraph.")
        .type(NodeType.GRAPH)
        .parentNodeId(DomainsSubGraphNode.NODE_ID)
        .prev(List.of("START"))
        .next(List.of(DomainResponseCollectorNode.NODE_ID))
        .build();
  }

    @Override
    protected String getResponseKey() {
        return DomainsSubGraph.DomainSubGraphState.ACCOMMODATION_RESPONSE_KEY;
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
