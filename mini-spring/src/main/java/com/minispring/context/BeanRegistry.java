package com.minispring.context;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Stores BeanDefinitions by name.
 *
 * Responsibility:
 * - "What beans exist?" (metadata), not "create them".
 */
public class BeanRegistry {
    private final Map<String, BeanDefinition> byName = new LinkedHashMap<>();

    public void register(BeanDefinition def) {
        byName.put(def.getBeanName(), def);
    }

    public Optional<BeanDefinition> findByName(String name) {
        return Optional.ofNullable(byName.get(name));
    }

    public Collection<BeanDefinition> definitions() {
        return byName.values();
    }

    public Map<String, BeanDefinition> asMap() {
        return Map.copyOf(byName);
    }
}

