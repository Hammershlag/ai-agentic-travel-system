    // 2. Check Dead-zone
package com.travelaide.langchain.preferences;

import com.travelaide.user.CurrentUserService;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CustomLog
@Service
@RequiredArgsConstructor
public class PreferenceService {
  private final PreferenceRepository preferenceRepository;
  private final CurrentUserService currentUserService;

  private static final int NEUTRAL = 5000;
  private static final int MIN_VAL = 0;
  private static final int MAX_VAL = 10000;
  private static final int EPSILON = 250;
  private static final int MULTIPLIER = 100;
  private static final int MAX_COUNT = 10;

  private record WeightAndCount(Short weight, Integer count) {}

  public List<Preference> updatePreferences(List<Preference> preferences) {
    Preferences finalPreferences = new Preferences();
    List<Preference> preferencesList = new ArrayList<>();

    Preferences existing =
            preferenceRepository.findFirstByUserIdAndType(
                    currentUserService.getId(), PreferenceType.GENERAL);

    if (existing != null) {
      finalPreferences.setId(existing.getId());
      finalPreferences.setUser(existing.getUser());
      finalPreferences.setType(existing.getType());
    } else {
      finalPreferences.setUser(currentUserService.getUser());
      finalPreferences.setType(PreferenceType.GENERAL);
    }

    if (preferences != null) {
      for (Preference pref : preferences) {
        WeightAndCount result;

        String safeKey = pref.getKey();
        if (pref.getKey().matches(".*_\\d+$")) {
          safeKey = pref.getKey().trim().toLowerCase().replaceAll("_\\d+$", "");
        }

        if (existing != null && existing.getPreferences() != null) {
          Preference dbPref =
                  findPreferenceByKeyAndValue(safeKey, pref.getValue(), existing.getPreferences());
          if (dbPref != null) {
            result =
                    calculateNewWeightForPreference(
                            pref.getImportance(), dbPref.getWeight(), dbPref.getCount());
          } else {
            result = calculateNewWeightForPreference(pref.getImportance(), null, null);
          }
        } else {
          result = calculateNewWeightForPreference(pref.getImportance(), null, null);
        }
        if (result.weight() == NEUTRAL && result.count() == 0) {
          continue;
        }
        preferencesList.add(
                new Preference(safeKey, pref.getValue()).withWeightAndCount(result.weight(), result.count()));
      }
    }

    if (existing != null && existing.getPreferences() != null) {
      for (Preference pref : existing.getPreferences()) {
        if (findPreferenceByKeyAndValue(pref.getKey(), pref.getValue(), preferencesList) == null) {
          WeightAndCount result = decayPreference(pref.getWeight(), pref.getCount());
          if (result.weight() == NEUTRAL || result.count() == 0) {
            continue;
          }
          preferencesList.add(
                  new Preference(pref.getKey(), pref.getValue()).withWeightAndCount(result.weight(), result.count()));
        }
      }
    }

    finalPreferences.setPreferences(preferencesList);
    Preferences saved = preferenceRepository.save(finalPreferences);
    if (saved.getId() == null) {
      log.error("Failed to update preferences for user: {}", currentUserService.getId());
      return null;
    }
    return preferencesList;
  }

