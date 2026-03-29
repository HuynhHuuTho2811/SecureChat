// ✅ UserOnlineDTO.java
package com.securechat.dto;

public class UserOnlineDTO {
    private String username;
    private String email;
    private String avatarUrl;
    private String bio;
    private String phone;

    public UserOnlineDTO(String username, String email, String avatarUrl, String bio, String phone) {
        this.username = username;
        this.email = email;
        this.avatarUrl = avatarUrl;
        this.bio = bio;
        this.phone = phone;
    }

    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getAvatarUrl() { return avatarUrl; }
    public String getBio() { return bio; }
    public String getPhone() { return phone; }
}
