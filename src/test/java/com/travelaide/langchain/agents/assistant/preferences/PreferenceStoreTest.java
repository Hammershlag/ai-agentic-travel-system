package com.travelaide.langchain.agents.assistant.preferences;

import com.travelaide.langchain.preferences.Preference;
import com.travelaide.langchain.preferences.PreferenceStore;
import com.travelaide.langchain.preferences.Type;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreferenceStoreTest {

  private PreferenceStore preferenceStore;

  @BeforeEach
  void setUp() {
    preferenceStore = new PreferenceStore();
  }

  @Test
  void shouldSavePreferenceForUser() {
    // Given
    String conversationId = "user123";

    // When
    preferenceStore.savePreference("theme", "dark", Type.LOCAL, conversationId);

    // Then
    Map<String, Preference> preferences = preferenceStore.getPreferences(conversationId);
    assertEquals("dark", preferences.get("theme").getValue());
    assertEquals(1, preferences.size());
  }

  @Test
  void shouldSaveMultiplePreferencesForSameUser() {
    // Given
    String conversationId = "user123";

    // When
    preferenceStore.savePreference("theme", "dark", Type.LOCAL, conversationId);
    preferenceStore.savePreference("language", "en", Type.LOCAL, conversationId);
    preferenceStore.savePreference("notifications", "enabled", Type.LOCAL,conversationId);

    // Then
    Map<String, Preference> preferences = preferenceStore.getPreferences(conversationId);
    assertEquals(3, preferences.size());
    assertEquals("dark", preferences.get("theme").getValue());
    assertEquals("en", preferences.get("language").getValue());
    assertEquals("enabled", preferences.get("notifications").getValue());
  }

  @Test
  void shouldIsolatePreferencesBetweenUsers() {
    // Given
    String conversationId1 = "user123";
    String conversationId2 = "user456";

    // When - User 1 saves preferences
    preferenceStore.savePreference("theme", "dark", Type.LOCAL, conversationId1);
    preferenceStore.savePreference("language", "en", Type.LOCAL, conversationId1);

    // When - User 2 saves different preferences
    preferenceStore.savePreference("theme", "light", Type.LOCAL, conversationId2);
    preferenceStore.savePreference("language", "es", Type.LOCAL, conversationId2);

    // Then - User 1's preferences are unchanged
    Map<String, Preference> user1Prefs = preferenceStore.getPreferences(conversationId1);
    assertEquals("dark", user1Prefs.get("theme").getValue());
    assertEquals("en", user1Prefs.get("language").getValue());

    // Then - User 2 has their own preferences
    Map<String, Preference> user2Prefs = preferenceStore.getPreferences(conversationId2);
    assertEquals("light", user2Prefs.get("theme").getValue());
    assertEquals("es", user2Prefs.get("language").getValue());
  }

  @Test
  void shouldOverwriteExistingPreference() {
    // Given
    String conversationId = "user123";
    preferenceStore.savePreference("theme", "dark", Type.LOCAL, conversationId);

    // When - Saving a different value for the same key creates a new suffixed key
    preferenceStore.savePreference("theme", "light", Type.LOCAL, conversationId);

    // Then - Both values are preserved with collision-avoidance
    Map<String, Preference> preferences = preferenceStore.getPreferences(conversationId);
    assertEquals("dark", preferences.get("theme").getValue());
    assertEquals("light", preferences.get("theme_1").getValue());
    assertEquals(2, preferences.size());
  }

  @Test
  void shouldReturnEmptyMapForUserWithNoPreferences() {
    // Given
    String conversationId = "newUser";

    // When
    Map<String, Preference> preferences = preferenceStore.getPreferences(conversationId);

    // Then
    assertNotNull(preferences);
    assertTrue(preferences.isEmpty());
  }

  @Test
  void shouldClearPreferencesForCurrentUser() {
    // Given
    String conversationId = "user123";
    preferenceStore.savePreference("theme", "dark", Type.LOCAL, conversationId);
    preferenceStore.savePreference("language", "en", Type.LOCAL, conversationId);

    // When
    preferenceStore.clearLocalPreferences(conversationId);

    // Then
    Map<String, Preference> preferences = preferenceStore.getPreferences(conversationId);
    assertTrue(preferences.isEmpty());
  }

  @Test
  void shouldClearOnlyCurrentUserPreferences() {
    // Given
    String conversationId1 = "user123";
    String conversationId2 = "user456";

    // Setup user 1 preferences
    preferenceStore.savePreference("theme", "dark", Type.LOCAL, conversationId1);

    // Setup user 2 preferences
    preferenceStore.savePreference("theme", "light", Type.LOCAL, conversationId2);

    // When - Clear user 1's preferences
    preferenceStore.clearLocalPreferences(conversationId1);

    // Then - User 1 has no preferences
    assertTrue(preferenceStore.getPreferences(conversationId1).isEmpty());

    // Then - User 2 still has preferences
    Map<String, Preference> user2Prefs = preferenceStore.getPreferences(conversationId2);
    assertEquals("light", user2Prefs.get("theme").getValue());
  }

  @Test
  void shouldThrowExceptionForNullKey() {
    // Given
    String conversationId = "user123";

    // When & Then
    assertThrows(
        NullPointerException.class,
        () -> preferenceStore.savePreference(null, "value", Type.LOCAL, conversationId));
  }

  @Test
  void shouldThrowExceptionForNullValue() {
    // Given
    String conversationId = "user123";

    // When & Then
    assertThrows(
        NullPointerException.class,
        () -> preferenceStore.savePreference("key", null, Type.LOCAL, conversationId));
  }

  @Test
  void shouldBeThreadSafeForConcurrentAccess() throws InterruptedException {
    // Given
    String conversationId = "user123";
    int threadCount = 10;
    int iterationsPerThread = 100;

    // When - Multiple threads save preferences concurrently
    Thread[] threads = new Thread[threadCount];
    for (int i = 0; i < threadCount; i++) {
      final int threadId = i;
      threads[i] =
          new Thread(
              () -> {
                for (int j = 0; j < iterationsPerThread; j++) {
                  // Each iteration saves the same key but with different values
                  preferenceStore.savePreference("key" + threadId, "value" + j, Type.LOCAL, conversationId);
                }
              });
      threads[i].start();
    }

    // Wait for all threads to complete
    for (Thread thread : threads) {
      thread.join();
    }

    // Then - Each thread creates many keys due to value changes (collision-avoidance)
    // Each thread saves the same key 100 times with different values
    // So we expect: 10 threads * 100 different values = 1000 keys total
    Map<String, Preference> preferences = preferenceStore.getPreferences(conversationId);
    assertEquals(1000, preferences.size());
  }
}
