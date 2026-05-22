package com.travelaide.langchain.graphs.main;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travelaide.langchain.agents.assistant.AssistantService;
import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockMode;
import com.travelaide.langchain.graphs.mocking.MockProperties;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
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

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AssistantNodeMockTest {

    private AssistantNode assistantNode;
    private AssistantService assistantService;
    private MockProperties mockProperties;
    private GraphMockService graphMockService;
    private MockWrapper mockWrapper;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        assistantService = mock(AssistantService.class);
        NodeInformationStore nodeInformationStore = mock(NodeInformationStore.class);

        mockProperties = new MockProperties();
        mockProperties.setStoragePath(tempDir.toString());
        mockProperties.setMockingEnabled(true);
        mockProperties.setPersistSnapshots(false);

        // Enable mock for assistant node
        MockProperties.NodeMockConfig config = new MockProperties.NodeMockConfig();
        config.setEnabled(true);
        config.setMode(MockMode.SNAPSHOT);
        mockProperties.getNodes().put(AssistantNode.NODE_ID, config);

        graphMockService = new GraphMockService(new ObjectMapper(), mockProperties);
        graphMockService.init();

        mockWrapper = new MockWrapper(mockProperties, graphMockService);

        assistantNode = new AssistantNode(
                assistantService,
                executorService,
                nodeInformationStore,
                mockWrapper,
                graphMockService
        );
    }

    @AfterEach
    void tearDown() {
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
    void testAssistantNodeParsingFromDirectory() throws Exception {
        // 1. Create the snapshot file in the directory
        String nodeId = AssistantNode.NODE_ID;
        Path snapshotPath = tempDir.resolve(nodeId + "_snapshot.json");

        // The AssistantNode expects a Map because getResponseClass() returns Map.class
        // The getResponseKey() is "assistant_responses_bundle"
        String jsonContent = """
        {
            "assistant_done": [true],
            "assistant_response": [{
                "done": true,
                "message": "Mocked message from file"
            }]
        }
        """;
        Files.writeString(snapshotPath, jsonContent);

        // 2. Execute
        MainGraph.MainState state = new MainGraph.MainState(Map.of());
        CompletableFuture<Map<String, Object>> resultFuture = assistantNode.apply(state);
        Map<String, Object> result = resultFuture.get();

        // 3. Verify
        assertNotNull(result, "Result should not be null");
        assertTrue(result.containsKey("assistant_responses_bundle"), "Should contain the mock key defined in AssistantNode");

        Map<String, Object> bundle = (Map<String, Object>) result.get("assistant_responses_bundle");
        assertNotNull(bundle.get("assistant_response"), "Should contain assistant_response inside the bundle");

        // Ensure real service was NOT called
        verifyNoInteractions(assistantService);
    }
}