package com.securechat.view;

import java.time.LocalDateTime;

public record MessageView(
        String sender,
        String receiver,
        String content,
        String iv,
        LocalDateTime timestamp
) {}
