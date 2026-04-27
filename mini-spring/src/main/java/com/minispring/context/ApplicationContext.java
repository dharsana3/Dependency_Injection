package com.minispring.context;

/**
 * Minimal public API, similar to Spring's ApplicationContext in spirit:
 * - retrieve beans by type or by name
 */
public interface ApplicationContext {
    <T> T getBean(Class<T> type);

    Object getBean(String name);
}

