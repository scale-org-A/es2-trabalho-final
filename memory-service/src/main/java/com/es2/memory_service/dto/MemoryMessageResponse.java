package com.es2.memory_service.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class MemoryMessageResponse {

    private String messageId;
    private String status;
}