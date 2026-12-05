package com.autolos.messaging;

public final class MessagingConstants {

	private MessagingConstants() {
	}

	public static final String AUTO_LOS_TOPIC_EXCHANGE = "autolos.events.topic";

	// Routing keys
	public static final String ROUTING_KEY_APPLICATION_SUBMITTED = "application.event.submitted";
	public static final String ROUTING_KEY_DECISION_RENDERED = "decision.event.rendered";

	// Dedicated service queues
	public static final String QUEUE_DECISION_APPLICATION_SUBMITTED = "decision-service.application-submitted.queue";
	public static final String QUEUE_APPLICATION_DECISION_RENDERED = "application-service.decision-rendered.queue";

}
