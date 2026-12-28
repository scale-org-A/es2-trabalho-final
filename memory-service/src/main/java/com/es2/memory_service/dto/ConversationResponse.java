package com.es2.memory_service.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ConversationResponse {

    private String conversationId;
    private List<ConversationMessageDTO> messages;
}