package com.travelaide.langchain.graphs.main;

import com.travelaide.langchain.agents.coordinator.CoordinatorAgent;
import com.travelaide.langchain.agents.coordinator.CoordinatorResponse;
import com.travelaide.langchain.agents.coordinator.CoordinatorTask;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.node.state.Node;
import com.travelaide.node.state.NodeInformation;
import com.travelaide.node.state.NodeInformationStore;
import com.travelaide.node.state.NodeState;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Component
@CustomLog
@RequiredArgsConstructor
public class CoordinatorNode extends Node<MainGraph.MainState, List> {
  private final CoordinatorAgent agent;

  public static final String NODE_ID = "coordinator";
  private final NodeInformationStore nodeInformationStore;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

    @Override
    protected Class<?> getResponseElementClass() {
        return CoordinatorResponse.class;
    }

  @Override
  public CompletableFuture<Map<String, Object>> execute(MainGraph.MainState state) {
    SecurityContext securityContext = SecurityContextHolder.getContext();

    return CompletableFuture.supplyAsync(
        () -> {
          SecurityContext previous = SecurityContextHolder.getContext();

          SecurityContextHolder.setContext(securityContext);
          try {
            log.info("--- CoordinatorNode started ---");
            nodeInformationStore.updateNodeInformation(CoordinatorNode.NODE_ID, NodeState.RUNNING);

            var preferences = state.getPreferences();
            String input;

            if (preferences != null) {
              if (!preferences.isEmpty()) {
                log.info("Received {} preferences from PreferenceNode", preferences.size());

                input =
                    preferences.stream()
                        .map(p -> String.format("%s: %s", p.getKey(), p.getValue()))
                        .collect(Collectors.joining(", ", "{", "}"));

                log.info("Formatted preferences for coordinator: {}", input);
              } else {
                log.warn(
                    "[WARN] Preferences list is empty. Using empty input for CoordinatorAgent.");
                input = "{}";
              }
            } else {
              log.warn(
                  "[WARN] Preferences not available or in unexpected format. Using empty input for CoordinatorAgent.");
              input = "{}";
            }

              CoordinatorResponse response = agent.process(
                      state.getConversationId(),
                      input,
                      CoordinatorTask.REFINE_PREFERENCES
              );

              // 3. Convert refined generalContext to the same "key: value" string format
              String refinedInput = response.getGeneralContext().getEntries().stream()
                      .map(e -> String.format("%s: %s", e.getKey(), e.getValue()))
                      .collect(Collectors.joining(", ", "{", "}"));

              // 4. Pass 2: Split into domains using the refined string
              response = agent.process(
                      state.getConversationId(),
                      refinedInput,
                      CoordinatorTask.SPLIT_DOMAINS
              );

              log.info("Agent Output: {}", response);
            log.info("--- CoordinatorNode finished ---");
            nodeInformationStore.updateNodeInformation(
                CoordinatorNode.NODE_ID, NodeState.COMPLETED);

            return Map.of(MainGraph.MainState.COORDINATOR_RESPONSE_KEY, List.of(response));
          } finally {
            SecurityContextHolder.setContext(previous);
          }
        });
  }
    @Override
    protected String getResponseKey() {
        return MainGraph.MainState.COORDINATOR_RESPONSE_KEY;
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
        .name("Coordinator Node")
        .description(
            "Processes user preferences from PreferenceNode and coordinates itinerary planning.")
        .prev(List.of(PreferenceNode.NODE_ID))
        .next(List.of(DomainsSubGraphNode.NODE_ID))
        .build();
  }
}
