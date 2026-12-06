package com.autolos.funding.config;

import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.impl.RabbitEventPublisher;
import com.autolos.messaging.MessagingConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FundingMessagingConfig {

    @Bean
    Queue fundingExecutionQueue() {
        return new Queue(MessagingConstants.QUEUE_FUNDING_EXECUTION, true);
    }

    @Bean
    Binding fundingExecutionBinding(Queue fundingExecutionQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(fundingExecutionQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_FUNDING_REQUESTED);
    }

    @Bean
    EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }
}