package com.travelaide.langchain.graphs.domainSubGraph;

import com.travelaide.langchain.graphs.activities.ActivitiesSubGraph;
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

@CustomLog
@Component
@RequiredArgsConstructor
public class ActivitiesSubGraphNode extends Node<DomainsSubGraph.DomainSubGraphState, Map> {
  private final ExecutorService graphExecutorService;
  public static final String NODE_ID = "activities_subgraph";
  private final NodeInformationStore nodeInformationStore;
  private final CompiledGraph<ActivitiesSubGraph.ActivitiesSubGraphState> activitiesSubGraph;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(DomainsSubGraph.DomainSubGraphState state) {
    return CompletableFuture.supplyAsync(
        () -> {

          log.info("[ActivitiesSubGraph] Started");
          nodeInformationStore.updateNodeInformation(
              ActivitiesSubGraphNode.NODE_ID, NodeState.RUNNING);

          var conversationId = state.getConversationId();
          Map<String, Object> initialData =
              Map.of(
                  ActivitiesSubGraph.ActivitiesSubGraphState.ACTIVITIES_PREFERENCES_KEY,
                  state.getActivityPreferences(),
                  ActivitiesSubGraph.ActivitiesSubGraphState.GENERAL_PREFERENCES_KEY,
                  state.getGeneralPreferences(),
                  DomainsSubGraph.DomainSubGraphState.CONVERSATION_ID_KEY,
                  List.of(conversationId));

          RunnableConfig config = RunnableConfig.builder().threadId(conversationId).build();
          var activitiesState = activitiesSubGraph.invoke(initialData, config).orElseThrow();

          return Map.of(
              DomainsSubGraph.DomainSubGraphState.ACTIVITIES_RESPONSE_KEY,
              activitiesState.getActivitiesResponse());
        },
        graphExecutorService);
  }

  public static NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(NODE_ID)
        .name("Activities SubGraph Node")
        .description(
            "Executes activity agents to gather activity options based on user preferences.")
        .type(NodeType.GRAPH)
        .parentNodeId(DomainsSubGraphNode.NODE_ID)
        .prev(List.of("START"))
        .next(List.of(DomainResponseCollectorNode.NODE_ID))
        .build();
  }

    @Override
    protected String getResponseKey() {
        return DomainsSubGraph.DomainSubGraphState.ACTIVITIES_RESPONSE_KEY;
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
