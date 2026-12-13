package com.autolos.document.config;

import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.autolos.messaging.impl.RabbitEventPublisher;

@Configuration
public class DocumentMessagingConfig {

    @Bean
    public Queue readyForContractQueue() {
        return new Queue(MessagingConstants.QUEUE_DOCUMENT_READY_FOR_CONTRACT, true);
    }

    @Bean
    public Binding readyForContractBinding(Queue readyForContractQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(readyForContractQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_APPLICATION_READY_FOR_CONTRACT);
    }

    @Bean
    EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }

    @Bean
    public Queue documentApplicationDeclinedQueue() {
        return QueueBuilder.durable(MessagingConstants.QUEUE_DOCUMENT_APPLICATION_DECLINED).build();
    }

    @Bean
    public Binding documentApplicationDeclinedBinding(Queue documentApplicationDeclinedQueue, TopicExchange autolosExchange) {
        return BindingBuilder.bind(documentApplicationDeclinedQueue)
                .to(autolosExchange)
                .with(MessagingConstants.ROUTING_KEY_APPLICATION_DECLINED);
    }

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


}
