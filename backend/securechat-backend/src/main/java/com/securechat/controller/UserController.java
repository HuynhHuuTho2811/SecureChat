package com.securechat.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.securechat.dto.UserOnlineDTO;
import com.securechat.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    @Autowired
    private UserService userService;

    // ✅ Đổi mật khẩu người dùng
    @PutMapping("/{id}/password")
    public ResponseEntity<String> updatePassword(
            @PathVariable("id") Long id,
            @RequestBody Map<String, String> body
    ) {
        userService.updatePassword(id, body.get("password"));
        return ResponseEntity.ok("Password updated successfully!");
    }

    // ✅ Cập nhật trạng thái online/offline
    @PutMapping("/{username}/online")
    public ResponseEntity<String> updateOnline(
            @PathVariable("username") String username,
            @RequestBody Map<String, Boolean> body
    ) {
        userService.updateOnlineStatus(username, body.get("online"));
        return ResponseEntity.ok("Online status updated successfully!");
    }

    // ✅ Lưu public key (ECDH key JWK JSON)
    @PutMapping("/{username}/public-key")
    public ResponseEntity<String> setPublicKey(
            @PathVariable("username") String username,
            @RequestBody Map<String, String> body
    ) {
        userService.setPublicKey(username, body.get("publicKey"));
        return ResponseEntity.ok("Public key updated!");
    }

    // ✅ Lấy public key của user (fix JSON bị escape)
    @GetMapping("/{username}/public-key")
    public ResponseEntity<Map<String, Object>> getPublicKey(
            @PathVariable("username") String username
    ) {
        try {
            String key = userService.getPublicKey(username);

            if (key == null || key.isEmpty()) {
                return ResponseEntity.ok(Map.of("username", username, "publicKey", null));
            }

            // ✅ Parse chuỗi JSON thành Object để trả ra đúng định dạng
            ObjectMapper mapper = new ObjectMapper();
            Object jsonKey = mapper.readValue(key, Object.class);

            return ResponseEntity.ok(Map.of("username", username, "publicKey", jsonKey));

        } catch (Exception e) {
            System.err.println("⚠️ Error parsing public key for " + username + ": " + e.getMessage());
            return ResponseEntity.ok(Map.of("username", username, "publicKey", null));
        }
    }

    // ✅ Lấy danh sách người dùng online
    @GetMapping("/online")
    public ResponseEntity<List<UserOnlineDTO>> getOnlineUsers(
            @RequestParam(name = "exclude", required = false, defaultValue = "") String exclude
    ) {
        List<UserOnlineDTO> list = userService.getOnlineUsersExcluding(exclude);
        return ResponseEntity.ok(list);
    }
}
