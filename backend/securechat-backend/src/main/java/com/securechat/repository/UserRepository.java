package com.securechat.repository;

import com.securechat.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    // ✅ Truy vấn danh sách user đang online, loại trừ 1 người (exclude)
    // ✅ Dùng COALESCE để tránh null email
    // ✅ Hoạt động tốt trên Hibernate 6 / Spring Boot 3+
    @Query("""
           SELECT u.username, COALESCE(u.email, '')
           FROM User u
           WHERE u.online = true
           AND (:exclude = '' OR LOWER(u.username) <> LOWER(:exclude))
           """)
    List<Object[]> findOnlineUserBasics(@Param("exclude") String exclude);
}
