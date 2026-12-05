package com.autolos.messaging;

public final class MessagingConstants {

	private MessagingConstants() {
	}

	public static final String AUTO_LOS_TOPIC_EXCHANGE = "autolos.events.topic";

	// Routing keys
	public static final String ROUTING_KEY_APPLICATION_SUBMITTED = "application.event.submitted";
	public static final String ROUTING_KEY_DECISION_RENDERED = "decision.event.rendered";
	public static final String ROUTING_KEY_DOCUMENT_UPLOADED = "document.event.uploaded";
    public static final String ROUTING_KEY_APPLICATION_READY_FOR_CONTRACT = "application.event.ready_for_contract";
    public static final String ROUTING_KEY_CONTRACT_GENERATED = "document.event.contract_generated";

	// Dedicated service queues
	public static final String QUEUE_DECISION_APPLICATION_SUBMITTED = "decision-service.application-submitted.queue";
	public static final String QUEUE_APPLICATION_DECISION_RENDERED = "application-service.decision-rendered.queue";
	public static final String QUEUE_APPLICATION_DOCUMENT_UPLOADED = "autolos.application.document-uploaded";
    public static final String QUEUE_DOCUMENT_READY_FOR_CONTRACT = "autolos.document.ready-for-contract";
    public static final String QUEUE_APPLICATION_CONTRACT_GENERATED = "autolos.application.contract-generated";

}
