package com.minispring.resolver;

import com.minispring.annotations.Inject;
import com.minispring.annotations.Transactional;
import com.minispring.annotations.Value;
import com.minispring.context.BeanDefinition;
import com.minispring.context.BeanRegistry;
import com.minispring.context.PropertyResolver;
import com.minispring.exception.AmbiguousBeanException;
import com.minispring.exception.BeanCreationException;
import com.minispring.exception.CircularDependencyException;
import com.minispring.exception.MiniSpringException;
import com.minispring.exception.NoSuchBeanException;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The "engine" that creates beans and resolves dependencies using reflection.
 *
 * Responsibilities:
 * - Find which BeanDefinition matches a required type
 * - Create instances via constructor injection (required)
 * - Perform optional field injection
 * - Inject configuration values via @Value
 * - Manage singleton caching (prototype not cached)
 * - Detect circular dependencies during recursive creation
 * - Apply AOP-lite proxies for @Transactional (interface-based only)
 */
public class BeanResolver {
    private final BeanRegistry registry;
    private final PropertyResolver properties;

    // singleton cache: beanName -> instance
    private final Map<String, Object> singletonObjects = new ConcurrentHashMap<>();
    private final Map<String, Object> singletonLocks = new ConcurrentHashMap<>();

    // circular detection: class -> state (per-context)
    private final Map<Class<?>, VisitState> visitState = new ConcurrentHashMap<>();
    private final Deque<Class<?>> creationStack = new ArrayDeque<>();

    public BeanResolver(BeanRegistry registry, PropertyResolver properties) {
        this.registry = registry;
        this.properties = properties;
    }

    public void preInstantiateSingletons() {
        for (BeanDefinition def : registry.definitions()) {
            if (def.getScope() == com.minispring.annotations.ScopeType.SINGLETON && !def.isLazy()) {
                getBean(def.getBeanName());
            }
        }
    }

    public Object getBean(String name) {
        BeanDefinition def = registry.findByName(name)
                .orElseThrow(() -> new NoSuchBeanException("No bean named '" + name + "'"));

        if (def.getScope() == com.minispring.annotations.ScopeType.SINGLETON) {
            Object existing = singletonObjects.get(def.getBeanName());
            if (existing != null) return existing;

            Object lock = singletonLocks.computeIfAbsent(def.getBeanName(), k -> new Object());
            synchronized (lock) {
                existing = singletonObjects.get(def.getBeanName());
                if (existing != null) return existing;

                Object created = createBean(def);
                singletonObjects.put(def.getBeanName(), created);
                return created;
            }
        }
        return createBean(def);
    }

    public <T> T getBean(Class<T> type) {
        BeanDefinition def = resolveByType(type);
        Object bean = resolveDependency(type, def);
        return type.cast(bean);
    }

    public Map<String, Object> singletonSnapshot() {
        return Map.copyOf(singletonObjects);
    }

    private BeanDefinition resolveByType(Class<?> requiredType) {
        List<BeanDefinition> matches = new ArrayList<>();
        for (BeanDefinition def : registry.definitions()) {
            if (requiredType.isAssignableFrom(def.getBeanClass())) {
                matches.add(def);
            }
        }

        if (matches.isEmpty()) {
            throw new NoSuchBeanException("No bean found for type: " + requiredType.getName());
        }
        if (matches.size() > 1) {
            throw new AmbiguousBeanException("Multiple beans found for type: " + requiredType.getName()
                    + " -> " + matches.stream().map(BeanDefinition::getBeanName).toList());
        }
        return matches.get(0);
    }

    /**
     * Resolves a dependency instance for an injection site.
     *
     * If the dependency is a lazy singleton and the injection site type is an interface,
     * we can inject a JDK proxy that initializes the real bean on first method call.
     */
    private Object resolveDependency(Class<?> requiredType, BeanDefinition def) {
        if (def.getScope() == com.minispring.annotations.ScopeType.SINGLETON
                && def.isLazy()
                && requiredType.isInterface()
                && !singletonObjects.containsKey(def.getBeanName())
                && !def.getBeanClass().isAnnotationPresent(Transactional.class)) {
            // If @Transactional is present, we prefer transactional proxy over lazy proxy for simplicity.
            // (Spring can compose these; this mini container keeps the teaching surface smaller.)
            return createLazyProxy(requiredType, def.getBeanName());
        }
        return getBean(def.getBeanName());
    }

