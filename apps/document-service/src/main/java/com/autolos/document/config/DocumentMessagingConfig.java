package com.autolos.document.config;

import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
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

}