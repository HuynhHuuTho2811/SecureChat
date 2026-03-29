package com.securechat.repository;

import com.securechat.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findBySenderUsername(String username);
    List<Message> findByReceiverUsername(String receiverUsername);

    // ✅ Lấy lịch sử tin nhắn giữa 2 người
    @Query("""
        SELECT m FROM Message m
        WHERE (m.sender.username = :sender AND m.receiverUsername = :receiver)
           OR (m.sender.username = :receiver AND m.receiverUsername = :sender)
        ORDER BY m.timestamp ASC
    """)
    List<Message> findConversation(@Param("sender") String sender, @Param("receiver") String receiver);
}
