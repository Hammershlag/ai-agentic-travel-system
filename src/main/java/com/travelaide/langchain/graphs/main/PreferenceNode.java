package com.travelaide.langchain.graphs.main;

import com.travelaide.langchain.agents.preference.PreferenceAgentService;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.langchain.preferences.Preference;
import com.travelaide.langchain.preferences.PreferenceService;
import com.travelaide.langchain.preferences.PreferenceStore;
import com.travelaide.langchain.preferences.Type;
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

@Component
@CustomLog
@RequiredArgsConstructor
public class PreferenceNode extends Node<MainGraph.MainState, List> {

  public static final String NODE_ID = "preference";
  private final PreferenceAgentService preferenceAgentService;
  private final ExecutorService graphExecutorService;
  private final PreferenceService preferenceService;
  private final PreferenceStore preferenceStore;
  private final NodeInformationStore nodeInformationStore;
    private final MockWrapper mockWrapper;
    private final GraphMockService mockService;

  @Override
  public String getNodeId() {
    return NODE_ID;
  }

  @Override
  public CompletableFuture<Map<String, Object>> execute(MainGraph.MainState state) {
    return CompletableFuture.supplyAsync(
        () -> {
          log.info("--- PreferenceNode started ---");
          nodeInformationStore.updateNodeInformation(PreferenceNode.NODE_ID, NodeState.RUNNING);

          String conversationId = state.getConversationId();
          Map<String, Preference> preferences = preferenceStore.getPreferences(conversationId);
          if (preferences.isEmpty()) {
            log.info("[PreferenceAgent]: Retrieving persisted preferences.");
            Map<String, String> persistedPrefs = preferenceService.getPreferenceKeysAndValues();
            for (Map.Entry<String, String> entry : persistedPrefs.entrySet()) {
              log.info(
                  "[conv-id:{}] Adding persisted preference to local {}: {}",
                  conversationId,
                  entry.getKey(),
                  entry.getValue());
              preferenceStore.savePreference(entry.getKey(), entry.getValue(), Type.PERSISTED, conversationId);
            }
          }

          List<Preference> preferenceResponse =
              preferenceAgentService.extractPreferencesFromRecentMessages(conversationId, 6);

          log.info("Preference extraction completed: {}", preferenceResponse);



          if (state.isAssistantDone()) {
            log.info("Performing full preference analysis and update.");
            preferenceResponse = preferenceAgentService.analyzeConversationForPreferenceUpdate(conversationId);
            log.info("Preferences with importance extracted: {}", preferenceResponse);
            var updated = preferenceService.updatePreferences(preferenceResponse);
            if (updated != null) {
              log.info(
                  "Preferences updated successfully in the database. New preferences list: {}",
                  updated);
            }
          }

          log.info("--- PreferenceNode finished ---");
          nodeInformationStore.updateNodeInformation(PreferenceNode.NODE_ID, NodeState.COMPLETED);

        List<Object> responseList = preferenceResponse != null ? List.of(preferenceResponse) : List.of();
        return Map.of(MainGraph.MainState.PREFERENCE_RESPONSE_KEY, responseList);
        },
        graphExecutorService);
  }

    @Override
    protected String getResponseKey() {
        return MainGraph.MainState.PREFERENCE_RESPONSE_KEY;
    }

    @Override
    protected MockWrapper getMockWrapper() {
        return mockWrapper;
    }

    @Override
    protected GraphMockService getMockService() {
        return mockService;
    }

  public static NodeInformation getNodeInformation() {
    return NodeInformation.builder()
        .id(NODE_ID)
        .name("Preference Node")
        .description(
            "Processes user-assistant conversation through Preference Agent "
                + "to extract user's long- and short-term travel preferences.")
        .prev(List.of(AssistantNode.NODE_ID))
        .next(List.of(CoordinatorNode.NODE_ID))
        .build();
  }
}
