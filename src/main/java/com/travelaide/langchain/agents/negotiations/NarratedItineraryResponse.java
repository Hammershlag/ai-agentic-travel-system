package com.travelaide.langchain.agents.negotiations;

import com.travelaide.langchain.graphs.negotiations.NarratedDayItinerary;
import com.travelaide.utils.jsonschema.NullableField;
import com.travelaide.utils.jsonschema.SchemaDescription;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
public class NarratedItineraryResponse implements Serializable {
  private String tripTitle;
  private List<NarratedDayItinerary> days;

  @NullableField
  @SchemaDescription("If you fails to create the itinerary, provide reasons here")
  private String failureReason;
}
