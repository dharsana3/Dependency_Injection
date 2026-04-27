package com.minispring.resolver;

/**
 * Used for circular dependency detection during DFS creation.
 */
public enum VisitState {
    NEW,
    VISITING,
    VISITED
}

