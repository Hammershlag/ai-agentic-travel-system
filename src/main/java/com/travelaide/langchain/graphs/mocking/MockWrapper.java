package com.travelaide.langchain.graphs.mocking;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MockWrapper {
    private final MockProperties mockProperties;
    private final GraphMockService mockService;

    /**
     * Centralized logic to determine if a Node (or SubGraph Node) should be mocked.
     */
    public <T> Optional<Map<String, Object>> getMockResponse(String nodeId, Class<T> responseClass, String stateKey) {
        return getMockResponse(nodeId, responseClass, stateKey, null);
    }

    public <T> Optional<Map<String, Object>> getMockResponse(String nodeId, Class<T> responseClass, String stateKey, Class<?> responseElementClass) {
        // Respect global mocking toggle first
        if (!mockProperties.isMockingEnabled()) {
            return Optional.empty();
        }

        if (!mockProperties.isMockEnabled(nodeId)) {
            return Optional.empty();
        }

        MockMode mode = mockProperties.getMockMode(nodeId);
        return switch (mode) {
            case SNAPSHOT -> {
                T data = (responseElementClass == null)
                        ? mockService.loadSnapshot(nodeId, responseClass)
                        : mockService.loadSnapshot(nodeId, responseClass, responseElementClass);
                // Return the data mapped to the specific state key expected by the graph
                yield (data != null) ? Optional.of(Map.of(stateKey, data)) : Optional.empty();
            }
            case SKIP -> Optional.of(Map.of());
            case FAILURE -> throw new RuntimeException("Forced mock failure for graph node: " + nodeId);
            default -> Optional.empty();
        };
    }
}
