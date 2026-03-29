package com.securechat.service;

import com.securechat.model.Message;
import com.securechat.repository.MessageRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messageRepository;

    public MessageService(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    public List<Message> getConversation(String sender, String receiver) {
        return messageRepository.findConversation(sender, receiver);
    }

    public List<Message> getAll() {
        return messageRepository.findAll();
    }
}
