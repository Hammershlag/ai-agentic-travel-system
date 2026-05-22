package com.travelaide.langchain.graphs.domainSubGraph;

import com.travelaide.langchain.graphs.main.DomainsSubGraphNode;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.langchain.graphs.transportation.TransportationSubGraph;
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
public class TransportationSubGraphNode extends Node<DomainsSubGraph.DomainSubGraphState, Object> {
  private final ExecutorService graphExecutorService;
  public static final String NODE_ID = "transportation_subgraph";
  private final CompiledGraph<TransportationSubGraph.TransportationSubGraphState>
      transportationSubGraph;
  private final NodeInformationStore nodeInformationStore;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(DomainsSubGraph.DomainSubGraphState state) {
    return CompletableFuture.supplyAsync(
        () -> {
          log.info("--- TransportationSubGraphNode started ---");
          nodeInformationStore.updateNodeInformation(
              TransportationSubGraphNode.NODE_ID, NodeState.RUNNING);
          var conversationId = state.getConversationId();
          Map<String, Object> initialData =
              Map.of(
                  TransportationSubGraph.TransportationSubGraphState.TRANSPORTATION_PREFERENCES_KEY,
                  state.getTransportationPreferences(),
                  TransportationSubGraph.TransportationSubGraphState.GENERAL_PREFERENCES_KEY,
                  state.getGeneralPreferences(),
                  TransportationSubGraph.TransportationSubGraphState.CONVERSATION_ID_KEY,
                  List.of(conversationId));
          RunnableConfig config = RunnableConfig.builder().threadId(conversationId).build();
          var transportationState =
              transportationSubGraph.invoke(initialData, config).orElseThrow();
          log.info("--- TransportationSubGraphNode finished ---");
          nodeInformationStore.updateNodeInformation(
              TransportationSubGraphNode.NODE_ID, NodeState.COMPLETED);

          return Map.of(
              DomainsSubGraph.DomainSubGraphState.TRANSPORTATION_RESPONSE_KEY,
              transportationState.getTransportationResponse());
        },
        graphExecutorService);
  }

  public static NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(NODE_ID)
        .name("Transportation SubGraph Node")
        .description("Processes transportation preferences using the Transportation SubGraph.")
        .type(NodeType.GRAPH)
        .parentNodeId(DomainsSubGraphNode.NODE_ID)
        .prev(List.of("START"))
        .next(List.of(DomainResponseCollectorNode.NODE_ID))
        .build();
  }

    @Override
    protected String getResponseKey() {
        return DomainsSubGraph.DomainSubGraphState.TRANSPORTATION_RESPONSE_KEY;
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
