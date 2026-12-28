package com.es2.memory_service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.es2.memory_service.model.Message;

class ConversationMessageDTOTest {

    @Test
    void shouldExposeTimestampAsUtcInstant() {
        Message message = Message.builder()
                .role("USER")
                .content("Teste")
                .timestamp(LocalDateTime.of(2026, 7, 6, 0, 18, 39, 22_662_000))
                .build();

        ConversationMessageDTO result = ConversationMessageDTO.from(message);

        assertThat(result.getTimestamp()).isEqualTo("2026-07-06T00:18:39.022662Z");
    }
}
