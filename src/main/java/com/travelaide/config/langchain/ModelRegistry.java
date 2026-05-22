package com.travelaide.config.langchain;

import dev.langchain4j.model.chat.ChatModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
class ModelRegistry {
    private final LlmModelsProperties properties;
    private final List<ChatModelFactory> factories;
    private final Map<String, ChatModel> modelCache = new ConcurrentHashMap<>();

    ChatModel getModel(String modelKey) {
        return modelCache.computeIfAbsent(modelKey, key -> {
            var mConfig = properties.getDefinitions().get(key);
            if (mConfig == null) throw new IllegalArgumentException("No model definition for: " + key);

            var pConfig = properties.getAllProviders().get(mConfig.getProvider());
            if (pConfig == null) throw new IllegalArgumentException("No provider config for: " + mConfig.getProvider());

            return factories.stream()
                    .filter(f -> f.getSupportedType() == pConfig.getType())
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("No factory found for type: " + pConfig.getType()))
                    .getModel(pConfig, mConfig);
        });
    }
}
