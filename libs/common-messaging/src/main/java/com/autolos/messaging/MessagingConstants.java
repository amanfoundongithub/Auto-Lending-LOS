package com.autolos.messaging;

public final class MessagingConstants {

    private MessagingConstants() {
    }

    public static final String AUTO_LOS_TOPIC_EXCHANGE = "autolos.events.topic";

    // Routing keys (matching "autolos.event." + eventType.toLowerCase())
    public static final String ROUTING_KEY_APPLICATION_SUBMITTED = "autolos.event.application_submitted";
    public static final String ROUTING_KEY_DECISION_RENDERED = "autolos.event.decision_rendered";
    public static final String ROUTING_KEY_DOCUMENT_UPLOADED = "autolos.event.document_uploaded";
    public static final String ROUTING_KEY_APPLICATION_READY_FOR_CONTRACT = "autolos.event.application_ready_for_contract";
    public static final String ROUTING_KEY_CONTRACT_GENERATED = "autolos.event.contract_generated";
    public static final String ROUTING_KEY_FUNDING_REQUESTED = "autolos.event.funding_requested";
    public static final String ROUTING_KEY_LOAN_FUNDED = "autolos.event.loan_funded";
    public static final String ROUTING_KEY_APPLICATION_DECLINED = "autolos.event.application_declined";
    public static final String ROUTING_KEY_ADVERSE_ACTION_GENERATED = "autolos.event.adverse_action_generated";
    public static final String ROUTING_KEY_CUSTOMER_IDENTITY_VERIFICATION = "autolos.event.customer_identity_verification";
    public static final String ROUTING_KEY_CUSTOMER_IDENTITY_VERIFICATION_COMPLETED = "autolos.event.customer_identity_verification_completed";
    public static final String ROUTING_KEY_CUSTOMER_EXPOSURE_UPDATED = "autolos.event.customer_exposure_updated";
    public static final String ROUTING_KEY_CUSTOMER_MERGED = "autolos.event.customer_merged";
    public static final String ROUTING_KEY_FUNDING_TITLE_SLA_BREACHED = "autolos.event.funding.title.sla.breached";
    public static final String ROUTING_KEY_FUNDING_RECOURSE_CLAWBACK_TRIGGERED = "autolos.event.funding.recourse.clawback.triggered";
    public static final String ROUTING_KEY_DEALER_GOVERNANCE_UPDATED = "autolos.event.dealer.governance.updated";
    public static final String ROUTING_KEY_DEALER_AUTO_SUSPENDED = "autolos.event.dealer.auto.suspended";
    public static final String ROUTING_KEY_INCOME_APP_SUBMITTED = "autolos.event.income.application.submitted.queue";
    public static final String ROUTING_KEY_INCOME_DOC_UPLOADED = "autolos.event.income.document.uploaded.queue";
    public static final String ROUTING_KEY_INCOME_ASSESSMENT_COMPLETED = "autolos.event.income_assessment_completed";
    public static final String ROUTING_KEY_FRAUD_ALERT_RAISED = "autolos.event.fraud_alert_raised";
    public static final String ROUTING_KEY_FRAUD_HOLD_CLEARED = "autolos.event.fraud_hold_cleared";
    public static final String ROUTING_KEY_FRAUD_CONFIRMED = "autolos.event.fraud_confirmed";
    public static final String ROUTING_KEY_MANUAL_DECISION_REQUESTED = "autolos.event.manual_decision_requested";

    // Dedicated service queues
    public static final String QUEUE_DECISION_APPLICATION_SUBMITTED = "autolos.decision.application-submitted";
    public static final String QUEUE_APPLICATION_DECISION_RENDERED = "autolos.application.decision-rendered";
    public static final String QUEUE_APPLICATION_DOCUMENT_UPLOADED = "autolos.application.document-uploaded";
    public static final String QUEUE_DOCUMENT_READY_FOR_CONTRACT = "autolos.document.ready-for-contract";
    public static final String QUEUE_APPLICATION_CONTRACT_GENERATED = "autolos.application.contract-generated";
    public static final String QUEUE_FUNDING_EXECUTION = "autolos.funding.execution";
    public static final String QUEUE_APPLICATION_LOAN_FUNDED = "autolos.application.loan-funded";
    public static final String QUEUE_SERVICING_LOAN_FUNDED = "autolos.servicing.loan-funded";
    public static final String QUEUE_DOCUMENT_APPLICATION_DECLINED = "autolos.document.application-declined";
    public static final String QUEUE_APPLICATION_ADVERSE_ACTION_GENERATED = "autolos.application.adverse-action-generated";
    public static final String QUEUE_CUSTOMER_IDENTITY_VERIFICATION = "autolos.customer.customer_identity_verification";
    public static final String QUEUE_CUSTOMER_IDENTITY_VERIFICATION_COMPLETED = "autolos.customer.customer_identity_verification_completed";
    public static final String QUEUE_CUSTOMER_EXPOSURE_UPDATED = "autolos.customer.customer_exposure_updated";
    public static final String QUEUE_CUSTOMER_MERGED_SERVICING = "autolos.servicing.customer_merged";
    public static final String QUEUE_CUSTOMER_MERGED_APPLICATION = "autolos.application.customer_merged";
    public static final String QUEUE_DEALER_TITLE_SLA_BREACHED = "autolos.dealer.title-sla-breached";
    public static final String QUEUE_DEALER_RECOURSE_CLAWBACK_TRIGGERED = "autolos.dealer.recourse-clawback-triggered";
    public static final String QUEUE_INCOME_APP_SUBMITTED = "autolos.income.application-submitted";
    public static final String QUEUE_INCOME_DOC_UPLOADED = "autolos.income.document-uploaded";
    public static final String QUEUE_APPLICATION_INCOME_VERIFIED = "autolos.application.income-verified";
    public static final String QUEUE_DECISION_INCOME_VERIFIED = "autolos.decision.income-verified";
    public static final String QUEUE_APPLICATION_FRAUD_ALERT_RAISED = "autolos.application.fraud-alert-raised";
    public static final String QUEUE_APPLICATION_FRAUD_HOLD_CLEARED = "autolos.application.fraud-hold-cleared";
    public static final String QUEUE_APPLICATION_FRAUD_CONFIRMED = "autolos.application.fraud-confirmed";
    public static final String QUEUE_DECISION_MANUAL_DECISION_REQUESTED = "autolos.decision.manual-decision-requested";
    public static final String QUEUE_FUNDING_FRAUD_ALERT_RAISED = "autolos.funding.fraud-alert-raised";

    public static final String QUEUE_NOTIFICATION_APPLICATION_SUBMITTED = "autolos.notification.application-submitted";
    public static final String QUEUE_NOTIFICATION_DECISION_RENDERED = "autolos.notification.decision-rendered";
    public static final String QUEUE_NOTIFICATION_APPLICATION_DECLINED = "autolos.notification.application-declined";
    public static final String QUEUE_NOTIFICATION_FRAUD_ALERT_RAISED = "autolos.notification.fraud-alert-raised";
    public static final String QUEUE_NOTIFICATION_FRAUD_HOLD_CLEARED = "autolos.notification.fraud-hold-cleared";
    public static final String QUEUE_NOTIFICATION_CONTRACT_GENERATED = "autolos.notification.contract-generated";
    public static final String QUEUE_NOTIFICATION_LOAN_FUNDED = "autolos.notification.loan-funded";


}
