package com.securechat.controller;

import com.securechat.model.User;
import com.securechat.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserProfileController {

    private final UserService userService;

    public UserProfileController(UserService userService) {
        this.userService = userService;
    }

    // ✅ Lấy thông tin cá nhân (GET)
    @GetMapping("/{username}/profile")
    public ResponseEntity<?> getProfile(@PathVariable("username") String username) {
        Optional<User> userOpt = userService.findByUsername(username);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        User u = userOpt.get();
        return ResponseEntity.ok(new ProfileDTO(u));
    }

    // ✅ Cập nhật thông tin cá nhân (PUT)
    @PutMapping("/{username}/profile")
    public ResponseEntity<?> updateProfile(
            @PathVariable("username") String username,
            @RequestBody ProfileDTO profile
    ) {
        Optional<User> userOpt = userService.findByUsername(username);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        User user = userOpt.get();
        if (profile.getAvatarUrl() != null) user.setAvatarUrl(profile.getAvatarUrl());
        if (profile.getPhone() != null) user.setPhone(profile.getPhone());
        if (profile.getBio() != null) user.setBio(profile.getBio());
        userService.save(user);

        return ResponseEntity.ok(new ProfileDTO(user));
    }

    // ✅ DTO phụ trợ (ẩn mật khẩu và khóa công khai)
    static class ProfileDTO {
        private String username;
        private String email;
        private String avatarUrl;
        private String phone;
        private String bio;
        private boolean online;

        public ProfileDTO() {}

        public ProfileDTO(User u) {
            this.username = u.getUsername();
            this.email = u.getEmail();
            this.avatarUrl = u.getAvatarUrl();
            this.phone = u.getPhone();
            this.bio = u.getBio();
            this.online = u.isOnline();
        }

        // Getters & Setters
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getAvatarUrl() { return avatarUrl; }
        public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }

        public String getBio() { return bio; }
        public void setBio(String bio) { this.bio = bio; }

        public boolean isOnline() { return online; }
        public void setOnline(boolean online) { this.online = online; }
    }
}
