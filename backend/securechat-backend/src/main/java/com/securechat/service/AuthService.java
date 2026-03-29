package com.securechat.service;

import com.securechat.model.User;
import com.securechat.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final UserRepository userRepo;

    public AuthService(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    public User register(String username, String rawPassword) {
        String encodedPassword = passwordEncoder.encode(rawPassword);

        User user = new User();
        user.setUsername(username);
        user.setPassword(encodedPassword);
        user.setOnline(true);

        return userRepo.save(user);
    }

    public boolean login(String username, String rawPassword) {
        User user = userRepo.findByUsername(username).orElse(null);
        if (user == null) return false;
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }
}
