package com.travelaide.config.langchain;

import com.travelaide.langchain.AgentTool;
import dev.langchain4j.model.chat.ChatModel;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

@Component
@RequiredArgsConstructor
@CustomLog
class AiAgentProcessor implements BeanPostProcessor {

    private final ModelRegistry modelRegistry;
    private final AgentSettingsProperties settings;
    private final ResourceLoader resourceLoader;
    private final ApplicationContext applicationContext;

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        Class<?> beanClass = bean.getClass();

        if (beanClass.isAnnotationPresent(AiAgent.class)) {
            String agentName = beanClass.getAnnotation(AiAgent.class).name();
            String modelKey = resolveModelKey(agentName);
            FallbackStrategy strategy = resolveStrategy(agentName);

            try {
                ChatModel model = modelRegistry.getModel(modelKey);
                injectChatModel(bean, model, agentName);
                log.info("Using {} model for {}", modelKey, agentName);
            } catch (Exception e) {
                if (strategy == FallbackStrategy.THROW_ERROR) {
                    log.error("Failed to inject model for agent '{}' and strategy is THROW_ERROR", agentName);
                    throw new RuntimeException("Model injection failed for agent: " + agentName, e);
                }

                log.warn("Model '{}' failed for agent '{}'. Falling back to default model: {}",
                        modelKey, agentName, settings.getDefaultModel());

                ChatModel defaultModel = modelRegistry.getModel(settings.getDefaultModel());
                injectChatModel(bean, defaultModel, agentName);
            }

            String resolvedPersona = resolvePersona(agentName);
            injectPersona(bean, resolvedPersona, agentName);

            var resolvedTasks = resolveTasks(agentName);
            injectTasks(bean, resolvedTasks, agentName);

            var resolvedTools = resolveTools(agentName, false);
            injectTools(bean, resolvedTools, agentName, "tools");

            var resolvedKnowledgeTools = resolveTools(agentName, true);
            injectTools(bean, resolvedKnowledgeTools, agentName, "knowledgeTools");
        }
        return bean;
    }

    private List<AgentTool<?, ?>> resolveTools(String agentName, boolean isKnowledge) {
        var agentConfig = settings.getAgents() != null ? settings.getAgents().get(agentName) : null;
        if (agentConfig == null) return new ArrayList<>();

        List<String> requestedToolNames = isKnowledge
                ? agentConfig.getKnowledgeTools()
                : agentConfig.getTools();

        if (requestedToolNames == null || requestedToolNames.isEmpty()) {
            return new ArrayList<>();
        }

        // Get all AgentTool beans from context
        Map<String, AgentTool> allAvailableTools = applicationContext.getBeansOfType(AgentTool.class);
        List<AgentTool<?, ?>> resolved = new ArrayList<>();

        for (String name : requestedToolNames) {
            AgentTool<?, ?> tool = allAvailableTools.values().stream()
                    .filter(t -> t.toSpecification().name().equals(name))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Tool '" + name + "' not found for agent: " + agentName));
            resolved.add(tool);
        }

        log.info("[ToolResolver] Resolved {} {} for agent '{}'",
                resolved.size(), isKnowledge ? "knowledge tools" : "tools", agentName);
        return resolved;
    }

    private void injectTools(Object bean, List<AgentTool<?, ?>> tools, String agentName, String fieldName) {
        try {
            Field field = findField(bean.getClass(), fieldName);
            field.setAccessible(true);
            field.set(bean, tools);
            log.info("[AiAgentProcessor] Injected {} tools into agent '{}' field '{}'",
                    tools.size(), agentName, fieldName);
        } catch (Exception e) {
            log.error("[AiAgentProcessor] Failed to inject tools for agent '{}'", agentName, e);
        }
    }

    private Map<String, String> resolveTasks(String agentName) {
        var agentConfig = settings.getAgents() != null ? settings.getAgents().get(agentName) : null;
        Map<String, String> resolvedTasks = new HashMap<>();
// 1. Resolve 'general' task using standard single-task logic
        AgentSettingsProperties.TaskConfig generalConfig = (agentConfig != null && agentConfig.getTasks() != null)
                ? agentConfig.getTasks().get("general")
                : null;

        // Use resolveSingleTask (handles both YAML config and convention-based FILE lookup)
        String generalContent = resolveSingleTask(agentName, "general",
                generalConfig != null ? generalConfig : new AgentSettingsProperties.TaskConfig());

        // 2. Validate existence: Mandatory 'general' task
        if (generalContent == null || generalContent.isBlank()) {
            log.error("[TaskResolver] MANDATORY 'general' task is missing for agent '{}'. " +
                    "Ensure agents/{}/tasks/general.txt exists or is defined in YAML.", agentName, agentName);
            throw new RuntimeException("Mandatory 'general' task missing for agent: " + agentName);
        }
        resolvedTasks.put("general", generalContent);

        // 3. Load all other tasks defined in YAML
        if (agentConfig != null && agentConfig.getTasks() != null) {
            agentConfig.getTasks().forEach((taskName, config) -> {
                if (!taskName.equals("general")) {
                    resolvedTasks.put(taskName, resolveSingleTask(agentName, taskName, config));
                }
            });
        }
        return resolvedTasks;
    }

    private String resolveSingleTask(String agentName, String taskName, AgentSettingsProperties.TaskConfig config) {
        SourceType type;
        if (config.getType() != null) {
            type = config.getType();
        } else if (config.getValue() != null && !config.getValue().isBlank()) {
            type = SourceType.TEXT;
        } else {
            type = SourceType.FILE;
        }

        if (type == SourceType.TEXT) {
            return config.getValue() != null ? config.getValue() : "";
        }

        // Convention lookup: agents/{agentName}/tasks/{taskName}.txt
        String path = (config.getValue() != null && !config.getValue().isBlank())
                ? config.getValue()
                : "classpath:agents/" + agentName + "/tasks/" + taskName + ".txt";

        return loadFileContent(path, agentName + ":" + taskName);
    }

    private void injectTasks(Object bean, Map<String, String> tasks, String agentName) {
        try {
            Field field = findField(bean.getClass(), "taskInstructions");
            field.setAccessible(true);
            field.set(bean, tasks);
            log.info("[AiAgentProcessor] Successfully injected tasks into agent instance: '{}'", agentName);
        } catch (Exception e) {
            log.error("[AiAgentProcessor] Failed to inject tasks for agent '{}'", agentName);
        }
    }

    private String resolvePersona(String agentName) {
        var agentConfig = settings.getAgents() != null ? settings.getAgents().get(agentName) : null;

        // Determine the source type based on your logic:
        // 1. Explicit type check
        // 2. Value presence check (default to TEXT if value exists but type is null)
        // 3. Fallback to FILE (convention lookup)
        SourceType type;
        if (agentConfig != null && agentConfig.getPersonaType() != null) {
            type = agentConfig.getPersonaType();
            log.info("[PersonaResolver] Agent '{}' has explicit type: {}", agentName, type);
        } else if (agentConfig != null && agentConfig.getPersona() != null && !agentConfig.getPersona().isBlank()) {
            type = SourceType.TEXT;
            log.info("[PersonaResolver] Agent '{}' has persona text defined without type. Defaulting to TEXT.", agentName);
        } else {
            type = SourceType.FILE;
            log.info("[PersonaResolver] No persona configuration for agent '{}'. Defaulting to convention-based FILE lookup.", agentName);
        }

        // Resolve TEXT
        if (type == SourceType.TEXT) {
            String personaValue = agentConfig.getPersona() != null ? agentConfig.getPersona() : "";
            log.debug("[PersonaResolver] Resolved TEXT persona for '{}': {}...", agentName,
                    personaValue.substring(0, Math.min(personaValue.length(), 20)));
            return personaValue;
        }

        // Resolve FILE (Default or Explicit path)
        String path = (agentConfig != null && agentConfig.getPersona() != null)
                ? agentConfig.getPersona()
                : "classpath:agents/" + agentName + "/persona.txt";

        log.info("[PersonaResolver] Attempting to load persona file for '{}' from path: {}", agentName, path);
        return loadFileContent(path, agentName);
    }

    private String loadFileContent(String path, String agentName) {
        try {
            Resource resource = resourceLoader.getResource(path);
            if (!resource.exists()) {
                log.warn("[PersonaResolver] Persona file NOT FOUND at '{}' for agent '{}'. Check resources folder.", path, agentName);
                return "";
            }

            try (Scanner scanner = new Scanner(resource.getInputStream(), StandardCharsets.UTF_8)) {
                String content = scanner.useDelimiter("\\A").hasNext() ? scanner.next() : "";
                log.info("[PersonaResolver] Successfully loaded persona file ({} chars) for agent '{}'", content.length(), agentName);
                return content;
            }
        } catch (Exception e) {
            log.error("[PersonaResolver] Critical error reading persona file for agent '{}' at path '{}'", agentName, path, e);
            return "";
        }
    }

    private void injectPersona(Object bean, String personaValue, String agentName) {
        try {
            // Targets the renamed field in Agent.java
            Field field = findField(bean.getClass(), "persona");
            field.setAccessible(true);
            field.set(bean, personaValue);
            log.info("[AiAgentProcessor] Successfully injected persona into agent instance: '{}'", agentName);
        } catch (Exception e) {
            log.error("[AiAgentProcessor] Failed to inject persona for agent '{}'. Ensure the field 'persona' exists in the class hierarchy.", agentName);
        }
    }

    private FallbackStrategy resolveStrategy(String agentName) {
        if (settings.getAgents() != null && settings.getAgents().containsKey(agentName)) {
            FallbackStrategy agentStrategy = settings.getAgents().get(agentName).getModelFallbackStrategy();
            if (agentStrategy != null) {
                return agentStrategy;
            }
        }
        return settings.getDefaultModelFallbackStrategy();
    }

    private String resolveModelKey(String agentName) {
        if (settings.getAgents() == null || !settings.getAgents().containsKey(agentName)) {
            log.warn("No specific configuration found for agent '{}'. Using default model key: {}",
                    agentName, settings.getDefaultModel());
            return settings.getDefaultModel();
        }

        String modelKey = settings.getAgents().get(agentName).getModel();
        if (modelKey == null || modelKey.isBlank()) {
            log.warn("Model key is blank for agent '{}'. Falling back to default.", agentName);
            return settings.getDefaultModel();
        }
        return modelKey;
    }

    private void injectChatModel(Object bean, ChatModel model, String agentName) {
        try {
            Field field = findField(bean.getClass(), "chatModel");
            field.setAccessible(true);
            field.set(bean, model);
            log.info("Successfully injected model into agent '{}'", agentName);
        } catch (Exception e) {
            throw new RuntimeException("Failed to find or set 'chatModel' field in Agent class", e);
        }
    }

    private Field findField(Class<?> clazz, String name) throws NoSuchFieldException {
        Class<?> current = clazz;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
