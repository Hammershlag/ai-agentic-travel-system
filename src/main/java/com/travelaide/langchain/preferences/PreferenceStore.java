package com.travelaide.langchain.preferences;

import lombok.CustomLog;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@CustomLog
@Component
public class PreferenceStore {
  private final Map<String, UserPreferences> storage = new ConcurrentHashMap<>();

  public void savePreference(String key, String value, Type type, String conversationId) {
    if(key == null || value == null || conversationId == null) {
      log.warn("Cannot save preference: key, value, and conversationId must be non-null.");
      throw new NullPointerException("Cannot save preference: key, value, and conversationId must be non-null.");
    }
    log.info("[conv-id:{}] Adding temporary preference {}: {}", conversationId, key, value);
    String actualKey =
        storage
            .computeIfAbsent(conversationId, k -> new UserPreferences())
            .addPreference(key, value, type);
    if (!actualKey.equals(key)) {
      log.info(
          "[conv-id:{}] Key collision detected. Saved as {} instead of {}",
          conversationId,
          actualKey,
          key);
    }
    log.info(
        "Current preferences for conversation {}: {}",
        conversationId,
        storage.get(conversationId).getPreferences());
  }

  public void deletePreference(String key, String conversationId) {
    storage.computeIfAbsent(conversationId, k -> new UserPreferences()).removePreference(key);
    log.info("Removing preference \"{}\" from temporary storage", key);
  }

  public Map<String, Preference> getPreferences(String conversationId) {
    return storage.getOrDefault(conversationId, new UserPreferences()).getPreferences();
  }

  public void clearLocalPreferences(String conversationId) {
    storage.remove(conversationId);
  }

  @Data
  public static class UserPreferences {
    private Map<String, Preference> preferences = new ConcurrentHashMap<>();

    public String addPreference(String key, String value, Type type) {
      if (!preferences.containsKey(key)) {
        preferences.put(key, new Preference(key, value).withType(type));
        return key;
      }

      if (preferences.get(key).getValue().equals(value)) {
        return key;
      }

      // Key exists but value is different. Find next available suffix.
      int i = 1;
      while (true) {
        String candidateKey = key + "_" + i;

        // Check if this candidate key is free
        if (!preferences.containsKey(candidateKey)) {
          preferences.put(candidateKey, new Preference(candidateKey, value).withType(type));
          return candidateKey;
        }

        // Check if this candidate key already holds our value
        if (preferences.get(candidateKey).getValue().equals(value)) {
          return candidateKey;
        }

        i++;
      }
    }

    public void removePreference(String key) {
      preferences.remove(key);
    }
  }
}
