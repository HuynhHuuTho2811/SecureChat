package com.securechat.model;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    private boolean online;

    @Column(columnDefinition = "TEXT")
    private String publicKey;

    // 🖼️ Thông tin cá nhân mở rộng
    private String avatarUrl; // đường dẫn ảnh đại diện
    private String phone;     // số điện thoại
    @Column(length = 500)
    private String bio;       // mô tả ngắn (tiểu sử)

    public User() {}

    // ✅ Constructor đầy đủ
    public User(Long id, String username, String email, String password, boolean online, String publicKey,
                String avatarUrl, String phone, String bio) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.online = online;
        this.publicKey = publicKey;
        this.avatarUrl = avatarUrl;
        this.phone = phone;
        this.bio = bio;
    }

    // ✅ Constructor phục vụ cho query cũ (không thay đổi API cũ)
    public User(Long id, String username, String email, String password, boolean online, String publicKey) {
        this(id, username, email, password, online, publicKey, null, null, null);
    }

    // === Getters & Setters ===
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }

    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
}
