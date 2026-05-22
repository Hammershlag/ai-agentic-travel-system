package com.travelaide.config.langchain;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "langchain.agent-settings")
@Data
class AgentSettingsProperties {
    private String defaultModel;
    private FallbackStrategy defaultModelFallbackStrategy;
    private Map<String, AgentConfig> agents;

    @Data
    public static class AgentConfig {
        private String model;
        private FallbackStrategy modelFallbackStrategy;

        private SourceType personaType; // Default to FILE
        private String persona; // Can be raw text or a file path

        // Support for multiple tasks per agent
        private Map<String, TaskConfig> tasks = new HashMap<>();

        // Support for tool selection per agent
        private List<String> tools = new ArrayList<>();
        private List<String> knowledgeTools = new ArrayList<>();
    }

    @Data
    public static class TaskConfig {
        private SourceType type; // Defaults to FILE if null
        private String value;    // Literal text or file path
    }
}
