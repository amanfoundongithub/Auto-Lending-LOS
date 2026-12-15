package com.autolos.servicing.config;

import com.autolos.messaging.MessagingConstants;
import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.impl.RabbitEventPublisher;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ServicingMessagingConfig {
    @Bean
    Queue servicingLoanFundedQueue() {
        return new Queue(MessagingConstants.QUEUE_SERVICING_LOAN_FUNDED, true);
    }

    @Bean
    Binding servicingLoanFundedBinding(Queue servicingLoanFundedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(servicingLoanFundedQueue)
                .to(autoLosTopicExchange).with(MessagingConstants.ROUTING_KEY_LOAN_FUNDED);
    }

    @Bean
    Queue servicingCustomerMergedQueue() {
        return new Queue(MessagingConstants.QUEUE_CUSTOMER_MERGED_SERVICING, true);
    }

    @Bean
    Binding servicingCustomerMergedBinding(Queue servicingCustomerMergedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(servicingCustomerMergedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_CUSTOMER_MERGED);
    }

    @Bean
    EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }
}
