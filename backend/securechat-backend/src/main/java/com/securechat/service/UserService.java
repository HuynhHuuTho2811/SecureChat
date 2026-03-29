package com.securechat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securechat.dto.UserOnlineDTO;
import com.securechat.model.User;
import com.securechat.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    private final ObjectMapper mapper = new ObjectMapper();

    // ==========================
    // 🔐 Mật khẩu
    // ==========================
    @Transactional
    public void updatePassword(Long id, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setPassword(newPassword);
        userRepository.save(user);
    }

    // ==========================
    // 🌐 Online / Offline
    // ==========================
    @Transactional
    public void updateOnlineStatus(String username, boolean online) {
        userRepository.findByUsername(username).ifPresent(u -> {
            u.setOnline(online);
            userRepository.save(u);
        });
    }

    @Transactional
    public User findOrCreate(String username) {
        return userRepository.findByUsername(username)
                .map(u -> {
                    u.setOnline(true);
                    userRepository.save(u);
                    return u;
                })
                .orElseGet(() -> {
                    User nu = new User();
                    nu.setUsername(username);
                    nu.setPassword("");
                    nu.setEmail(username + "@temp.local");
                    nu.setOnline(true);
                    // ✅ Avatar mặc định
                    nu.setAvatarUrl("https://api.dicebear.com/8.x/avataaars/svg?seed=" + username);
                    return userRepository.save(nu);
                });
    }

    @Transactional
    public void setOffline(String username) {
        userRepository.findByUsername(username).ifPresent(u -> {
            u.setOnline(false);
            userRepository.save(u);
        });
    }

    // ==========================
    // 🔑 Public Key
    // ==========================
    @Transactional
    public void setPublicKey(String username, String publicKeyJson) {
        String keyToSave = publicKeyJson;

        try {
            if (keyToSave != null && keyToSave.contains("_children")) {
                JsonNode node = mapper.readTree(keyToSave);
                keyToSave = mapper.writeValueAsString(node);
            }

            final String finalKey = keyToSave;
            userRepository.findByUsername(username).ifPresent(u -> {
                u.setPublicKey(finalKey);
                userRepository.save(u);
                System.out.println("✅ Saved public key for user: " + username);
            });
        } catch (Exception e) {
            System.err.println("❌ Error saving public key for user " + username);
            e.printStackTrace();
        }
    }

    public String getPublicKey(String username) {
        return userRepository.findByUsername(username)
                .map(u -> {
                    String key = u.getPublicKey();
                    if (key == null || key.isEmpty()) return "{}";
                    try {
                        mapper.readTree(key);
                        return key;
                    } catch (Exception e) {
                        System.err.println("⚠️ Public key parse error for user " + username);
                        return "{}";
                    }
                })
                .orElse("{}");
    }

    // ==========================
    // 👥 Danh sách online
    // ==========================
  // ✅ Lấy danh sách online (có avatar, bio, phone)
public List<UserOnlineDTO> getOnlineUsersExcluding(String exclude) {
    return userRepository.findAll().stream()
            .filter(u -> u.isOnline() && !u.getUsername().equalsIgnoreCase(exclude))
            .map(u -> new UserOnlineDTO(
                    u.getUsername(),
                    u.getEmail(),
                    u.getAvatarUrl(),
                    u.getBio(),
                    u.getPhone()
            ))
            .toList();
}


    // ==========================
    // 🧩 Phục vụ cho API hồ sơ
    // ==========================
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public void save(User user) {
        userRepository.save(user);
    }
}
