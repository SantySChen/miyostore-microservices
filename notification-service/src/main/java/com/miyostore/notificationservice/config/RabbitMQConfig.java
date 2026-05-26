package com.miyostore.notificationservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ configuration for notification-service.
 * Sets up queues, exchange, bindings and JSON serialization.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE        = "miyostore.events";
    public static final String QUEUE_ORDER     = "notification.order.placed";
    public static final String QUEUE_USER      = "notification.user.registered";
    public static final String KEY_ORDER       = "order.placed";
    public static final String KEY_USER        = "user.registered";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue orderQueue() {
        return QueueBuilder.durable(QUEUE_ORDER).build();
    }

    @Bean
    public Queue userQueue() {
        return QueueBuilder.durable(QUEUE_USER).build();
    }

    @Bean
    public Binding orderBinding() {
        return BindingBuilder.bind(orderQueue()).to(exchange()).with(KEY_ORDER);
    }

    @Bean
    public Binding userBinding() {
        return BindingBuilder.bind(userQueue()).to(exchange()).with(KEY_USER);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}