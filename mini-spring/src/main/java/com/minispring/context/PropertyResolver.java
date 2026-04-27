package com.minispring.context;

import com.minispring.exception.MiniSpringException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads configuration from classpath resource `application.properties` and provides:
 * - property lookup
 * - simple type conversion
 * - placeholder parsing for "${key}"
 */
public class PropertyResolver {
    private final Properties properties = new Properties();

    public PropertyResolver() {
        try (InputStream in = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            throw new MiniSpringException("Failed to load application.properties", e);
        }
    }

    public String getRequired(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new MiniSpringException("Missing required property: " + key);
        }
        return value;
    }

    public Object convert(String raw, Class<?> targetType) {
        if (targetType == String.class) return raw;
        if (targetType == int.class || targetType == Integer.class) return Integer.parseInt(raw);
        if (targetType == long.class || targetType == Long.class) return Long.parseLong(raw);
        if (targetType == boolean.class || targetType == Boolean.class) return Boolean.parseBoolean(raw);
        if (targetType == double.class || targetType == Double.class) return Double.parseDouble(raw);

        throw new MiniSpringException("Unsupported @Value target type: " + targetType.getName());
    }

    public String parsePlaceholder(String expr) {
        // supports only ${key}
        String trimmed = expr.trim();
        if (!trimmed.startsWith("${") || !trimmed.endsWith("}")) {
            throw new MiniSpringException("@Value must be in form ${key}, but got: " + expr);
        }
        return trimmed.substring(2, trimmed.length() - 1).trim();
    }
}

