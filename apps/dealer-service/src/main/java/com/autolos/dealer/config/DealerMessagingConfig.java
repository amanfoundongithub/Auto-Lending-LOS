package com.autolos.dealer.config;

import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import com.autolos.messaging.impl.RabbitEventPublisher;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DealerMessagingConfig {

    @Bean
    Queue dealerTitleSlaBreachQueue() {
        return new Queue(MessagingConstants.QUEUE_DEALER_TITLE_SLA_BREACHED, true);
    }

    @Bean
    Queue dealerRecourseClawbackQueue() {
        return new Queue(MessagingConstants.QUEUE_DEALER_RECOURSE_CLAWBACK_TRIGGERED, true);
    }

    @Bean
    Binding dealerTitleSlaBreachBinding(
            @Qualifier("dealerTitleSlaBreachQueue") Queue queue,
            TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(queue).to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_FUNDING_TITLE_SLA_BREACHED);
    }

    @Bean
    Binding dealerRecourseClawbackBinding(
            @Qualifier("dealerRecourseClawbackQueue") Queue queue,
            TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(queue).to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_FUNDING_RECOURSE_CLAWBACK_TRIGGERED);
    }

    @Bean
    EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }
}
