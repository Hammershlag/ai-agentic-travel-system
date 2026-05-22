package com.travelaide.langchain.graphs.mocking;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@Service
@CustomLog
@RequiredArgsConstructor
public class GraphMockService {
    private final ObjectMapper mapper;
    private final MockProperties mockProperties;

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(Paths.get(mockProperties.getStoragePath()));
    }


    public boolean shouldPersistSnapshot(String nodeId) {
        if (!mockProperties.isMockingEnabled()) {
            return false;
        }
        if (!mockProperties.isPersistSnapshots()) {
            return false;
        }
        // Only persist for nodes that are configured for SNAPSHOT mocking
        MockMode mode = mockProperties.getMockMode(nodeId);
        return mode == MockMode.SNAPSHOT && mockProperties.isMockEnabled(nodeId);
    }

    public <T> void saveSnapshot(String nodeId, T data) {
        try {
            // Serialize to bytes first so we can measure size before writing to disk
            byte[] bytes = mapper.writeValueAsBytes(data);
            long maxBytes = mockProperties.getMaxSnapshotFileSizeBytes();
            if (bytes.length > maxBytes) {
                log.warn("Snapshot for node {} is too large ({} bytes) - skipping save (max {}).", nodeId, bytes.length, maxBytes);
                return;
            }

            File file = new File(mockProperties.getStoragePath(), nodeId + "_snapshot.json");
            Files.write(file.toPath(), bytes);
            log.info("Saved local snapshot for node: {} ({} bytes)", nodeId, bytes.length);
        } catch (IOException e) {
            log.error("Failed to save snapshot for {}", nodeId, e);
        }
    }

    public <T> T loadSnapshot(String nodeId, Class<T> clazz) {
        File file = new File(mockProperties.getStoragePath(), nodeId + "_snapshot.json");
        if (!file.exists()) {
            log.warn("Mock file missing for node {}: {}", nodeId, file.getAbsolutePath());
            return null;
        }
        try {
            return mapper.readValue(file, clazz);
        } catch (IOException e) {
            log.error("Error reading snapshot for {}", nodeId, e);
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> T loadSnapshot(String nodeId, Class<T> containerClass, Class<?> elementClass) {
        File file = new File(mockProperties.getStoragePath(), nodeId + "_snapshot.json");
        if (!file.exists()) {
            log.warn("Mock file missing for node {}: {}", nodeId, file.getAbsolutePath());
            return null;
        }
        try {
            // Build a JavaType for containerClass<elementClass>
            var typeFactory = mapper.getTypeFactory();
            var javaType = typeFactory.constructCollectionType((Class) containerClass, elementClass);
            return (T) mapper.readValue(file, javaType);
        } catch (IOException e) {
            log.error("Error reading snapshot for {}", nodeId, e);
            return null;
        }
    }
}
