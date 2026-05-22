package com.travelaide.langchain.graphs.mocking;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "mock")
@Data
public class MockProperties {

    private boolean mockingEnabled = false;

    private boolean persistSnapshots = false;

    private long maxSnapshotFileSizeBytes = 10 * 1024 * 1024;

    private String storagePath = "local-snapshots";
    private Map<String, NodeMockConfig> nodes = new HashMap<>();

    @Data
    public static class NodeMockConfig {
        private boolean enabled = false;
        private MockMode mode = MockMode.SNAPSHOT;
    }

    public boolean isMockEnabled(String nodeId) {
        return nodes.containsKey(nodeId) && nodes.get(nodeId).isEnabled();
    }

    public MockMode getMockMode(String nodeId) {
        return nodes.getOrDefault(nodeId, new NodeMockConfig()).getMode();
    }
}
