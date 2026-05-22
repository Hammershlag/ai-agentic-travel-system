package com.travelaide.langchain.graphs.main;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelaide.langchain.agents.preference.PreferenceAgentService;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockMode;
import com.travelaide.langchain.graphs.mocking.MockProperties;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import com.travelaide.langchain.preferences.PreferenceService;
import com.travelaide.langchain.preferences.PreferenceStore;
import com.travelaide.node.state.NodeInformationStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class PreferenceNodeMockTest {

    private PreferenceNode preferenceNode;
    private PreferenceAgentService preferenceAgentService;
    private MockProperties mockProperties;
    private GraphMockService graphMockService;
    private MockWrapper mockWrapper;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        // Mock all required dependencies for the constructor
        preferenceAgentService = mock(PreferenceAgentService.class);
        PreferenceService preferenceService = mock(PreferenceService.class);
        PreferenceStore preferenceStore = mock(PreferenceStore.class);
        NodeInformationStore nodeInformationStore = mock(NodeInformationStore.class);

        // Configure Mocking Properties
        mockProperties = new MockProperties();
        mockProperties.setStoragePath(tempDir.toString());
        // Enable mocking (load snapshots) but do not persist snapshots from tests
        mockProperties.setMockingEnabled(true);
        mockProperties.setPersistSnapshots(false);

        // Enable mock specifically for the preference node
        MockProperties.NodeMockConfig config = new MockProperties.NodeMockConfig();
        config.setEnabled(true);
        config.setMode(MockMode.SNAPSHOT);
        mockProperties.getNodes().put(PreferenceNode.NODE_ID, config);

        graphMockService = new GraphMockService(new ObjectMapper(), mockProperties);
        graphMockService.init();

        mockWrapper = new MockWrapper(mockProperties, graphMockService);

        // Initialize node with your provided constructor
        preferenceNode = new PreferenceNode(
                preferenceAgentService,
                executorService,
                preferenceService,
                preferenceStore,
                nodeInformationStore,
                mockWrapper,
                graphMockService
        );
    }

    @AfterEach
    void tearDown() {
        // Ensure the executor doesn't keep the JVM alive after tests
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
                executorService.awaitTermination(5, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldParsePreferencesFromFileCorrectly() throws Exception {
        // 1. Setup the mock file in the temporary directory
        String nodeId = PreferenceNode.NODE_ID;
        Path snapshotPath = tempDir.resolve(nodeId + "_snapshot.json");

        // The JSON should represent the data associated with getResponseKey()
        // PreferenceNode usually returns a List<Preference>
        String jsonContent = """
        [
          [
            {
              "type": "TRANSPORTATION",
              "value": "I prefer trains over flights",
              "importance": "HIGH"
            },
            {
              "type": "ACCOMMODATION",
              "value": "Only 5-star hotels",
              "importance": "MANDATORY"
            }
          ]
        ]
        """;
        Files.writeString(snapshotPath, jsonContent);

        // 2. Prepare the state and execute
        MainGraph.MainState state = new MainGraph.MainState(Map.of());
        CompletableFuture<Map<String, Object>> resultFuture = preferenceNode.apply(state);
        Map<String, Object> result = resultFuture.get();

        // 3. Verifications
        assertNotNull(result, "The result from apply should not be null");

        String responseKey = preferenceNode.getResponseKey(); // Typically PREFERENCE_RESPONSE_KEY
        assertTrue(result.containsKey(responseKey), "Result should contain the key: " + responseKey);

        // The node's response is a List whose first element is the actual list of preferences
        Object raw = result.get(responseKey);
        assertTrue(raw instanceof java.util.List, "Expected outer list for response");
        java.util.List<?> outer = (java.util.List<?>) raw;
        assertFalse(outer.isEmpty(), "Outer response list should not be empty");

        Object inner = outer.get(0);
        assertTrue(inner instanceof java.util.List, "Expected inner list of preferences");
        java.util.List<Map<String, Object>> preferences = (java.util.List<Map<String, Object>>) inner;
        assertEquals(2, preferences.size(), "There should be two preferences in the inner list");
        assertEquals("TRANSPORTATION", preferences.get(0).get("type"));
        assertEquals("I prefer trains over flights", preferences.get(0).get("value"));

        // Ensure the real agent service was never called
        verifyNoInteractions(preferenceAgentService);
    }
}