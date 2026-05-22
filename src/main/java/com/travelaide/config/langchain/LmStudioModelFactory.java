package com.travelaide.config.langchain;

import dev.langchain4j.http.client.jdk.JdkHttpClient;
import dev.langchain4j.http.client.jdk.JdkHttpClientBuilder;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.stereotype.Component;

import java.net.http.HttpClient;

import static dev.langchain4j.model.chat.Capability.RESPONSE_FORMAT_JSON_SCHEMA;

@Component
class LmStudioModelFactory extends ChatModelFactory {

    @Override
    ModelProviderType getSupportedType() {
        return ModelProviderType.LM_STUDIO;
    }

    @Override
    ChatModel getModel(LlmModelsProperties.ProviderConfig p, LlmModelsProperties.ModelConfig m) {
        HttpClient.Builder httpClientBuilder =
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1);

        JdkHttpClientBuilder jdkHttpClientBuilder =
                JdkHttpClient.builder().httpClientBuilder(httpClientBuilder);

        return OpenAiChatModel.builder()
                .baseUrl(p.getBaseUrl())
                .modelName(m.getModelName())
                .temperature(m.getTemperature())
                .timeout(m.getTimeout())
                .apiKey("lm-studio")
                .supportedCapabilities(RESPONSE_FORMAT_JSON_SCHEMA)
                .strictJsonSchema(true)
                .httpClientBuilder(jdkHttpClientBuilder)
                .build();
    }
}
