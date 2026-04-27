package com.minispring.demo;

import com.minispring.context.ApplicationContext;
import com.minispring.context.MiniApplicationContext;
import com.minispring.exception.CircularDependencyException;

/**
 * Demo entry point.
 *
 * Run:
 *   mvn -q clean package
 *   java -jar target/mini-spring-1.0.0.jar
 */
public class DemoApplication {
    public static void main(String[] args) {
        System.out.println("=== Booting MiniApplicationContext ===");
        ApplicationContext ctx = new MiniApplicationContext("com.minispring.demo");

        System.out.println();
        System.out.println("=== Singleton behavior ===");
        UserService s1 = ctx.getBean(UserService.class);
        UserService s2 = ctx.getBean(UserService.class);
        System.out.println("UserService same instance? " + (s1 == s2));

        System.out.println();
        System.out.println("=== Prototype behavior ===");
        RequestContext r1 = ctx.getBean(RequestContext.class);
        RequestContext r2 = ctx.getBean(RequestContext.class);
        System.out.println("RequestContext same instance? " + (r1 == r2));
        System.out.println("RequestContext r1=" + r1.requestId());
        System.out.println("RequestContext r2=" + r2.requestId());

        System.out.println();
        System.out.println("=== @Value configuration injection ===");
        AppInfo info = ctx.getBean(AppInfo.class);
        System.out.println("AppInfo: " + info);

        System.out.println();
        System.out.println("=== @Lazy initialization (proxy for interface) ===");
        NotificationService notificationService = ctx.getBean(NotificationService.class);
        System.out.println("About to send email (this triggers lazy EmailClient init)...");
        notificationService.sendWelcomeEmail("arun@example.com");

        System.out.println();
        System.out.println("=== AOP-lite (@Transactional via JDK dynamic proxy) ===");
        s1.createUser("Arun");

        System.out.println();
        System.out.println("=== Field injection (optional) ===");
        AuditService auditService = ctx.getBean(AuditService.class);
        auditService.record("UserCreated:Arun");

        System.out.println();
        System.out.println("=== Circular dependency detection demo ===");
        try {
            ctx.getBean(CircularA.class);
        } catch (CircularDependencyException e) {
            System.out.println("Expected circular dependency error:");
            System.out.println(e.getMessage());
        }
    }
}

