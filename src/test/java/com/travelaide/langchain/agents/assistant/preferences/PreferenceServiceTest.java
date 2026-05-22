package com.travelaide.langchain.agents.assistant.preferences;

import com.travelaide.langchain.preferences.Importance;
import com.travelaide.langchain.preferences.Preference;
import com.travelaide.langchain.preferences.PreferenceRepository;
import com.travelaide.langchain.preferences.PreferenceService;
import com.travelaide.langchain.preferences.PreferenceType;
import com.travelaide.langchain.preferences.Preferences;
import com.travelaide.user.CurrentUserService;
import com.travelaide.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreferenceServiceTest {

  @Mock private PreferenceRepository preferenceRepository;

  @Mock private CurrentUserService currentUserService;

  @InjectMocks private PreferenceService preferenceService;

  @Captor private ArgumentCaptor<Preferences> preferencesCaptor;

  private User testUser;
  private String userId;

  @BeforeEach
  void setUp() {
    userId = "user123";
    testUser = new User();
    testUser.setId(userId);

    when(currentUserService.getId()).thenReturn(userId);
    lenient().when(currentUserService.getUser()).thenReturn(testUser);
  }

  @Test
  void shouldStoreNewPreferences() {
    // Given
    List<Preference> preferences =
            List.of(new Preference("theme", "dark", Importance.VERY_LIKED));
    Preferences savedPreferences =
        createPreferences("1", List.of(new Preference("theme", "dark").withWeightAndCount((short) 5500, 1)));

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(null);
    when(preferenceRepository.save(any(Preferences.class))).thenReturn(savedPreferences);

    // When
    List<Preference> result = preferenceService.updatePreferences(preferences);

    // Then
    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals("theme", result.getFirst().getKey());
    assertEquals("dark", result.getFirst().getValue());

    verify(preferenceRepository).save(preferencesCaptor.capture());

    Preferences captured = preferencesCaptor.getValue();
    assertEquals(testUser, captured.getUser());
    assertEquals(PreferenceType.GENERAL, captured.getType());
    assertNull(captured.getId());
  }

  @Test
  void shouldUpdateExistingPreferences() {
    // Given
    String existingId = "42";
    Preferences existingPreferences =
        createPreferences(existingId, List.of(new Preference("theme", "light").withWeightAndCount((short) 5500, 1)));

    List<Preference> preferences =
            List.of(
                new Preference("theme", "dark", Importance.VERY_LIKED),
                new Preference("language", "en", Importance.VERY_LIKED));

    Preferences savedPreferences =
        createPreferences(
            existingId,
            List.of(
                new Preference("theme", "dark").withWeightAndCount((short) 6500, 2),
                new Preference("language", "en").withWeightAndCount((short) 5500, 1)));

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(existingPreferences);
    when(preferenceRepository.save(any(Preferences.class))).thenReturn(savedPreferences);

    // When
    List<Preference> result = preferenceService.updatePreferences(preferences);

    // Then
    assertNotNull(result);
    assertEquals(2, result.size());

    verify(preferenceRepository).save(preferencesCaptor.capture());

    Preferences captured = preferencesCaptor.getValue();
    assertEquals(existingId, captured.getId());
    assertEquals(testUser, captured.getUser());
    assertEquals(PreferenceType.GENERAL, captured.getType());
  }

  @Test
  void shouldReturnNullWhenSaveFailsWithoutId() {
    // Given
    List<Preference> preferences =
            List.of(new Preference("theme", "dark", Importance.VERY_LIKED));
    Preferences savedPreferences =
        createPreferences(null, List.of(new Preference("theme", "dark").withWeightAndCount((short) 5500, 1)));

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(null);
    when(preferenceRepository.save(any(Preferences.class))).thenReturn(savedPreferences);

    // When
    List<Preference> result = preferenceService.updatePreferences(preferences);

    // Then
    assertNull(result);
  }

  @Test
  void shouldAlwaysSetTypeToGeneral() {
    // Given
    List<Preference> preferences =
            List.of(new Preference("key", "value", Importance.VERY_LIKED));
    Preferences savedPreferences =
        createPreferences("1", List.of(new Preference("key", "value").withWeightAndCount((short) 5500, 1)));

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(null);
    when(preferenceRepository.save(any(Preferences.class))).thenReturn(savedPreferences);

    // When
    preferenceService.updatePreferences(preferences);

    // Then
    verify(preferenceRepository).save(preferencesCaptor.capture());
    assertEquals(PreferenceType.GENERAL, preferencesCaptor.getValue().getType());
  }

  @Test
  void shouldAlwaysSetCurrentUser() {
    // Given
    List<Preference> preferences =
            List.of(new Preference("key", "value", Importance.VERY_LIKED));
    Preferences savedPreferences =
        createPreferences("1", List.of(new Preference("key", "value").withWeightAndCount((short) 5500, 1)));

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(null);
    when(preferenceRepository.save(any(Preferences.class))).thenReturn(savedPreferences);

    // When
    preferenceService.updatePreferences(preferences);

    // Then
    verify(preferenceRepository).save(preferencesCaptor.capture());
    assertEquals(testUser, preferencesCaptor.getValue().getUser());
  }

  @Test
  void shouldGetPreferencesForExistingUser() {
    // Given
    List<Preference> expectedPreferences =
        List.of(
            new Preference("theme", "dark").withWeightAndCount((short) 0, 0),
            new Preference("language", "en").withWeightAndCount((short) 0, 0),
            new Preference("notifications", "true").withWeightAndCount((short) 0, 0));
    Preferences storedPreferences = createPreferences("1", expectedPreferences);

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(storedPreferences);

    // When
    List<Preference> result = preferenceService.getPreferences();

    // Then
    assertNotNull(result);
    assertEquals(expectedPreferences, result);
    verify(preferenceRepository).findFirstByUserIdAndType(userId, PreferenceType.GENERAL);
  }

  @Test
  void shouldReturnNullWhenNoPreferencesExist() {
    // Given
    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(null);

    // When
    List<Preference> result = preferenceService.getPreferences();

    // Then
    assertNull(result);
    verify(preferenceRepository).findFirstByUserIdAndType(userId, PreferenceType.GENERAL);
  }

  @Test
  void shouldGetPreferencesOnlyForCurrentUser() {
    // Given
    String differentUserId = "user456";
    List<Preference> expectedPreferences = List.of(new Preference("theme", "dark").withWeightAndCount((short) 0, 0));
    Preferences storedPreferences = createPreferences("1", expectedPreferences);

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(storedPreferences);
    lenient()
        .when(
            preferenceRepository.findFirstByUserIdAndType(differentUserId, PreferenceType.GENERAL))
        .thenReturn(null);

    // When
    List<Preference> result = preferenceService.getPreferences();

    // Then
    assertNotNull(result);
    assertEquals(expectedPreferences, result);
    verify(preferenceRepository).findFirstByUserIdAndType(userId, PreferenceType.GENERAL);
    verify(preferenceRepository, never())
        .findFirstByUserIdAndType(differentUserId, PreferenceType.GENERAL);
  }

  @Test
  void shouldStoreEmptyPreferencesMap() {
    // Given
    List<Preference> emptyList = (List.of());
    Preferences savedPreferences = createPreferences("1", List.of());

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(null);
    when(preferenceRepository.save(any(Preferences.class))).thenReturn(savedPreferences);

    // When
    List<Preference> result = preferenceService.updatePreferences(emptyList);

    // Then
    assertNotNull(result);
    assertTrue(result.isEmpty());
    verify(preferenceRepository).save(any(Preferences.class));
  }

  @Test
  void shouldHandleRepositoryException() {
    // Given
    List<Preference> preferences =
            List.of(new Preference("key", "value", Importance.VERY_LIKED));

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenThrow(new RuntimeException("Database connection failed"));

    // When & Then
    assertThrows(RuntimeException.class, () -> preferenceService.updatePreferences(preferences));
  }

  @Test
  void shouldPreserveExistingIdWhenUpdating() {
    // Given
    String existingId = "99";
    Preferences existingPreferences =
        createPreferences(existingId, List.of(new Preference("old", "value").withWeightAndCount((short) 0, 0)));
    List<Preference> preferences =
            List.of(new Preference("new", "value", Importance.VERY_LIKED));
    Preferences savedPreferences =
        createPreferences(existingId, List.of(new Preference("new", "value").withWeightAndCount((short) 5500, 1)));

    when(preferenceRepository.findFirstByUserIdAndType(userId, PreferenceType.GENERAL))
        .thenReturn(existingPreferences);
    when(preferenceRepository.save(any(Preferences.class))).thenReturn(savedPreferences);

    // When
    preferenceService.updatePreferences(preferences);

    // Then
    verify(preferenceRepository).save(preferencesCaptor.capture());
    assertEquals(
        existingId,
        preferencesCaptor.getValue().getId(),
        "Should use existing ID from database, not the ID from input preferences");
  }

  private Preferences createPreferences(String id, List<Preference> preferencesList) {
    Preferences preferences = new Preferences();
    preferences.setId(id);
    preferences.setUser(testUser);
    preferences.setType(PreferenceType.GENERAL);
    preferences.setPreferences(new ArrayList<>(preferencesList));
    return preferences;
  }

}
