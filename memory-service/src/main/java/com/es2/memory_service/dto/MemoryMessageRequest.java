package com.es2.memory_service.dto;

import lombok.Getter;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;

@Getter
@Setter
public class MemoryMessageRequest {

    @NotBlank private String conversationId;
    @NotBlank private String userId;
    @NotBlank private String role;
    @NotBlank private String content;
    private String timestamp;
}
