package com.travelaide.config.langchain;

import dev.langchain4j.model.chat.ChatModel;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
abstract class ChatModelFactory {

    // Each implementation will return what type it handles (e.g., "OPENAI")
    abstract ModelProviderType getSupportedType();

    abstract ChatModel getModel(
            LlmModelsProperties.ProviderConfig provider,
            LlmModelsProperties.ModelConfig model
    );
}
