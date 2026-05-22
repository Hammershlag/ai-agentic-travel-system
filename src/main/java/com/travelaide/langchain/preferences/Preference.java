package com.travelaide.langchain.preferences;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.io.Serializable;

@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Preference implements Serializable {
  // --- Core Identity Fields (Common to all) ---
  private String key;
  private String value;

  // Other
  private Short weight;
  private Integer count;
  private Type type;
  private Importance importance;

  public Preference(String key, String value) {
    this.key = key;
    this.value = value;
  }

  public Preference(String key, String value, Importance importance) { // constructor for PreferenceAgent
    this.key = key;
    this.value = value;
    this.importance = importance;
  }

  public Preference withWeightAndCount(Short weight, Integer count) {
    return this.toBuilder()
            .weight(weight)
            .count(count)
            .build();
  }

  public Preference withType(Type type) {
    return this.toBuilder()
            .type(type)
            .build();
  }
}
