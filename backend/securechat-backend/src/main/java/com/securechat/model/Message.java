package com.securechat.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "messages")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ✅ Người gửi
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    // ✅ Người nhận (chỉ lưu username để đơn giản hóa)
    @Column(name = "receiver_username", nullable = false)
    private String receiverUsername;

    // ✅ Nội dung tin nhắn mã hóa (ciphertext, dạng JSON chuỗi số)
    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    // ✅ Vector khởi tạo AES (IV)
    @Column(columnDefinition = "TEXT", nullable = false)
    private String iv;

    // ✅ Thời điểm gửi tin nhắn
    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "key_fp", length = 64)
    private String keyFp;

    public Message() {}

    public Message(User sender, String receiverUsername, String content, LocalDateTime timestamp) {
        this.sender = sender;
        this.receiverUsername = receiverUsername;
        this.content = content;
        this.timestamp = timestamp;
    }

    // 🔹 Getters / Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getSender() { return sender; }
    public void setSender(User sender) { this.sender = sender; }

    public String getReceiverUsername() { return receiverUsername; }
    public void setReceiverUsername(String receiverUsername) { this.receiverUsername = receiverUsername; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getIv() { return iv; }
    public void setIv(String iv) { this.iv = iv; }

    public String getKeyFp() { return keyFp; }
    public void setKeyFp(String keyFp) { this.keyFp = keyFp; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
