package com.minispring.demo;

public interface EmailClient {
    void send(String to, String subject, String body);
}

