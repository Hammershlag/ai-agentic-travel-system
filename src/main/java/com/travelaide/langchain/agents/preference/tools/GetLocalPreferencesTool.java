package com.travelaide.langchain.agents.preference.tools;

import com.travelaide.langchain.AgentTool;
import com.travelaide.langchain.preferences.Preference;
import com.travelaide.langchain.preferences.PreferenceStore;
import dev.langchain4j.agent.tool.ToolSpecification;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@CustomLog
@Component
@RequiredArgsConstructor
public class GetLocalPreferencesTool implements AgentTool<Map<String, Preference>, Void> {

  private final PreferenceStore preferenceStore;

  @Override
  public ToolSpecification toSpecification() {
    return ToolSpecification.builder()
        .name("getLocalPreferences")
        .description("Retrieve temporary preferences collected during the conversation")
        .build();
  }

  @Override
  public Map<String, Preference> execute(Void unused, String conversationId) {
    log.info("[Assistant] Retrieving local preferences");
    var pref = preferenceStore.getPreferences(conversationId);
    log.info("[Assistant] Retrieved local preferences: {}", pref);
    return pref;
  }
}