    private Object resolveDependency(Class<?> requiredType) {
        BeanDefinition def = resolveByType(requiredType);
        return resolveDependency(requiredType, def);
    }

    private Object createBean(BeanDefinition def) {
        Class<?> beanClass = def.getBeanClass();

        // circular dependency detection: DFS with VISITING/VISITED
        VisitState state = visitState.getOrDefault(beanClass, VisitState.NEW);
        if (state == VisitState.VISITING) {
            throw new CircularDependencyException("Circular dependency detected: " + formatCycle(beanClass));
        }
        if (state == VisitState.VISITED && def.getScope() == com.minispring.annotations.ScopeType.PROTOTYPE) {
            // prototype: VISITED doesn't matter; we'll create again
        }

        visitState.put(beanClass, VisitState.VISITING);
        creationStack.push(beanClass);
        try {
            Object instance = instantiateWithConstructorInjection(beanClass);
            performFieldInjection(instance);
            performValueInjection(instance);
            Object wrapped = maybeWrapTransactionalProxy(instance);

            visitState.put(beanClass, VisitState.VISITED);
            return wrapped;
        } catch (MiniSpringException e) {
            throw e;
        } catch (Exception e) {
            throw new BeanCreationException("Failed to create bean " + beanClass.getName(), e);
        } finally {
            creationStack.pop();
            // If creation failed, make sure we don't leave the bean stuck in VISITING.
            if (visitState.getOrDefault(beanClass, VisitState.NEW) == VisitState.VISITING) {
                visitState.put(beanClass, VisitState.NEW);
            }
        }
    }

    private String formatCycle(Class<?> reentered) {
        List<Class<?>> stack = new ArrayList<>(creationStack);
        // creationStack is LIFO (top first). We'll show chain from root -> ... -> leaf
        List<Class<?>> ordered = new ArrayList<>();
        for (int i = stack.size() - 1; i >= 0; i--) ordered.add(stack.get(i));
        ordered.add(reentered);
        return ordered.stream().map(Class::getSimpleName).toList().toString();
    }

    private Object instantiateWithConstructorInjection(Class<?> beanClass)
            throws InvocationTargetException, InstantiationException, IllegalAccessException {
        Constructor<?> ctor = selectConstructor(beanClass);

        Object[] args = new Object[ctor.getParameterCount()];
        Parameter[] params = ctor.getParameters();
        for (int i = 0; i < params.length; i++) {
            Parameter p = params[i];
            Value valueAnn = p.getAnnotation(Value.class);
            if (valueAnn != null) {
                String key = properties.parsePlaceholder(valueAnn.value());
                String raw = properties.getRequired(key);
                args[i] = properties.convert(raw, p.getType());
            } else {
                args[i] = resolveDependency(p.getType());
            }
        }

        ctor.setAccessible(true);
        return ctor.newInstance(args);
    }

    private Constructor<?> selectConstructor(Class<?> beanClass) {
        Constructor<?>[] ctors = beanClass.getDeclaredConstructors();
        List<Constructor<?>> injectCtors = new ArrayList<>();
        for (Constructor<?> c : ctors) {
            if (c.isAnnotationPresent(Inject.class)) {
                injectCtors.add(c);
            }
        }

        if (injectCtors.size() == 1) return injectCtors.get(0);
        if (injectCtors.size() > 1) {
            throw new BeanCreationException("Multiple @Inject constructors found in " + beanClass.getName());
        }

        if (ctors.length == 1) return ctors[0];

        Optional<Constructor<?>> noArgs = findNoArgs(beanClass);
        if (noArgs.isPresent()) return noArgs.get();

        throw new BeanCreationException("No suitable constructor found for " + beanClass.getName()
                + ". Add a no-args constructor or annotate one constructor with @Inject.");
    }

    private Optional<Constructor<?>> findNoArgs(Class<?> beanClass) {
        try {
            return Optional.of(beanClass.getDeclaredConstructor());
        } catch (NoSuchMethodException e) {
            return Optional.empty();
        }
    }

