package com.es2.agent_service.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;

import com.es2.agent_service.config.RabbitMqConfig;
import com.es2.agent_service.model.AgentEvent;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "false")
public class RabbitAgentEventPublisher implements AgentEventPublisher {
    private static final Logger LOGGER = LoggerFactory.getLogger(RabbitAgentEventPublisher.class);
    private final RabbitTemplate rabbitTemplate;
    private final TaskExecutor taskExecutor;

    public RabbitAgentEventPublisher(RabbitTemplate rabbitTemplate,
            @Qualifier("agentEventExecutor") TaskExecutor taskExecutor) {
        this.rabbitTemplate = rabbitTemplate;
        this.rabbitTemplate.setObservationEnabled(true);
        this.taskExecutor = taskExecutor;
    }

    @Override
    public void publish(String routingKey, AgentEvent event) {
        try {
            taskExecutor.execute(() -> send(routingKey, event));
        } catch (RuntimeException exception) {
            LOGGER.warn("Fila local de telemetria cheia; evento descartado. routingKey={}, eventId={}",
                    routingKey, event.eventId(), exception);
        }
    }

    private void send(String routingKey, AgentEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE, routingKey, event);
        } catch (RuntimeException exception) {
            LOGGER.warn("RabbitMQ indisponível; evento descartado sem interromper o chat. routingKey={}, eventId={}",
                    routingKey, event.eventId(), exception);
        }
    }
}
