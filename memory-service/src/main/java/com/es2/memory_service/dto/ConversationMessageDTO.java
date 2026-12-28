package com.es2.memory_service.dto;

import java.time.ZoneOffset;

import com.es2.memory_service.model.Message;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ConversationMessageDTO {

    private String role;
    private String content;
    private String timestamp;

    public static ConversationMessageDTO from(Message message) {
        return new ConversationMessageDTO(
                message.getRole(),
                message.getContent(),
                message.getTimestamp().toInstant(ZoneOffset.UTC).toString());
    }
}
