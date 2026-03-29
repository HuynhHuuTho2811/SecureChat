package com.securechat.controller;

import com.securechat.model.User;
import com.securechat.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserRepository userRepo;

    public AuthController(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    // ✅ Đăng ký người dùng mới (FULL LOGIC)
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");
        String email = request.get("email");

        if (username == null || password == null || email == null ||
            username.isBlank() || password.isBlank() || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Thiếu thông tin đăng ký"));
        }

        // Kiểm tra trùng username hoặc email
        if (userRepo.findByUsername(username).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Tên người dùng đã tồn tại"));
        }
        if (userRepo.findByEmail(email).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email đã được sử dụng"));
        }

        // Lưu user mới
        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(email);
        user.setOnline(false);
        userRepo.save(user);

        return ResponseEntity.ok(Map.of(
                "message", "Đăng ký thành công",
                "username", user.getUsername(),
                "email", user.getEmail()
        ));
    }

    // ✅ Đăng nhập người dùng (FULL LOGIC)
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");

        if (username == null || password == null ||
            username.isBlank() || password.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Thiếu thông tin đăng nhập"));
        }

        Optional<User> userOpt = userRepo.findByUsername(username);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Sai tên người dùng hoặc mật khẩu"));
        }

        User user = userOpt.get();
        if (!user.getPassword().equals(password)) {
            return ResponseEntity.status(401).body(Map.of("error", "Sai tên người dùng hoặc mật khẩu"));
        }

        // ✅ Đánh dấu online
        user.setOnline(true);
        userRepo.save(user);

        return ResponseEntity.ok(Map.of(
                "message", "Đăng nhập thành công",
                "username", user.getUsername(),
                "email", user.getEmail()
        ));
    }

    // ✅ Đăng xuất
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        if (username == null || username.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Thiếu tên người dùng"));
        }

        Optional<User> userOpt = userRepo.findByUsername(username);
        if (userOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Không tìm thấy người dùng"));
        }

        User user = userOpt.get();
        user.setOnline(false);
        userRepo.save(user);

        return ResponseEntity.ok(Map.of("message", "Đăng xuất thành công"));
    }
}
