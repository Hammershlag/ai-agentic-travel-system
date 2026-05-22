# TravelAIde Agent and Model Management

## Creating AI Agents

To create a new agent, define a Java class that extends `Agent` or `AbstractFormattedAgent<T>` and annotate it with `@AiAgent`.

```java
@AiAgent(name = "my-special-agent")
public class MySpecialAgent extends AbstractFormattedAgent<MyResponse> {
    public MySpecialAgent() {
        // Persona, ChatModel, and Tasks are automatically injected via reflection
        super(null, null);
    }
}
```

The `AiAgentProcessor` identifies these beans and injects the `persona`, `chatModel`, and `taskInstructions` fields based on the `application.yml` configuration.

---

## Agent Architecture: Persona + Task

All agents follow a mandatory **Persona + Task** structure. This separation ensures that an agent's core identity (*who they are*) remains distinct from their operational logic (*what they are doing*).

### Core Directory Structure

Every agent is defined by a directory in `src/main/resources/agents/` following this convention:

```
agents/
└── [agent-name]/
    ├── persona.txt        # Identity & Core Character
    └── tasks/
        ├── general.txt    # MANDATORY: Default operational logic
        └── [task-name].txt  # Optional: Specialized logic (e.g., ranking)
```

---

## Persona Resolution (The "Who")

The `persona.txt` file defines the identity, tone, and character of the agent.

The system evaluates the persona source in the following order:

1. **Explicit Text** — If a `persona` string exists without a `persona-type`, it defaults to `TEXT`.
2. **Explicit File Path** — Use `persona-type: FILE` and provide a custom path.
3. **Convention (Default)** — If no config exists, it looks for `src/main/resources/agents/{agentName}/persona.txt`.

---

## Task Management (The "What")

The system uses tasks to define specific behaviors layered on top of the agent's persona.

### The Mandatory `general` Task

Every agent **MUST** have a `general` task defined. This task serves as the default operational logic used when no other task is specified. If the system cannot resolve the `general` task (via YAML or the file convention), it will throw a `RuntimeException` during startup.

#### Task File Convention

By default, the processor looks for task instructions at:

```
src/main/resources/agents/{agentName}/tasks/{taskName}.txt
```

### Dynamic Execution & Assembly

At runtime, `AbstractFormattedAgent` combines the persona and the active task into a single prompt:

1. It retrieves the base **Persona**.
2. It appends the header `### CURRENT TASK: [TASK_NAME] ###`.
3. It appends the specific **Task Instructions**.

```java
// Uses the mandatory 'general' task by default
agent.process(conversationId, input);

// Executes specialized logic from 'tasks/ranking.txt'
agent.process(conversationId, input, "ranking");
```

### Dynamic Placeholder Support

The architecture supports dynamic variable substitution (e.g., `{attractionType}`) across both personas and tasks. Placeholders are replaced at the template level (e.g., in `ActivityAgentTemplate`), ensuring that specialized sub-agents receive correctly formatted instructions for their specific domain.

### Defining Tasks in YAML

Register tasks under the agent definition. Empty objects (`{}`) trigger convention-based file lookup.

```yaml
transportation-domain:
  tasks:
    general:
      type: FILE  # Looks for agents/transportation-domain/tasks/general.txt
    ranking:
      type: FILE  # Looks for agents/transportation-domain/tasks/ranking.txt
    acceptance:
      type: FILE  # Looks for agents/transportation-domain/tasks/acceptance.txt
```

You can also override convention-based lookups with inline text:

```yaml
langchain:
  agent-settings:
    agents:
      assistant:
        tasks:
          general:
            type: TEXT
            value: "Your custom default instructions here."
          ranking: {}  # Still triggers convention lookup for tasks/ranking.txt
```

---

## Extending Models and Providers

The system supports multiple LLM backends through a factory pattern.

### Adding a New Model Definition

Update the `langchain.models.definitions` section in your YAML.

```yaml
langchain:
  models:
    definitions:
      gpt-5-turbo:
        provider: OPENAI
        model-name: gpt-5-turbo
        temperature: 0.7
```

### Adding a New Model Provider

To add a new backend (e.g., Anthropic), follow these steps:

1. **Update Enumerations** — Add the new provider type to the `ModelProviderType` enum.
2. **Create a New Factory** — You **must** create a new class extending `ChatModelFactory` to handle the specific LangChain4j implementation.
3. **Configure Provider** — Add credentials in the `langchain.models.providers` section of the YAML.