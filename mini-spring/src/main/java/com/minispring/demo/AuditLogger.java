package com.minispring.demo;

import com.minispring.annotations.Component;

@Component
public class AuditLogger {
    public AuditLogger() {
        System.out.println("Creating AuditLogger");
    }

    public void log(String msg) {
        System.out.println("[AUDIT] " + msg);
    }
}

