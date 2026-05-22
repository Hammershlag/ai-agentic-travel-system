package com.travelaide.langchain.graphs.main;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelaide.langchain.agents.coordinator.CoordinatorAgent;
import com.travelaide.langchain.agents.coordinator.CoordinatorResponse;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockMode;
import com.travelaide.langchain.graphs.mocking.MockProperties;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.node.state.NodeInformationStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class CoordinatorNodeMockTest {

    private CoordinatorNode coordinatorNode;
    private CoordinatorAgent coordinatorAgent;
    private MockProperties mockProperties;
    private GraphMockService graphMockService;
    private MockWrapper mockWrapper;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        coordinatorAgent = mock(CoordinatorAgent.class);
        NodeInformationStore nodeInformationStore = mock(NodeInformationStore.class);

        mockProperties = new MockProperties();
        mockProperties.setStoragePath(tempDir.toString());
        // Enable mocking (load snapshots) but do not persist snapshots from tests
        mockProperties.setMockingEnabled(true);
        mockProperties.setPersistSnapshots(false);

        // Enable mock for coordinator node
        MockProperties.NodeMockConfig config = new MockProperties.NodeMockConfig();
        config.setEnabled(true);
        config.setMode(MockMode.SNAPSHOT);
        mockProperties.getNodes().put(CoordinatorNode.NODE_ID, config);

        graphMockService = new GraphMockService(new ObjectMapper(), mockProperties);
        graphMockService.init();

        mockWrapper = new MockWrapper(mockProperties, graphMockService);

        coordinatorNode = new CoordinatorNode(
                coordinatorAgent,
                nodeInformationStore,
                mockWrapper,
                graphMockService
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldParseCoordinatorResponseFromSnapshot() throws Exception {
        // 1. Setup: Use the content from your uploaded coordinator_snapshot.json
        String nodeId = CoordinatorNode.NODE_ID;
        Path snapshotPath = tempDir.resolve(nodeId + "_snapshot.json");

        String jsonContent = """
        [
          {
            "activitiesPreferences": {
              "entries": [{"key": "interests", "value": "Central Park; MET; Times Square"}]
            },
            "accommodationPreferences": {
              "entries": [{"key": "accommodation_type", "value": "4-star boutique hotel"}]
            },
            "transportationPreferences": {
              "entries": [{"key": "transport_mode", "value": "Flight LHR -> JFK"}]
            },
            "generalContext": {
              "entries": [{"key": "destination", "value": "New York City"}]
            }
          }
        ]
        """;
        Files.writeString(snapshotPath, jsonContent);

        // 2. Execute
        MainGraph.MainState state = new MainGraph.MainState(Map.of());
        CompletableFuture<Map<String, Object>> resultFuture = coordinatorNode.apply(state);
        Map<String, Object> result = resultFuture.get();

        // 3. Verifications
        assertNotNull(result);
        String responseKey = MainGraph.MainState.COORDINATOR_RESPONSE_KEY;
        assertTrue(result.containsKey(responseKey));

        // In MainState, the coordinator response is expected to be a List of CoordinatorResponse
        List<CoordinatorResponse> responses = (List<CoordinatorResponse>) result.get(responseKey);
        assertEquals(1, responses.size());

        CoordinatorResponse responseData = responses.get(0);
        assertNotNull(responseData.getGeneralContext(), "generalContext should be deserialized into JsonParsableMap");
        assertNotNull(responseData.getGeneralContext().getEntries(), "generalContext entries should be present");

        // Ensure real agent was not called
        verifyNoInteractions(coordinatorAgent);
    }
}