  private WeightAndCount calculateNewWeightForPreference(
          Importance importance, Short oldWeight, Integer count) {

    int currentWeight = (oldWeight != null) ? oldWeight : NEUTRAL;
    int currentCount = (count != null) ? count : 0;
    int scalar = importance.getScalar();

    int currentSign = 0;
    if (currentWeight > NEUTRAL + EPSILON) {
      currentSign = 1;
    } else if (currentWeight < NEUTRAL - EPSILON) {
      currentSign = -1;
    }

    if (currentCount != 0 && (importance.equals(Importance.NEUTRAL) || currentSign == 0)) {
      currentCount = currentCount < 0 ? currentCount - 1 : currentCount + 1;
    } else if (scalar > 0) {
      currentCount++;
    } else if (scalar < 0) {
      currentCount--;
    }

    if (Math.abs(currentCount) > MAX_COUNT) {
      currentCount = currentCount < 0 ? -MAX_COUNT : MAX_COUNT;
    }

    if (currentCount == 0) {
      return new WeightAndCount((short) NEUTRAL, 0);
    }

    int delta = scalar * MULTIPLIER * currentCount;

    int newWeight = currentWeight + delta;

    if (newWeight > MAX_VAL) newWeight = MAX_VAL;
    if (newWeight < MIN_VAL) newWeight = MIN_VAL;

    if ((currentWeight > NEUTRAL && newWeight < NEUTRAL)
            || (currentWeight < NEUTRAL && newWeight > NEUTRAL)) {
      return new WeightAndCount((short) NEUTRAL, 0);
    }

    if (newWeight >= (NEUTRAL - EPSILON) && newWeight <= (NEUTRAL + EPSILON)) {
      return new WeightAndCount((short) NEUTRAL, 0);
    }

    return new WeightAndCount((short) newWeight, currentCount);
  }

  private WeightAndCount decayPreference(Short oldWeight, Integer count) {
    int currentWeight = (oldWeight != null) ? oldWeight : NEUTRAL;
    int currentCount = (count != null) ? count : 0;

    if (currentCount == 0 || currentWeight == NEUTRAL) {
      return new WeightAndCount((short) NEUTRAL, 0);
    }

    final int BASE_DECAY = 700;
    int stability = Math.max(1, Math.abs(currentCount));
    int dynamicDecay = BASE_DECAY / stability;

    if (currentWeight > NEUTRAL) {
      currentWeight -= dynamicDecay;
      currentCount--;

      if (currentCount == 0) {
        return new WeightAndCount((short) NEUTRAL, 0);
      }

      if (currentWeight < NEUTRAL) currentWeight = NEUTRAL;
    } else {
      currentWeight += dynamicDecay;
      currentCount++;

      if (currentCount == 0) {
        return new WeightAndCount((short) NEUTRAL, 0);
      }

      if (currentWeight > NEUTRAL) currentWeight = NEUTRAL;
    }

    if (currentWeight >= (NEUTRAL - EPSILON) && currentWeight <= (NEUTRAL + EPSILON)) {
      return new WeightAndCount((short) NEUTRAL, 0);
    }

    return new WeightAndCount((short) currentWeight, currentCount);
  }

  public List<Preference> getPreferences() {
    Preferences p =
            preferenceRepository.findFirstByUserIdAndType(
                    currentUserService.getId(), PreferenceType.GENERAL);
    return p != null ? p.getPreferences() : null;
  }

  public List<Preference> getPreferencesWithoutCount() {
    List<Preference> preferences = getPreferences();
    if (preferences == null) {
      return new ArrayList<>();
    }
    return preferences.stream()
            .map(pref -> new Preference(pref.getKey(), pref.getValue()).withWeightAndCount(pref.getWeight(), null))
            .toList();
  }

  public Map<String, String> getPreferenceKeysAndValues() {
    List<Preference> preferences = getPreferences();
    if (preferences == null) {
      return new HashMap<>();
    }

    Map<String, String> result = new HashMap<>();
    Map<String, Integer> keyCounters = new HashMap<>();

    for (Preference pref : preferences) {
      String baseKey = pref.getKey();
      String value = pref.getValue();

      int counter = keyCounters.getOrDefault(baseKey, 0);

      String finalKey = baseKey + "_" + counter;
      result.put(finalKey, value);
      keyCounters.put(baseKey, counter + 1);
    }

    return result;
  }

  private Preference findPreferenceByKeyAndValue(
          String key, String value, List<Preference> preferences) {
    for (Preference pref : preferences) {
      if (pref.getKey().equals(key) && pref.getValue().equals(value)) {
        return pref;
      }
    }
    return null;
  }
}
