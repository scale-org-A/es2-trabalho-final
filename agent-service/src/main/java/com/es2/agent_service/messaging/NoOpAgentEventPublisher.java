package com.es2.agent_service.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.es2.agent_service.model.AgentEvent;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "true", matchIfMissing = true)
public class NoOpAgentEventPublisher implements AgentEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(NoOpAgentEventPublisher.class);

    @Override
    public void publish(String routingKey, AgentEvent event) {
        LOGGER.info("Mock event published. routingKey={}, type={}, correlationId={}",
                routingKey,
                event.type(),
                event.correlationId());
    }
}
