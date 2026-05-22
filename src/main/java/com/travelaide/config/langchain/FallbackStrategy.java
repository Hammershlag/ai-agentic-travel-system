package com.travelaide.config.langchain;

enum FallbackStrategy {
    DEFAULT_MODEL, // Use the globally defined default model
    THROW_ERROR    // Stop execution and throw an exception
}
