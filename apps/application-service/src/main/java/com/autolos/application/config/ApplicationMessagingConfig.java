package com.autolos.application.config;

import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import com.autolos.messaging.impl.RabbitEventPublisher;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationMessagingConfig {

    @Bean
    public Queue applicationDecisionQueue() {
        return new Queue(MessagingConstants.QUEUE_APPLICATION_DECISION_RENDERED, true);
    }

    @Bean
    public Binding applicationDecisionBinding(Queue applicationDecisionQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationDecisionQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_DECISION_RENDERED);
    }

    @Bean
    public EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }
}