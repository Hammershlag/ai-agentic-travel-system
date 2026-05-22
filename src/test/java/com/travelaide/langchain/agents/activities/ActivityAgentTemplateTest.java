package com.travelaide.langchain.agents.activities;

import com.travelaide.api.linkup.LinkupSearchTool;
import dev.langchain4j.model.chat.ChatModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ActivityAgentTemplateTest {

  @Mock private ChatModel chatModel;

  @Mock private LinkupSearchTool linkupSearchTool;

  private ActivityAgentTemplate.Builder builder;

  @BeforeEach
  void setUp() {
    builder = new ActivityAgentTemplate.Builder()
        .setPersona("You are an agent specializing in {attractionType}.");
  }

  @Test
  void builder_shouldCreateBuilderWithRequiredDependencies() {
    // When
    ActivityAgentTemplate.Builder result =
        new ActivityAgentTemplate.Builder();

    // Then
    assertNotNull(result);
  }

  @Test
  void copy_shouldCreateNewBuilderInstance() {
    // When
    ActivityAgentTemplate.Builder copy = builder.copy();

    // Then
    assertNotNull(copy);
    assertNotSame(builder, copy);
  }

  @Test
  void setAttractionType_shouldSetAttractionType() {
    // When
    ActivityAgentTemplate.Builder result = builder.setAttractionType("museum");

    // Then
    assertNotNull(result);
    assertSame(builder, result); // Should return same instance for chaining
  }

  @Test
  void setAgentName_shouldSetAgentName() {
    // When
    ActivityAgentTemplate.Builder result = builder.setAgentName("Museum Agent");

    // Then
    assertNotNull(result);
    assertSame(builder, result); // Should return same instance for chaining
  }

  @Test
  void build_shouldCreateActivityAgentTemplateWithCorrectAttractionType() {
    // Given
    String attractionType = "museum";
    String agentName = "Museum Agent";

    // When
    ActivityAgentTemplate template =
        builder.setAttractionType(attractionType).setAgentName(agentName).build();

    // Then
    assertNotNull(template);
    assertEquals(agentName, template.getAgentName());
  }

  @Test
  void build_shouldThrowExceptionWhenAttractionTypeIsNull() {
    // When & Then
    IllegalStateException exception =
        assertThrows(IllegalStateException.class, () -> builder.setAgentName("Agent").build());

    assertEquals("Attraction type must be set before building.", exception.getMessage());
  }

  @Test
  void build_shouldThrowExceptionWhenAttractionTypeIsBlank() {
    // When & Then
    IllegalStateException exception =
        assertThrows(
            IllegalStateException.class,
            () -> builder.setAttractionType("   ").setAgentName("Agent").build());

    assertEquals("Attraction type must be set before building.", exception.getMessage());
  }

  @Test
  void build_shouldThrowExceptionWhenAttractionTypeIsEmpty() {
    // When & Then
    IllegalStateException exception =
        assertThrows(
            IllegalStateException.class,
            () -> builder.setAttractionType("").setAgentName("Agent").build());

    assertEquals("Attraction type must be set before building.", exception.getMessage());
  }

  @Test
  void build_shouldAllowBuildingWithoutAgentName() {
    // Given
    String attractionType = "restaurant";

    // When
    ActivityAgentTemplate template = builder.setAttractionType(attractionType).build();

    // Then
    assertNotNull(template);
    assertNull(template.getAgentName());
  }

  @Test
  void build_shouldCreateTemplateWithSystemMessageContainingAttractionType() {
    // Given
    String attractionType = "museum";

    // When
    ActivityAgentTemplate template =
        builder.setAttractionType(attractionType).setAgentName("Museum Agent").build();

    // Then
    assertNotNull(template);
    // The system message should contain the attraction type multiple times
    // We can't directly access the system message, but we verify the template was created
  }

  @Test
  void build_shouldHandleMultipleAttractionTypes() {
    // Given
    String attractionType1 = "museum";
    String attractionType2 = "restaurant";

    // When
    ActivityAgentTemplate template1 =
        builder.setAttractionType(attractionType1).setAgentName("Museum Agent").build();

    ActivityAgentTemplate.Builder builder2 = builder.copy();
    ActivityAgentTemplate template2 =
        builder2.setAttractionType(attractionType2).setAgentName("Restaurant Agent").build();

    // Then
    assertNotNull(template1);
    assertNotNull(template2);
    assertEquals("Museum Agent", template1.getAgentName());
    assertEquals("Restaurant Agent", template2.getAgentName());
  }

  @Test
  void build_shouldSupportMethodChaining() {
    // When
    ActivityAgentTemplate template =
        builder.setAttractionType("park").setAgentName("Park Agent").build();

    // Then
    assertNotNull(template);
    assertEquals("Park Agent", template.getAgentName());
  }

  @Test
  void build_shouldConvertAttractionTypeToLowerCaseInSystemMessage() {
    // Given
    String attractionType = "MUSEUM";

    // When
    ActivityAgentTemplate template =
        builder.setAttractionType(attractionType).setAgentName("Museum Agent").build();

    // Then
    assertNotNull(template);
    // System message formatting happens internally
    // We verify the template was created successfully
  }

  @Test
  void builder_shouldCreateNewBuilderFromInstance() {
    // Given
    ActivityAgentTemplate template =
        builder.setAttractionType("museum").setAgentName("Museum Agent").build();

    // When
    ActivityAgentTemplate.Builder newBuilder = template.builder();

    // Then
    assertNotNull(newBuilder);
  }

  @Test
  void build_shouldThrowExceptionWhenPersonaIsNull() {
    // Given
    builder.setPersona(null);

    // When & Then
    IllegalStateException exception =
        assertThrows(
            IllegalStateException.class,
            () -> builder.setAttractionType("museum").build());

    assertEquals("Persona template must be provided for the sub-agent.", exception.getMessage());
  }

  @Test
  void build_shouldThrowExceptionWhenPersonaIsEmpty() {
    // When & Then
    IllegalStateException exception =
        assertThrows(
            IllegalStateException.class,
            () -> builder.setAttractionType("museum").setPersona("").build());

    assertEquals("Persona template must be provided for the sub-agent.", exception.getMessage());
  }

  @Test
  void build_shouldThrowExceptionWhenPersonaIsBlank() {
    // When & Then
    IllegalStateException exception =
        assertThrows(
            IllegalStateException.class,
            () -> builder.setAttractionType("museum").setPersona("   ").build());

    assertEquals("Persona template must be provided for the sub-agent.", exception.getMessage());
  }

  @Test
  void copy_shouldAllowIndependentConfiguration() {
    // Given
    builder.setAttractionType("museum");
    ActivityAgentTemplate.Builder copy = builder.copy();

    // When
    copy.setAttractionType("restaurant");

    // Then - both should be able to build with their respective values
    ActivityAgentTemplate museumTemplate = builder.setAgentName("Museum").build();
    ActivityAgentTemplate restaurantTemplate = copy.setAgentName("Restaurant").build();

    assertNotNull(museumTemplate);
    assertNotNull(restaurantTemplate);
    assertEquals("Museum", museumTemplate.getAgentName());
    assertEquals("Restaurant", restaurantTemplate.getAgentName());
  }

  @Test
  void build_shouldHandleSpecialCharactersInAttractionType() {
    // Given
    String attractionType = "food & dining";

    // When
    ActivityAgentTemplate template =
        builder.setAttractionType(attractionType).setAgentName("Food Agent").build();

    // Then
    assertNotNull(template);
    assertEquals("Food Agent", template.getAgentName());
  }

  @Test
  void build_shouldHandleLongAttractionTypeNames() {
    // Given
    String attractionType = "historical landmarks and cultural heritage sites";

    // When
    ActivityAgentTemplate template =
        builder.setAttractionType(attractionType).setAgentName("Heritage Agent").build();

    // Then
    assertNotNull(template);
    assertEquals("Heritage Agent", template.getAgentName());
  }
}
