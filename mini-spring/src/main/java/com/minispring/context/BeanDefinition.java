package com.minispring.context;

import com.minispring.annotations.ScopeType;

/**
 * Metadata about a bean (component) registered in the container.
 *
 * This plays the role of Spring's BeanDefinition (simplified):
 * - beanName: the registry key
 * - beanClass: the implementation class to instantiate
 * - scope: singleton or prototype
 * - lazy: whether singleton is eagerly created at startup
 */
public final class BeanDefinition {
    private final String beanName;
    private final Class<?> beanClass;
    private final ScopeType scope;
    private final boolean lazy;

    public BeanDefinition(String beanName, Class<?> beanClass, ScopeType scope, boolean lazy) {
        this.beanName = beanName;
        this.beanClass = beanClass;
        this.scope = scope;
        this.lazy = lazy;
    }

    public String getBeanName() {
        return beanName;
    }

    public Class<?> getBeanClass() {
        return beanClass;
    }

    public ScopeType getScope() {
        return scope;
    }

    public boolean isLazy() {
        return lazy;
    }
}

