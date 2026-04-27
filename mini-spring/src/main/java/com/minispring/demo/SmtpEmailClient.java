package com.minispring.demo;

import com.minispring.annotations.Component;
import com.minispring.annotations.Lazy;

@Component
@Lazy
public class SmtpEmailClient implements EmailClient {
    public SmtpEmailClient() {
        // For demo: show that this bean is not created at startup.
        System.out.println("Creating SmtpEmailClient (LAZY)");
    }

    @Override
    public void send(String to, String subject, String body) {
        System.out.println("Sending email to=" + to + " subject=" + subject + " body=" + body);
    }
}

