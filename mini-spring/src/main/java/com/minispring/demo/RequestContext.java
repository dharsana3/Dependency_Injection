package com.minispring.demo;

import com.minispring.annotations.Component;
import com.minispring.annotations.Prototype;

import java.util.UUID;

@Component
@Prototype
public class RequestContext {
    private final String requestId = UUID.randomUUID().toString();

    public RequestContext() {
        System.out.println("Creating RequestContext " + requestId);
    }

    public String requestId() {
        return requestId;
    }
}

