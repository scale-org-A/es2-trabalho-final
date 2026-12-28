package com.es2.agent_service.messaging;

import com.es2.agent_service.model.AgentEvent;

public interface AgentEventPublisher {

    void publish(String routingKey, AgentEvent event);
}
