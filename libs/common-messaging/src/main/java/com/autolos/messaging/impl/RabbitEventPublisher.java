package com.autolos.messaging.impl;

import com.autolos.contracts.events.DomainEvent;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

public class RabbitEventPublisher implements EventPublisher {

	private static final Logger log = LoggerFactory.getLogger(RabbitEventPublisher.class);

	private final RabbitTemplate rabbitTemplate;
	private final String defaultExchange;

	public RabbitEventPublisher(RabbitTemplate rabbitTemplate, String defaultExchange) {
		this.rabbitTemplate = rabbitTemplate;
		this.defaultExchange = defaultExchange;
	}

	@Override
	public <T> void publish(DomainEvent<T> event) {
		String routingKey = resolveRoutingKey(event.eventType());
		String correlationId = event.correlationId() != null
				? event.correlationId()
				: MDC.get(CorrelationIdFilter.MDC_KEY);

		log.info(
				"[RABBITMQ PUBLISH] Exchange='{}', RoutingKey='{}', EventType='{}', AggregateId='{}', CorrelationId='{}'",
				defaultExchange, routingKey, event.eventType(), event.aggregateId(), correlationId);

		rabbitTemplate.convertAndSend(defaultExchange, routingKey, event, message -> {
			if (correlationId != null) {
				message.getMessageProperties().setHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
				message.getMessageProperties().setCorrelationId(correlationId);
			}
			return message;
		});
	}

	private String resolveRoutingKey(String eventType) {
		return switch (eventType) {
			case "APPLICATION_SUBMITTED" -> MessagingConstants.ROUTING_KEY_APPLICATION_SUBMITTED;
			case "DECISION_RENDERED" -> MessagingConstants.ROUTING_KEY_DECISION_RENDERED;
			case "APPLICATION_READY_FOR_CONTRACT" -> MessagingConstants.ROUTING_KEY_APPLICATION_READY_FOR_CONTRACT;
			case "DOCUMENT_UPLOADED" -> MessagingConstants.ROUTING_KEY_DOCUMENT_UPLOADED;
			case "CONTRACT_GENERATED" -> MessagingConstants.ROUTING_KEY_CONTRACT_GENERATED;
			case "ADVERSE_ACTION_GENERATED" -> MessagingConstants.ROUTING_KEY_ADVERSE_ACTION_GENERATED;
			case "APPLICATION_DECLINED" -> MessagingConstants.ROUTING_KEY_APPLICATION_DECLINED;
            case "CUSTOMER_VERIFICATION_REQUESTED" -> MessagingConstants.ROUTING_KEY_CUSTOMER_IDENTITY_VERIFICATION;
            case "CUSTOMER_VERIFICATION_COMPLETED" -> MessagingConstants.ROUTING_KEY_CUSTOMER_IDENTITY_VERIFICATION_COMPLETED;
            case "INCOME_ASSESSMENT_COMPLETED" -> MessagingConstants.ROUTING_KEY_INCOME_ASSESSMENT_COMPLETED;
            case "FRAUD_ALERT_RAISED" -> MessagingConstants.ROUTING_KEY_FRAUD_ALERT_RAISED;
            case "FRAUD_HOLD_CLEARED" -> MessagingConstants.ROUTING_KEY_FRAUD_HOLD_CLEARED;
            case "FRAUD_CONFIRMED" -> MessagingConstants.ROUTING_KEY_FRAUD_CONFIRMED;
            case "MANUAL_DECISION_REQUESTED" -> MessagingConstants.ROUTING_KEY_MANUAL_DECISION_REQUESTED;
			default -> "autolos.event." + eventType.toLowerCase();
		};
	}
}
