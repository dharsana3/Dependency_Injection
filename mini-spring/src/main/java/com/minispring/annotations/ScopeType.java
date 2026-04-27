package com.minispring.annotations;

/**
 * Bean scope supported by this mini container.
 *
 * - SINGLETON: one instance per ApplicationContext
 * - PROTOTYPE: new instance on every getBean request
 */
public enum ScopeType {
    SINGLETON,
    PROTOTYPE
}

