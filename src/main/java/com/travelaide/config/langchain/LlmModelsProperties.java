package com.travelaide.config.langchain;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "langchain.models")
@Data
class LlmModelsProperties {

    //to add new providers use 'providers' in config' but in code use 'allProviders' as it just maps config to the enum instead of relying on the name.
    private Map<String, ProviderConfig> providers;
    private Map<ModelProviderType, ProviderConfig> allProviders = new HashMap<>();

    private Map<String, ModelConfig> definitions;

    @PostConstruct
    void initializeTypeMapping() {
        if (providers == null) return;

        providers.forEach((name, config) -> {
            ModelProviderType type = config.getType();

            // Validation: Each type must be unique
            if (allProviders.containsKey(type)) {
                throw new IllegalStateException(
                        String.format("Duplicate provider type detected: '%s'. Both '%s' and the current block use it.",
                                type, name));
            }

            allProviders.put(type, config);
        });
    }
    @Data
    static class ProviderConfig {
        private ModelProviderType type;
        private String baseUrl;
        private String apiKey;
    }

    @Data
    static class ModelConfig {
        private ModelProviderType provider;
        private String modelName;
        private double temperature;
        private boolean logRequests;
        private boolean logResponses;
        private Duration timeout;
    }
}