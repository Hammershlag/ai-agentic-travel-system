package com.travelaide.utils.jsonschema;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@SchemaDescription("Simple custom implementation of a map that can be parsed to/from JSON")
public class JsonParsableMap implements Serializable {

  @Override
  public boolean equals(Object obj) {
    return super.equals(obj);
  }

  @Override
  public int hashCode() {
    return super.hashCode();
  }

  @SchemaDescription("List of key-value pairs")
  private List<Entry> entries;

  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @SchemaDescription("Single key-value pair")
  public static class Entry implements Serializable {
    @SchemaDescription("Key")
    private String key;

    @SchemaDescription("Value")
    private String value;

    @Override
    public String toString() {
      return key + "=" + value;
    }
  }

  public String toString() {
    StringBuilder sb = new StringBuilder();
    if (entries == null || entries.isEmpty()) {
      return "{}";
    }
    sb.append("{");
    for (Entry entry : entries) {
      if (entry == null) {
        continue;
      }
      if (entry.getKey() == null || entry.getKey().isEmpty()) {
        continue;
      }
      sb.append(entry);
      sb.append(", ");
    }
    sb.delete(sb.length() - 2, sb.length());
    sb.append("}");
    return sb.toString();
  }

  public static JsonParsableMap join(JsonParsableMap first, JsonParsableMap second) {
    JsonParsableMap result = new JsonParsableMap();
    result.entries = new ArrayList<>();

    if (first != null && first.entries != null) {
      for (Entry entry : first.entries) {
        result.entries.add(new Entry(entry.key, entry.value));
      }
    }

    if (second != null && second.entries != null) {
      for (Entry entry : second.entries) {
        result.entries.add(new Entry(entry.key, entry.value));
      }
    }

    return result;
  }
}
