package com.ik.exam.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public DirectExchange videoViewExchange() {
        return new DirectExchange("video.view.exchange");
    }

    @Bean
    public Queue videoViewQueue() {
        return QueueBuilder.durable("video.view.queue").build();
    }

    @Bean
    public Binding videoViewBinding() {
        return BindingBuilder.bind(videoViewQueue())
                .to(videoViewExchange())
                .with("video.view.routing.key");
    }
}