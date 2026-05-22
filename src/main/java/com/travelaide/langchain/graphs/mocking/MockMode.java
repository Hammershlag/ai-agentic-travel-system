package com.travelaide.langchain.graphs.mocking;

public enum MockMode {
    /** Run the node normally without mocking. */
    LIVE,
    /** Load a specific response snapshot from a local file. */
    SNAPSHOT,
    /** Use a pre-defined static mock response. */
    STUB,
    /** Completely skip the node's logic and return an empty map. */
    SKIP,
    /** Force the node to fail for error-handling testing. */
    FAILURE
}
