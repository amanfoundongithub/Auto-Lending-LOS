package com.autolos.decision.config;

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
public class DecisionMessagingConfig {

    @Bean
    public Queue decisionSubmissionQueue() {
        return new Queue(MessagingConstants.QUEUE_DECISION_APPLICATION_SUBMITTED, true);
    }

    @Bean
    public Binding decisionSubmissionBinding(Queue decisionSubmissionQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(decisionSubmissionQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_APPLICATION_SUBMITTED);
    }

    @Bean
    public EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }

    @Bean
    public Queue decisionIncomeVerifiedQueue() {
        return new Queue(MessagingConstants.QUEUE_DECISION_INCOME_VERIFIED, true);
    }

    @Bean
    public Binding bindDecisionIncomeVerified(
        Queue decisionIncomeVerifiedQueue,
        TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(decisionIncomeVerifiedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_INCOME_ASSESSMENT_COMPLETED);
    }

    @Bean
    public Queue decisionManualDecisionRequestedQueue() {
        return new Queue(MessagingConstants.QUEUE_DECISION_MANUAL_DECISION_REQUESTED, true);
    }

    @Bean
    public Binding decisionManualDecisionRequestedBinding(
        Queue decisionManualDecisionRequestedQueue,
        TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(decisionManualDecisionRequestedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_MANUAL_DECISION_REQUESTED);
    }
}
