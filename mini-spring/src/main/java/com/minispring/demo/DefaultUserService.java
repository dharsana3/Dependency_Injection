package com.minispring.demo;

import com.minispring.annotations.Component;
import com.minispring.annotations.Inject;
import com.minispring.annotations.Transactional;

@Component
@Transactional
public class DefaultUserService implements UserService {
    private final UserRepository userRepository;

    /**
     * Constructor injection (mandatory in this container).
     */
    @Inject
    public DefaultUserService(UserRepository userRepository) {
        System.out.println("Creating DefaultUserService");
        this.userRepository = userRepository;
    }

    @Override
    public void createUser(String name) {
        userRepository.save(name);
    }
}

