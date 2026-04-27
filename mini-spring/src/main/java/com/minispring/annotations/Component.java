package com.minispring.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as a managed bean (component) so the container can detect it
 * during classpath scanning and register a BeanDefinition for it.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Component {
    /**
     * Optional explicit bean name. If empty, the container derives a name from
     * the class simple name (lowerCamelCase).
     */
    String value() default "";
}

