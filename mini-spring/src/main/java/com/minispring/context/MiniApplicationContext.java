package com.minispring.context;

import com.minispring.annotations.Component;
import com.minispring.annotations.Lazy;
import com.minispring.annotations.Prototype;
import com.minispring.annotations.Scope;
import com.minispring.annotations.ScopeType;
import com.minispring.annotations.Singleton;
import com.minispring.exception.MiniSpringException;
import com.minispring.resolver.BeanResolver;
import com.minispring.scanner.ClassPathScanner;

import java.util.Set;

/**
 * The main container entry point.
 *
 * Purpose:
 * - Bootstraps the container using a base package (like Spring's component scan)
 * - Builds a registry of BeanDefinitions
 * - Creates a BeanResolver that can instantiate and wire beans on demand
 *
 * Key idea:
 * - The ApplicationContext is the "composition root" and delegates:
 *   - discovery to scanner
 *   - metadata storage to registry
 *   - creation/wiring to resolver
 */
public class MiniApplicationContext implements ApplicationContext {
    private final BeanRegistry registry = new BeanRegistry();
    private final PropertyResolver properties = new PropertyResolver();
    private final BeanResolver resolver;

    public MiniApplicationContext(String basePackage) {
        ClassPathScanner scanner = new ClassPathScanner();
        Set<Class<?>> discovered = scanner.scan(basePackage);

        for (Class<?> c : discovered) {
            if (!c.isAnnotationPresent(Component.class)) continue;
            BeanDefinition def = buildDefinition(c);
            registry.register(def);
        }

        this.resolver = new BeanResolver(registry, properties);
        this.resolver.preInstantiateSingletons();
    }

    @Override
    public <T> T getBean(Class<T> type) {
        return resolver.getBean(type);
    }

    @Override
    public Object getBean(String name) {
        return resolver.getBean(name);
    }

    private BeanDefinition buildDefinition(Class<?> beanClass) {
        Component comp = beanClass.getAnnotation(Component.class);
        String name = (comp.value() == null || comp.value().isBlank())
                ? defaultBeanName(beanClass)
                : comp.value().trim();

        ScopeType scope = resolveScope(beanClass);
        boolean lazy = beanClass.isAnnotationPresent(Lazy.class);

        if (scope == ScopeType.PROTOTYPE && lazy) {
            // Lazy doesn't make much sense for prototypes (they are already "on demand").
            // We'll simply ignore lazy for prototype.
            lazy = false;
        }

        return new BeanDefinition(name, beanClass, scope, lazy);
    }

    private ScopeType resolveScope(Class<?> beanClass) {
        boolean singleton = beanClass.isAnnotationPresent(Singleton.class);
        boolean prototype = beanClass.isAnnotationPresent(Prototype.class);
        Scope scope = beanClass.getAnnotation(Scope.class);

        int declared = (singleton ? 1 : 0) + (prototype ? 1 : 0) + (scope != null ? 1 : 0);
        if (declared > 1) {
            throw new MiniSpringException("Multiple scope annotations present on " + beanClass.getName()
                    + ". Use only one of @Singleton, @Prototype, @Scope.");
        }

        if (singleton) return ScopeType.SINGLETON;
        if (prototype) return ScopeType.PROTOTYPE;
        if (scope != null) return scope.value();
        return ScopeType.SINGLETON;
    }

    private String defaultBeanName(Class<?> beanClass) {
        String simple = beanClass.getSimpleName();
        if (simple.isEmpty()) return simple;
        return Character.toLowerCase(simple.charAt(0)) + simple.substring(1);
    }
}

