package com.udemyprac.authservice.service;


import com.udemyprac.authservice.model.Role;
import com.udemyprac.authservice.model.User;
import com.udemyprac.authservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public Boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    public User createUser(String email, String encodedPassword, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setPassword(encodedPassword);
        user.setRole(role);
        return userRepository.save(user);
    }
}
