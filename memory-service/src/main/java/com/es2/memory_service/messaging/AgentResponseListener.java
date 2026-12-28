package com.es2.memory_service.messaging;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.es2.memory_service.config.RabbitMqConfig;
import com.es2.memory_service.service.AgentContextService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class AgentResponseListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(AgentResponseListener.class);

    private final ObjectMapper objectMapper;
    private final AgentContextService agentContextService;

    public AgentResponseListener(ObjectMapper objectMapper, AgentContextService agentContextService) {
        this.objectMapper = objectMapper;
        this.agentContextService = agentContextService;
    }

    @RabbitListener(queues = RabbitMqConfig.MEMORY_CONTEXT_QUEUE)
    public void consume(Message message) throws IOException {
        AgentResponseEvent event = objectMapper.readValue(message.getBody(), AgentResponseEvent.class);

        if (!"RESPONSE_GENERATED".equals(event.type())) {
            LOGGER.debug("Evento ignorado pelo contexto: {}", event.type());
            return;
        }
        if (!Boolean.TRUE.equals(event.metadata().get("useMemory"))) {
            LOGGER.debug("Memória desabilitada para o evento {}", event.eventId());
            return;
        }

        agentContextService.save(event);
        LOGGER.info("Contexto salvo via RabbitMQ. eventId={}, conversationId={}",
                event.eventId(), event.conversationId());
    }
}
