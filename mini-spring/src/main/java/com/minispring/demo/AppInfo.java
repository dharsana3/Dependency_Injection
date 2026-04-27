package com.minispring.demo;

import com.minispring.annotations.Component;
import com.minispring.annotations.Value;

@Component
public class AppInfo {
    @Value("${app.name}")
    private String name;

    @Value("${app.maxUsers}")
    private int maxUsers;

    @Value("${feature.email.enabled}")
    private boolean emailEnabled;

    @Override
    public String toString() {
        return "AppInfo{name='" + name + "', maxUsers=" + maxUsers + ", emailEnabled=" + emailEnabled + "}";
    }
}