    private void performFieldInjection(Object instance) {
        Class<?> c = instance.getClass();
        for (Field f : c.getDeclaredFields()) {
            if (!f.isAnnotationPresent(Inject.class)) continue;
            if (f.isAnnotationPresent(Value.class)) continue;

            Object dep = resolveDependency(f.getType());
            try {
                f.setAccessible(true);
                f.set(instance, dep);
            } catch (IllegalAccessException e) {
                throw new BeanCreationException("Failed field injection: " + c.getName() + "#" + f.getName(), e);
            }
        }
    }

    private void performValueInjection(Object instance) {
        Class<?> c = instance.getClass();
        for (Field f : c.getDeclaredFields()) {
            Value v = f.getAnnotation(Value.class);
            if (v == null) continue;

            String key = properties.parsePlaceholder(v.value());
            String raw = properties.getRequired(key);
            Object converted = properties.convert(raw, f.getType());
            try {
                f.setAccessible(true);
                f.set(instance, converted);
            } catch (IllegalAccessException e) {
                throw new BeanCreationException("Failed @Value injection: " + c.getName() + "#" + f.getName(), e);
            }
        }
    }

    private Object maybeWrapTransactionalProxy(Object instance) {
        Class<?> beanClass = instance.getClass();
        boolean classTx = beanClass.isAnnotationPresent(Transactional.class);
        boolean anyMethodTx = false;
        for (Method m : beanClass.getDeclaredMethods()) {
            if (m.isAnnotationPresent(Transactional.class)) {
                anyMethodTx = true;
                break;
            }
        }
        if (!classTx && !anyMethodTx) return instance;

        Class<?>[] ifaces = beanClass.getInterfaces();
        if (ifaces.length == 0) {
            // JDK proxy needs an interface. Spring can use CGLIB for class proxies; we keep it simple.
            return instance;
        }

        InvocationHandler handler = new TransactionalInvocationHandler(instance);
        return Proxy.newProxyInstance(beanClass.getClassLoader(), ifaces, handler);
    }

    private Object createLazyProxy(Class<?> interfaceType, String beanName) {
        InvocationHandler handler = new LazyInvocationHandler(this, beanName);
        return Proxy.newProxyInstance(interfaceType.getClassLoader(), new Class<?>[]{interfaceType}, handler);
    }

    private static final class LazyInvocationHandler implements InvocationHandler {
        private final BeanResolver resolver;
        private final String beanName;
        private volatile Object target;

        private LazyInvocationHandler(BeanResolver resolver, String beanName) {
            this.resolver = resolver;
            this.beanName = beanName;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            // Handle Object methods without forcing initialization
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> "LazyProxy(" + beanName + ")";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == (args == null ? null : args[0]);
                    default -> method.invoke(this, args);
                };
            }

            Object t = target;
            if (t == null) {
                synchronized (this) {
                    if (target == null) {
                        target = resolver.getBean(beanName);
                    }
                    t = target;
                }
            }
            return method.invoke(t, args);
        }
    }

    private static final class TransactionalInvocationHandler implements InvocationHandler {
        private final Object target;

        private TransactionalInvocationHandler(Object target) {
            this.target = Objects.requireNonNull(target);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            Method impl;
            try {
                impl = target.getClass().getMethod(method.getName(), method.getParameterTypes());
            } catch (NoSuchMethodException e) {
                impl = method;
            }

            boolean tx = target.getClass().isAnnotationPresent(Transactional.class)
                    || impl.isAnnotationPresent(Transactional.class);
            if (!tx) {
                return method.invoke(target, args);
            }

            System.out.println("[TX] BEGIN " + target.getClass().getSimpleName() + "." + method.getName());
            try {
                Object result = method.invoke(target, args);
                System.out.println("[TX] COMMIT " + target.getClass().getSimpleName() + "." + method.getName());
                return result;
            } catch (InvocationTargetException ite) {
                System.out.println("[TX] ROLLBACK " + target.getClass().getSimpleName() + "." + method.getName()
                        + " cause=" + ite.getTargetException());
                throw ite.getTargetException();
            }
        }
    }

    // (No extra proxy exception type needed in this simplified container.)
}

