package com.travelaide.langchain.agents.activities.classification;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.travelaide.utils.jsonschema.SchemaDescription;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@SchemaDescription("Specification of activities classification")
public class ActivitiesSpecification {

  @SchemaDescription("List of attraction types that are allowed to be chosen")
  private List<AttractionAgentSpecification> agentsSpecifications;

  @Data
  @NoArgsConstructor
  @AllArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @SchemaDescription("Specification of an attraction agent")
  public static class AttractionAgentSpecification {
    @SchemaDescription("Attraction type")
    private String attractionType;
  }
}
