package com.minispring.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marker for AOP-lite demo. If a bean is transactional and implements at least
 * one interface, the container will wrap it in a JDK dynamic proxy that logs
 * begin/commit/rollback around method calls.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Transactional {
}

