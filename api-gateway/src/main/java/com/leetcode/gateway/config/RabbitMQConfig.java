package com.leetcode.gateway.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ configuration for async code execution.
 * Optimized for high throughput with multiple consumers.
 */
@Configuration
public class RabbitMQConfig {

    public static final String SUBMISSION_EXCHANGE = "submission.exchange";
    public static final String SUBMISSION_QUEUE = "submission.queue";
    public static final String LEADERBOARD_QUEUE = "leaderboard.queue";

    @Bean
    public TopicExchange submissionExchange() {
        return new TopicExchange(SUBMISSION_EXCHANGE);
    }

    @Bean
    public Queue submissionQueue() {
        return QueueBuilder.durable(SUBMISSION_QUEUE)
                .withArgument("x-max-priority", 10) // Priority queue for VIP submissions
                .build();
    }

    @Bean
    public Queue leaderboardQueue() {
        return QueueBuilder.durable(LEADERBOARD_QUEUE).build();
    }

    @Bean
    public Binding submissionBinding(Queue submissionQueue, TopicExchange submissionExchange) {
        return BindingBuilder.bind(submissionQueue)
                .to(submissionExchange)
                .with("submission.execute");
    }

    @Bean
    public Binding leaderboardBinding(Queue leaderboardQueue, TopicExchange submissionExchange) {
        return BindingBuilder.bind(leaderboardQueue)
                .to(submissionExchange)
                .with("leaderboard.update");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}
