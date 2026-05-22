package com.travelaide.langchain.agents;

import com.travelaide.langchain.agents.memory.ConversationMemoryStore;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class AgentsConfig {

  private final ConversationMemoryStore conversationMemoryStore;

  @Bean
  public ChatMemoryProvider chatMemoryProvider() {
    return memoryId ->
        MessageWindowChatMemory.builder()
            .id(memoryId)
            .maxMessages(30)
            .chatMemoryStore(conversationMemoryStore)
            .build();
  }

}
