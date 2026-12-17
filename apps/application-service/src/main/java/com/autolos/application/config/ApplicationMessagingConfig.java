package com.autolos.application.config;

import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import com.autolos.messaging.impl.RabbitEventPublisher;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationMessagingConfig {

    @Bean
    Queue applicationDecisionQueue() {
        return new Queue(MessagingConstants.QUEUE_APPLICATION_DECISION_RENDERED, true);
    }

    @Bean
    Queue applicationDocumentUploadedQueue() {
        return new Queue(MessagingConstants.QUEUE_APPLICATION_DOCUMENT_UPLOADED, true);
    }

    @Bean
    Queue applicationContractGeneratedQueue() {
        return new Queue(MessagingConstants.QUEUE_APPLICATION_CONTRACT_GENERATED, true);
    }

    @Bean
    Queue applicationLoanFundedQueue() {
        return new Queue(MessagingConstants.QUEUE_APPLICATION_LOAN_FUNDED, true);
    }

    @Bean
    Queue applicationAdverseActionGeneratedQueue() {
        return new Queue(MessagingConstants.QUEUE_APPLICATION_ADVERSE_ACTION_GENERATED, true);
    }

    @Bean
    Queue applicationCustomerMergedQueue() {
        return new Queue(MessagingConstants.QUEUE_CUSTOMER_MERGED_APPLICATION, true);
    }

    @Bean
    Binding applicationDecisionBinding(Queue applicationDecisionQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationDecisionQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_DECISION_RENDERED);
    }

    @Bean
    Binding documentUploadedBinding(Queue applicationDocumentUploadedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationDocumentUploadedQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_DOCUMENT_UPLOADED);
    }

    @Bean
    Binding contractGeneratedBinding(Queue applicationContractGeneratedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationContractGeneratedQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_CONTRACT_GENERATED);
    }

    @Bean
    Binding loanFundedBinding(Queue applicationLoanFundedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationLoanFundedQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_LOAN_FUNDED);
    }

    @Bean
    Binding adverseActionGeneratedBinding(Queue applicationAdverseActionGeneratedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationAdverseActionGeneratedQueue)
                .to(autoLosTopicExchange)
                .with(MessagingConstants.ROUTING_KEY_ADVERSE_ACTION_GENERATED);
    }

    @Bean
    Binding applicationCustomerMergedBinding(Queue applicationCustomerMergedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationCustomerMergedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_CUSTOMER_MERGED);
    }

    @Bean
    EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }

    @Bean
    Queue applicationIncomeVerifiedQueue() {
        return new Queue(MessagingConstants.QUEUE_APPLICATION_INCOME_VERIFIED, true);
    }

    @Bean
    Binding bindApplicationIncomeVerified(Queue applicationIncomeVerifiedQueue, TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationIncomeVerifiedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_INCOME_ASSESSMENT_COMPLETED);
    }

    @Bean
    public Queue applicationFraudAlertRaisedQueue() {
        return QueueBuilder.durable(MessagingConstants.QUEUE_APPLICATION_FRAUD_ALERT_RAISED).build();
    }

    @Bean
    public Binding bindApplicationFraudAlertRaised(
        Queue applicationFraudAlertRaisedQueue,
        TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationFraudAlertRaisedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_FRAUD_ALERT_RAISED);
    }

    @Bean
    Queue applicationFraudHoldClearedQueue() {
        return QueueBuilder.durable(MessagingConstants.QUEUE_APPLICATION_FRAUD_HOLD_CLEARED).build();
    }

    @Bean
    Binding bindApplicationFraudHoldCleared(
        Queue applicationFraudHoldClearedQueue,
        TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationFraudHoldClearedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_FRAUD_HOLD_CLEARED);
    }

    @Bean
    Queue applicationFraudConfirmedQueue() {
        return QueueBuilder.durable(MessagingConstants.QUEUE_APPLICATION_FRAUD_CONFIRMED).build();
    }

    @Bean
    Binding bindApplicationFraudConfirmed(
        Queue applicationFraudConfirmedQueue,
        TopicExchange autoLosTopicExchange) {
        return BindingBuilder.bind(applicationFraudConfirmedQueue)
            .to(autoLosTopicExchange)
            .with(MessagingConstants.ROUTING_KEY_FRAUD_CONFIRMED);
    }

}
