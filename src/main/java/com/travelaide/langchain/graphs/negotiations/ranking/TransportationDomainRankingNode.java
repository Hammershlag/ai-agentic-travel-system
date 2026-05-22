package com.travelaide.langchain.graphs.negotiations.ranking;

import com.travelaide.langchain.agents.domain.DomainEvaluationResponse;
import com.travelaide.langchain.agents.domain.DomainWorkMode;
import com.travelaide.langchain.agents.transportation.domain.TransportationDomainAgent;
import com.travelaide.langchain.graphs.domainSubGraph.NegotiationsSubGraphNode;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.langchain.graphs.negotiations.NegotiationsSubGraph;
import com.travelaide.node.state.Node;
import com.travelaide.node.state.NodeInformation;
import com.travelaide.node.state.NodeInformationStore;
import com.travelaide.node.state.NodeState;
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
public class TransportationDomainRankingNode extends Node<NegotiationsSubGraph.NegotiationsState, DomainEvaluationResponse> {

  public static final String NODE_ID = "transportation_ranking_node";
  private final TransportationDomainAgent agent;
  private final NodeInformationStore nodeInformationStore;
  private final ExecutorService executorService;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public CompletableFuture<Map<String, Object>> execute(
      NegotiationsSubGraph.NegotiationsState state) {
    return CompletableFuture.supplyAsync(
        () -> {
          log.info("[{}] Ranking started", NODE_ID);
          nodeInformationStore.updateNodeInformation(getNodeId(), NodeState.RUNNING);

          try {
            String input =
                String.format(
                    """
                        USER PREFERENCES:
                        %s

                        AVAILABLE ACCOMMODATION:
                        %s

                        AVAILABLE ACTIVITIES:
                        %s

                        AVAILABLE TRANSPORTATION:
                        %s
                        """,
                    state.getUserPreferences(),
                    state.getRawAccommodation(),
                    state.getRawActivities(),
                    state.getRawTransportation());

            DomainEvaluationResponse response =
                agent.process(state.getConversationId(), input, DomainWorkMode.RANKING);

            nodeInformationStore.updateNodeInformation(getNodeId(), NodeState.COMPLETED);

            return Map.of(
                NegotiationsSubGraph.NegotiationsState.RANKING_TRANSPORTATION_RESPONSE_KEY,
                response);

          } catch (Exception e) {
            log.error("[{}] Ranking failed", NODE_ID, e);
            nodeInformationStore.updateNodeInformation(getNodeId(), NodeState.FAILED);
            throw e;
          }
        },
        executorService);
  }

    @Override
    protected String getResponseKey() {
        return NegotiationsSubGraph.NegotiationsState.RANKING_TRANSPORTATION_RESPONSE_KEY;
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
        .name("Transportation Ranking")
        .description("Ranks available transportation options based on user preferences.")
        .parentNodeId(NegotiationsSubGraphNode.NODE_ID)
        .prev(List.of())
        .next(List.of(RankingCollectorNode.NODE_ID))
        .build();
  }
}
