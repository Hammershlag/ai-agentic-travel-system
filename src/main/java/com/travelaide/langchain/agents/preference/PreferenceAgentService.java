package com.travelaide.langchain.agents.preference;

import com.travelaide.langchain.agents.memory.ConversationMemoryStore;
import com.travelaide.langchain.preferences.Importance;
import com.travelaide.langchain.preferences.Preference;
import com.travelaide.langchain.preferences.PreferenceStore;
import com.travelaide.langchain.preferences.Preferences;
import dev.langchain4j.data.message.ChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PreferenceAgentService {
  private final PreferenceAgent preferenceAgent;
  private final ConversationMemoryStore conversationMemoryStore;
  private final PreferenceStore preferenceStore;

  public List<Preference> extractPreferencesFromRecentMessages(
      String conversationId, int lastNMessages) {

    List<ChatMessage> allMessages = conversationMemoryStore.getMessages(conversationId);

    if (allMessages == null || allMessages.isEmpty()) {
      return new ArrayList<>();
    }

    int startIndex = Math.max(0, allMessages.size() - lastNMessages);
    List<ChatMessage> recentMessages = allMessages.subList(startIndex, allMessages.size());

    StringBuilder promptBuilder = new StringBuilder();
    promptBuilder.append(
        "Analyze the following recent conversation messages and extract any travel preferences: \n\n");

    for (ChatMessage message : recentMessages) {
      promptBuilder.append(message.type()).append(": ").append(message).append("\n");
    }

    promptBuilder.append("\nSave the extracted preferences using savePreferences tool.");

    Preferences result = preferenceAgent.process(conversationId, promptBuilder.toString(), PreferenceTask.CONVERSATION);
    return result.getPreferences();
  }

  public List<Preference> analyzeConversationForPreferenceUpdate(String conversationId) {
    List<ChatMessage> allMessages = conversationMemoryStore.getMessages(conversationId);

    if (allMessages == null || allMessages.isEmpty()) {
      return new ArrayList<>();
    }

    Map<String, Preference> localPreferences = preferenceStore.getPreferences(conversationId);

    StringBuilder promptBuilder = new StringBuilder();
    promptBuilder
        .append("Current preferences already stored locally:\n\n")
        .append(localPreferences)
        .append("\n\n")
        .append("Full conversation:\n\n");

    for (ChatMessage message : allMessages) {
      promptBuilder.append(message.type()).append(": ").append(message).append("\n");
    }

    Preferences result = preferenceAgent.process(conversationId, promptBuilder.toString(), PreferenceTask.ANALYSIS);
    var preferences = result.getPreferences();
    if (preferences != null && !preferences.isEmpty())
        return preferences;
    else
      return assignDefaultImportance(conversationId);
  }

    private List<Preference> assignDefaultImportance(String conversationId) {
        Map<String, Preference> localPreferences = preferenceStore.getPreferences(conversationId);
        List<Preference> res = new ArrayList<>();
        for(Map.Entry<String, Preference> entry : localPreferences.entrySet()) {
            if (entry.getValue().getImportance() == null) {
                entry.getValue().setImportance(Importance.NEUTRAL);
                res.add(entry.getValue());
            }
        }
        return res;
    }
}
