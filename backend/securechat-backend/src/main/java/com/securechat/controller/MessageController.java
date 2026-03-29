package com.securechat.controller;

import com.securechat.model.Message;
import com.securechat.repository.MessageRepository;
import com.securechat.view.MessageView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageRepository messageRepository;

    public MessageController(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    // ✅ API: Lấy lịch sử chat giữa 2 người (hai chiều)
    @GetMapping
    public ResponseEntity<List<MessageView>> getMessages(
            @RequestParam("sender") String sender,
            @RequestParam("receiver") String receiver
    ) {
        List<Message> messages = messageRepository.findConversation(sender, receiver);

        List<MessageView> result = messages.stream()
                .map(m -> new MessageView(
                        m.getSender() != null ? m.getSender().getUsername() : "unknown",
                        m.getReceiverUsername(),
                        m.getContent(),
                        m.getIv(),
                        m.getTimestamp()
                ))
                .collect(Collectors.toList());

        // ✅ Trả thẳng list JSON (không bị “bọc chuỗi”)
        return ResponseEntity.ok(result);
    }

    // ✅ API: Lấy toàn bộ tin nhắn
    @GetMapping("/all")
    public ResponseEntity<List<MessageView>> getAllMessages() {
        List<MessageView> all = messageRepository.findAll().stream()
                .map(m -> new MessageView(
                        m.getSender() != null ? m.getSender().getUsername() : "unknown",
                        m.getReceiverUsername(),
                        m.getContent(),
                        m.getIv(),
                        m.getTimestamp()
                ))
                .collect(Collectors.toList());

        return ResponseEntity.ok(all);
    }
}
