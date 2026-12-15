package com.autolos.customer.config;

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
public class MessagingConfig {

    @Bean
    Queue customerVerificationRequestQueue() {
        return new Queue(MessagingConstants.QUEUE_CUSTOMER_IDENTITY_VERIFICATION, true);
    }

    @Bean
    Binding customerVerificationRequestBinding(Queue customerVerificationRequestQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(customerVerificationRequestQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_CUSTOMER_IDENTITY_VERIFICATION);
    }

    @Bean
    Queue customerVerificationCompletedQueue() {
        return new Queue(MessagingConstants.QUEUE_CUSTOMER_IDENTITY_VERIFICATION_COMPLETED, true);
    }

    @Bean
    Binding customerVerificationCompletedBinding(Queue customerVerificationCompletedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(customerVerificationCompletedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_CUSTOMER_IDENTITY_VERIFICATION_COMPLETED);
    }

    @Bean
    Queue customerExposureUpdatedQueue() {
        return new Queue(MessagingConstants.QUEUE_CUSTOMER_EXPOSURE_UPDATED, true);
    }

    @Bean
    Binding customerExposureUpdatedBinding(Queue customerExposureUpdatedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(customerExposureUpdatedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_CUSTOMER_EXPOSURE_UPDATED);
    }

    @Bean
    EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }


}
