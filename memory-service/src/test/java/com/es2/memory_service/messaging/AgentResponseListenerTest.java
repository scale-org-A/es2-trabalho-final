package com.es2.memory_service.messaging;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;

import com.es2.memory_service.service.AgentContextService;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class AgentResponseListenerTest {
    @Mock
    private AgentContextService agentContextService;
    private ObjectMapper objectMapper;
    private AgentResponseListener listener;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().findAndRegisterModules();
        listener = new AgentResponseListener(objectMapper, agentContextService);
    }

    @Test
    void shouldConsumeResponseAndSaveContext() throws Exception {
        AgentResponseEvent event = event(true);
        listener.consume(new Message(objectMapper.writeValueAsBytes(event)));
        verify(agentContextService).save(event);
    }

    @Test
    void shouldIgnoreResponseWhenMemoryIsDisabled() throws Exception {
        AgentResponseEvent event = event(false);
        listener.consume(new Message(objectMapper.writeValueAsBytes(event)));
        verify(agentContextService, never()).save(event);
    }

    private AgentResponseEvent event(boolean useMemory) {
        return new AgentResponseEvent(
                UUID.randomUUID(), UUID.randomUUID().toString(), UUID.randomUUID(), UUID.randomUUID(),
                "agent-service", "RESPONSE_GENERATED", Instant.now(),
                Map.of("useMemory", useMemory, "userMessage", "Ola", "assistantMessage", "Ola!"));
    }
}
