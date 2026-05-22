package com.travelaide.langchain.agents.negotiations;

import com.travelaide.langchain.graphs.negotiations.DayItinerary;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.io.Serializable;
import java.util.List;

@Data
@SuperBuilder
@NoArgsConstructor
public class MediatorResponse implements Serializable {
  private String tripTitle;
  private List<DayItinerary> days;
}
