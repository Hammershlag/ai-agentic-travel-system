package com.travelaide.langchain.agents.transportation.subagents;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.travelaide.api.googleDirections.GoogleDirectionsResponse;
import com.travelaide.utils.jsonschema.NullableField;
import com.travelaide.utils.jsonschema.SchemaDescription;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DirectionsAgentResponse implements Serializable {
  @NullableField
  @SchemaDescription(
      "If no directions of any travel mode are provided, provide explanation in this field")
  public String message;

  @SchemaDescription("Complete answer with all necessary details for travel")
  GoogleDirectionsResponse directions;
}
