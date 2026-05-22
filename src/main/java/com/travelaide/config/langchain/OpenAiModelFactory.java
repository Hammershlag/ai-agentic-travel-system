package com.travelaide.config.langchain;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.stereotype.Component;

@Component
class OpenAiModelFactory extends ChatModelFactory {

    @Override
    ModelProviderType getSupportedType() { return ModelProviderType.OPENAI; }

    @Override
    ChatModel getModel(LlmModelsProperties.ProviderConfig p, LlmModelsProperties.ModelConfig m) {
        return OpenAiChatModel.builder()
                .apiKey(p.getApiKey())
                .baseUrl(p.getBaseUrl())
                .modelName(m.getModelName())
                .temperature(m.getTemperature())
                .timeout(m.getTimeout())
                .logRequests(m.isLogRequests())
                .logResponses(m.isLogResponses())
                .build();
    }
}
