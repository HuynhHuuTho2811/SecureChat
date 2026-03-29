package com.securechat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.securechat.model.Message;
import com.securechat.model.User;
import com.securechat.repository.MessageRepository;
import com.securechat.service.UserService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.util.*;

@Component
public class ChatHandler extends TextWebSocketHandler {

    private final ObjectMapper mapper = new ObjectMapper();
    private final MessageRepository messageRepo;
    private final UserService userService;

    private final Map<WebSocketSession, User> sessionUsers = new HashMap<>();
    private final Map<WebSocketSession, JsonNode> sessionKeys = new HashMap<>();
    private final Set<WebSocketSession> sessions = new HashSet<>();

    public ChatHandler(MessageRepository messageRepo, UserService userService) {
        this.messageRepo = messageRepo;
        this.userService = userService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
        System.out.println("✅ Client connected: " + session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        final String payload = message.getPayload();
        System.out.println("📩 Received: " + payload);

        JsonNode root = mapper.readTree(payload);
        String type = root.path("type").asText("");

        // 1️⃣ Khi client gửi "hello"
        if ("hello".equals(type)) {
            String inputName = root.path("username").asText("").trim();
            final String username = inputName.isEmpty()
                    ? "User-" + session.getId().substring(0, 5)
                    : inputName;

            User user = userService.findOrCreate(username);
            user.setOnline(true);
            sessionUsers.put(session, user);

            // ✅ Gửi xác nhận
            Map<String, Object> ack = Map.of(
                    "type", "hello-ack",
                    "username", user.getUsername()
            );
            session.sendMessage(new TextMessage(mapper.writeValueAsString(ack)));

            // ✅ Thông báo cho người khác
            broadcastExcept(session, Map.of(
                    "type", "user-online",
                    "username", user.getUsername()
            ));
            return;
        }

        // 2️⃣ Khi client gửi "pubkey"
        if ("pubkey".equals(type)) {
            User sender = sessionUsers.get(session);
            if (sender == null) return;

            String username = root.path("username").asText();
            JsonNode dataNode = root.path("data");
            sessionKeys.put(session, dataNode);

            try {
                String newPubKey = dataNode.toString();
                User user = userService.findOrCreate(username);
                String oldPubKey = user.getPublicKey();

                // ✅ Nếu public key khác thì cập nhật (dù user reload hay restore keychain)
                if (oldPubKey == null || oldPubKey.isBlank() || !oldPubKey.equals(newPubKey)) {
                    userService.setPublicKey(username, newPubKey);
                    System.out.println("🔐 Updated public key for user: " + username);
                } else {
                    System.out.println("🔁 " + username + " resent the same public key — ignored.");
                }

            } catch (Exception e) {
                System.err.println("⚠️ Không thể lưu public key cho " + username + ": " + e.getMessage());
            }

            // ✅ Phát pubkey của người này cho những client khác (chỉ broadcast 1 chiều)
            broadcastExcept(session, Map.of(
                    "type", "pubkey",
                    "username", username,
                    "data", dataNode
            ));

            // ⚙️ Gửi pubkey của các người khác cho user mới (chỉ nếu họ có key khác)
            for (Map.Entry<WebSocketSession, JsonNode> entry : sessionKeys.entrySet()) {
                WebSocketSession other = entry.getKey();
                if (!other.getId().equals(session.getId())) {
                    User otherUser = sessionUsers.get(other);
                    if (otherUser != null && other.isOpen()) {
                        // ✅ Không gửi lại pubkey trùng lặp (fix lỗi derive sai chiều)
                        if (!Objects.equals(entry.getValue().toString(), dataNode.toString())) {
                            Map<String, Object> backMsg = new LinkedHashMap<>();
                            backMsg.put("type", "pubkey");
                            backMsg.put("username", otherUser.getUsername());
                            backMsg.put("data", entry.getValue());
                            session.sendMessage(new TextMessage(mapper.writeValueAsString(backMsg)));
                        }
                    }
                }
            }
            return;
        }

        // 3️⃣ Khi nhận tin nhắn mã hóa (cipher)
        if ("cipher".equals(type)) {
            User sender = sessionUsers.get(session);
            if (sender == null) return;

            String receiver = root.path("receiver").asText("");
            String keyFp = root.path("keyFp").asText("");
            JsonNode iv = root.path("iv");
            JsonNode ciphertext = root.path("ciphertext");

            List<Integer> ivInts = new ArrayList<>();
            iv.forEach(n -> ivInts.add(n.asInt()));
            List<Integer> cipherInts = new ArrayList<>();
            ciphertext.forEach(n -> cipherInts.add(n.asInt()));

            String ivJson = mapper.writeValueAsString(ivInts);
            String cipherJson = mapper.writeValueAsString(cipherInts);

            Message newMsg = new Message();
            newMsg.setSender(sender);
            newMsg.setReceiverUsername(receiver);
            newMsg.setContent(cipherJson);
            newMsg.setIv(ivJson);
            newMsg.setKeyFp(keyFp);
            newMsg.setTimestamp(LocalDateTime.now());
            messageRepo.save(newMsg);

            // ✅ Gửi lại cho các client khác
            broadcastExcept(session, Map.of(
                    "type", "cipher",
                    "sender", sender.getUsername(),
                    "receiver", receiver,
                    "iv", ivInts,
                    "ciphertext", cipherInts,
                    "keyFp", keyFp
            ));
            return;
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
        User user = sessionUsers.remove(session);
        sessionKeys.remove(session);

        if (user != null) {
            userService.setOffline(user.getUsername());
            broadcast(Map.of(
                    "type", "user-offline",
                    "username", user.getUsername()
            ));
            System.out.println("❌ " + user.getUsername() + " disconnected");
        } else {
            System.out.println("❌ Client disconnected: " + session.getId());
        }
    }

    private void broadcast(Map<String, Object> msg) {
        try {
            String json = mapper.writeValueAsString(msg);
            for (WebSocketSession s : sessions) {
                if (s.isOpen()) s.sendMessage(new TextMessage(json));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void broadcastExcept(WebSocketSession excluded, Map<String, Object> msg) {
        try {
            String json = mapper.writeValueAsString(msg);
            for (WebSocketSession s : sessions) {
                if (s.isOpen() && !s.getId().equals(excluded.getId())) {
                    s.sendMessage(new TextMessage(json));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
