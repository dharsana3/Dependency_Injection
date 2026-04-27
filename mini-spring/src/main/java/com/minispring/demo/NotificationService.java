package com.minispring.demo;

import com.minispring.annotations.Component;
import com.minispring.annotations.Inject;

@Component
public class NotificationService {
    private final EmailClient emailClient;

    @Inject
    public NotificationService(EmailClient emailClient) {
        System.out.println("Creating NotificationService");
        this.emailClient = emailClient;
    }

    public void sendWelcomeEmail(String to) {
        emailClient.send(to, "Welcome", "Thanks for joining!");
    }
}

