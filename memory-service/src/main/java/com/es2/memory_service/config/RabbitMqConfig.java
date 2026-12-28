package com.es2.memory_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String AGENT_EVENTS_EXCHANGE = "agent.events";
    public static final String MEMORY_CONTEXT_QUEUE = "memory.context";
    public static final String RESPONSE_GENERATED_ROUTING_KEY = "agent.response.generated";

    @Bean
    TopicExchange agentEventsExchange() {
        return new TopicExchange(AGENT_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    Queue memoryContextQueue() {
        return new Queue(MEMORY_CONTEXT_QUEUE, true);
    }

    @Bean
    Binding memoryContextBinding(Queue memoryContextQueue, TopicExchange agentEventsExchange) {
        return BindingBuilder.bind(memoryContextQueue)
                .to(agentEventsExchange)
                .with(RESPONSE_GENERATED_ROUTING_KEY);
    }

    @Bean
    SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer,
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setObservationEnabled(true);
        return factory;
    }
}
