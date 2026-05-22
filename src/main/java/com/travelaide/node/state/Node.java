package com.travelaide.node.state;

import com.travelaide.langchain.graphs.mocking.GraphMockService;
import com.travelaide.langchain.graphs.mocking.MockWrapper;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.state.AgentState;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public abstract class Node<S extends AgentState, R> implements AsyncNodeAction<S> {
    private final Class<R> responseClass;

    @SuppressWarnings("unchecked")
    protected Node() {
        // This magic line looks at the 'R' in 'extends Node<S, R>'
        Type superclass = getClass().getGenericSuperclass();
        Type type = ((ParameterizedType) superclass).getActualTypeArguments()[1];
        this.responseClass = (Class<R>) type;
    }

  public abstract String getNodeId();
    protected abstract MockWrapper getMockWrapper();
    protected abstract GraphMockService getMockService();
    protected abstract String getResponseKey();
    protected Class<R> getResponseClass() {
        return responseClass;
    }

    /**
     * If the response is a parameterized container (e.g., List<CoordinatorResponse>),
     * override this to return the element class so the mocking layer can deserialize correctly.
     */
    protected Class<?> getResponseElementClass() { return null; }

    protected abstract CompletableFuture<Map<String, Object>> execute(S state);

    @Override
    public CompletableFuture<Map<String, Object>> apply(S state) {
        MockWrapper mockWrapper = getMockWrapper();
        GraphMockService mockService = getMockService();

        Optional<Map<String, Object>> mockResponse = mockWrapper.getMockResponse(
                getNodeId(),
                getResponseClass(),
                getResponseKey(),
                getResponseElementClass()
        );

        return mockResponse.map(CompletableFuture::completedFuture).orElseGet(() -> execute(state).thenApply(result -> {
            if (result.containsKey(getResponseKey())) {
                if (mockService.shouldPersistSnapshot(getNodeId())) {
                    mockService.saveSnapshot(getNodeId(), result.get(getResponseKey()));
                }
            }
            return result;
        }));
    }
}
