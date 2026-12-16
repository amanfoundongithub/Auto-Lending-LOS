package com.autolos.income.config;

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
public class IncomeMessagingConfig {
    @Bean
    public TopicExchange autoLosTopicExchange() {
        return new TopicExchange(MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE, true, false);
    }

    @Bean
    public Queue incomeAppSubmittedQueue() {
        return new Queue(MessagingConstants.QUEUE_INCOME_APP_SUBMITTED, true);
    }

    @Bean
    public Queue incomeDocUploadedQueue() {
        return new Queue(MessagingConstants.QUEUE_INCOME_DOC_UPLOADED, true);
    }

    @Bean
    public Binding bindIncomeAppSubmitted(Queue incomeAppSubmittedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(incomeAppSubmittedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_APPLICATION_SUBMITTED);
    }

    @Bean
    public Binding bindIncomeDocUploaded(Queue incomeDocUploadedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(incomeDocUploadedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_DOCUMENT_UPLOADED);
    }

    @Bean
    public EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }
//
//    @Bean
//    public JacksonJsonMessageConverter jacksonJsonMessageConverter() {
//        return new JacksonJsonMessageConverter();
//    }
}
