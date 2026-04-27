package com.minispring.demo;

import com.minispring.annotations.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class InMemoryUserRepository implements UserRepository {
    private final List<String> users = new ArrayList<>();

    public InMemoryUserRepository() {
        System.out.println("Creating InMemoryUserRepository");
    }

    @Override
    public void save(String name) {
        users.add(name);
        System.out.println("Saved user: " + name + " (count=" + users.size() + ")");
    }
}

