package com.travelaide.langchain.agents.activities;

import com.travelaide.langchain.agents.activities.classification.ActivitiesSpecification;
import com.travelaide.langchain.agents.activities.classification.ActivitiesSpecification.AttractionAgentSpecification;
import com.travelaide.langchain.agents.activities.storage.ActivityAgentStore;
import com.travelaide.langchain.agents.format.AbstractFormattedAgent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ActivityAgentFactoryTest {

  @Mock private ActivityAgentTemplate.Builder attractionAgentBuilder;

  @Mock private ActivityAgentStore activityAgentStore;

  @Mock private ActivityAgentTemplate.Builder copiedBuilder;

  @Mock private ActivityAgentTemplate mockAgent;

  private ActivityAgentFactory factory;

  @BeforeEach
  void setUp() {
    factory = new ActivityAgentFactory(attractionAgentBuilder, activityAgentStore);

    when(copiedBuilder.setChatModel(any())).thenReturn(copiedBuilder);
    when(copiedBuilder.setPersona(any())).thenReturn(copiedBuilder);
    when(copiedBuilder.setTaskInstructions(any())).thenReturn(copiedBuilder);
    when(copiedBuilder.setTools(any())).thenReturn(copiedBuilder);
    when(copiedBuilder.setKnowledgeTools(any())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAttractionType(any())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAgentName(anyString())).thenReturn(copiedBuilder);

  }

  @Test
  void createAttractionAgent_shouldCreateAndStoreNewAgent() {
    // Given
    String attractionType = "Museum";
    when(attractionAgentBuilder.copy()).thenReturn(copiedBuilder);
    when(copiedBuilder.setAttractionType(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAgentName(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.build()).thenReturn(mockAgent);

    // When
    AbstractFormattedAgent<ActivityResponse> result = factory.createAttractionAgent(attractionType);

    // Then
    assertNotNull(result);
    assertEquals(mockAgent, result);
    verify(attractionAgentBuilder).copy();
    verify(copiedBuilder).setAttractionType("museum");
    verify(copiedBuilder).setAgentName("Museum");
    verify(copiedBuilder).build();
    verify(activityAgentStore).put("museum", mockAgent);
  }

  @Test
  void createAttractionAgent_shouldConvertTypeToLowerCase() {
    // Given
    String attractionType = "RESTAURANT";
    when(attractionAgentBuilder.copy()).thenReturn(copiedBuilder);
    when(copiedBuilder.setAttractionType(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAgentName(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.build()).thenReturn(mockAgent);

    // When
    factory.createAttractionAgent(attractionType);

    // Then
    verify(copiedBuilder).setAttractionType("restaurant");
    verify(activityAgentStore).put("restaurant", mockAgent);
  }

  @Test
  void createAttractionAgentsFromSpecification_shouldReturnEmptyListWhenSpecificationIsNull() {
    // Given
    ActivitiesSpecification specification = new ActivitiesSpecification();
    specification.setAgentsSpecifications(List.of());

    // When
    List<AbstractFormattedAgent<ActivityResponse>> result =
        factory.createAttractionAgentsFromSpecification(specification);

    // Then
    assertNotNull(result);
    assertTrue(result.isEmpty());
    verifyNoInteractions(attractionAgentBuilder);
    verifyNoInteractions(activityAgentStore);
  }

  @Test
  void createAttractionAgentsFromSpecification_shouldReturnExistingAgentFromStore() {
    // Given
    String attractionType = "museum";
    AttractionAgentSpecification spec = new AttractionAgentSpecification(attractionType);
    ActivitiesSpecification specification = new ActivitiesSpecification(List.of(spec));

    when(activityAgentStore.containsKey("museum")).thenReturn(true);
    when(activityAgentStore.get("museum")).thenReturn(mockAgent);

    // When
    List<AbstractFormattedAgent<ActivityResponse>> result =
        factory.createAttractionAgentsFromSpecification(specification);

    // Then
    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals(mockAgent, result.getFirst());
    verify(activityAgentStore).containsKey("museum");
    verify(activityAgentStore).get("museum");
    verifyNoInteractions(attractionAgentBuilder);
  }

  @Test
  void createAttractionAgentsFromSpecification_shouldCreateNewAgentWhenNotInStore() {
    // Given
    String attractionType = "Park";
    AttractionAgentSpecification spec = new AttractionAgentSpecification(attractionType);
    ActivitiesSpecification specification = new ActivitiesSpecification(List.of(spec));

    when(activityAgentStore.containsKey("park")).thenReturn(false);
    when(attractionAgentBuilder.copy()).thenReturn(copiedBuilder);
    when(copiedBuilder.setAttractionType(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAgentName(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.build()).thenReturn(mockAgent);

    // When
    List<AbstractFormattedAgent<ActivityResponse>> result =
        factory.createAttractionAgentsFromSpecification(specification);

    // Then
    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals(mockAgent, result.getFirst());
    verify(activityAgentStore).containsKey("park");
    verify(attractionAgentBuilder).copy();
    verify(activityAgentStore).put("park", mockAgent);
  }

  @Test
  void createAttractionAgentsFromSpecification_shouldHandleMultipleSpecifications() {
    // Given
    AttractionAgentSpecification spec1 = new AttractionAgentSpecification("Museum");
    AttractionAgentSpecification spec2 = new AttractionAgentSpecification("Restaurant");
    ActivitiesSpecification specification = new ActivitiesSpecification(List.of(spec1, spec2));

    ActivityAgentTemplate mockAgent2 = mock(ActivityAgentTemplate.class);

    when(activityAgentStore.containsKey("museum")).thenReturn(true);
    when(activityAgentStore.get("Museum")).thenReturn(mockAgent);
    when(activityAgentStore.containsKey("restaurant")).thenReturn(false);
    when(attractionAgentBuilder.copy()).thenReturn(copiedBuilder);
    when(copiedBuilder.setAttractionType(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAgentName(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.build()).thenReturn(mockAgent2);

    // When
    List<AbstractFormattedAgent<ActivityResponse>> result =
        factory.createAttractionAgentsFromSpecification(specification);

    // Then
    assertNotNull(result);
    assertEquals(2, result.size());
    assertEquals(mockAgent, result.get(0));
    assertEquals(mockAgent2, result.get(1));
  }

  @Test
  void
      createAttractionAgentsFromSpecificationAndGetNames_shouldReturnEmptyListWhenSpecificationIsNull() {
    // Given
    ActivitiesSpecification specification = new ActivitiesSpecification();
    specification.setAgentsSpecifications(List.of());

    // When
    List<String> result = factory.createAttractionAgentsFromSpecificationAndGetNames(specification);

    // Then
    assertNotNull(result);
    assertTrue(result.isEmpty());
  }

  @Test
  void createAttractionAgentsFromSpecificationAndGetNames_shouldReturnAgentNames() {
    // Given
    AttractionAgentSpecification spec1 = new AttractionAgentSpecification("Museum");
    AttractionAgentSpecification spec2 = new AttractionAgentSpecification("Park");
    ActivitiesSpecification specification = new ActivitiesSpecification(List.of(spec1, spec2));

    when(activityAgentStore.containsKey(anyString())).thenReturn(false);
    when(attractionAgentBuilder.copy()).thenReturn(copiedBuilder);
    when(copiedBuilder.setAttractionType(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAgentName(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.build()).thenReturn(mockAgent);

    // When
    List<String> result = factory.createAttractionAgentsFromSpecificationAndGetNames(specification);

    // Then
    assertNotNull(result);
    assertEquals(2, result.size());
    assertEquals("Museum", result.get(0));
    assertEquals("Park", result.get(1));
  }

  @Test
  void
      createAttractionAgentsFromSpecificationAndGetNames_shouldReturnNamesWhenAgentsExistInStore() {
    // Given
    AttractionAgentSpecification spec = new AttractionAgentSpecification("Museum");
    ActivitiesSpecification specification = new ActivitiesSpecification(List.of(spec));

    when(activityAgentStore.containsKey("museum")).thenReturn(true);
    when(activityAgentStore.get("Museum")).thenReturn(mockAgent);

    // When
    List<String> result = factory.createAttractionAgentsFromSpecificationAndGetNames(specification);

    // Then
    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals("Museum", result.getFirst());
    verify(activityAgentStore).containsKey("museum");
    verify(activityAgentStore).get("Museum");
  }

  @Test
  void createAttractionAgentsFromSpecificationAndGetNames_shouldPreserveOriginalCaseInNames() {
    // Given
    AttractionAgentSpecification spec = new AttractionAgentSpecification("MuSeUm");
    ActivitiesSpecification specification = new ActivitiesSpecification(List.of(spec));

    when(activityAgentStore.containsKey("museum")).thenReturn(false);
    when(attractionAgentBuilder.copy()).thenReturn(copiedBuilder);
    when(copiedBuilder.setAttractionType(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.setAgentName(anyString())).thenReturn(copiedBuilder);
    when(copiedBuilder.build()).thenReturn(mockAgent);

    // When
    List<String> result = factory.createAttractionAgentsFromSpecificationAndGetNames(specification);

    // Then
    assertNotNull(result);
    assertEquals(1, result.size());
    assertEquals("MuSeUm", result.getFirst());
  }
}
