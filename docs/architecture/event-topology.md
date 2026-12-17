# AutoLOS Event Topology

All asynchronous domain events flow through a single durable RabbitMQ topic exchange:

- **Exchange:** `autolos.events.topic` (`TopicExchange`, durable)
- **Envelope:** `DomainEvent<T>` (carries `eventId`, `eventType`, `aggregateId`, `payload`, `correlationId`, `occurredAt`)
- **Publisher:** `RabbitEventPublisher` (`:libs:common-messaging`), which automatically propagates `CorrelationIdFilter.CORRELATION_ID_HEADER` from MDC into AMQP message headers.

---

## 1. Service Port Reference

| Service | Port | Primary Responsibility |
| :--- | :--- | :--- |
| `api-gateway` | `18053` | Edge routing, JWT validation, header stripping & RBAC |
| `dealer-service` | `18073` | Dealership governance, rooftops, title SLA & recourse clawbacks |
| `application-service` | `18083` | Deal lifecycle, stipulations & fraud hold orchestration |
| `decision-service` | `18084` | Credit policy evaluation & auto-approval decisions |
| `collateral-service` | `18085` | VIN decode & vehicle valuation |
| `credit-service` | `18086` | Credit bureau pulls & scoring |
| `document-service` | `18087` | Document uploads, MinIO storage & adverse action notices |
| `funding-service` | `18088` | Disbursement, title SLA monitoring & recourse clawbacks |
| `iam-service` | `8090` | Auth, sessions, RBAC & single-use borrower magic links |
| `fraud-detection-service` | `9963` | Powerbooking, velocity rings, straw-borrower scoring & cases |
| `customer-service` | `18132` | Customer profiles, identity verification & exposure tracking |
| `servicing-service` | `18199` | Schedules, EMIs, amortization & post-merge loan updates |
| `income-service` | `18355` | Paystub/bank statement assessment & variance checks |

---

## 2. Routing Keys & Queue Bindings

| Event Type | Routing Key | Queue Name | Consumer Service |
| :--- | :--- | :--- | :--- |
| `APPLICATION_SUBMITTED` | `autolos.event.application_submitted` | `autolos.decision.application-submitted` | `decision-service` |
| `APPLICATION_SUBMITTED` | `autolos.event.income.application.submitted.queue` | `autolos.income.application-submitted` | `income-service` |
| `DECISION_RENDERED` | `autolos.event.decision_rendered` | `autolos.application.decision-rendered` | `application-service` |
| `DOCUMENT_UPLOADED` | `autolos.event.document_uploaded` | `autolos.application.document-uploaded` | `application-service` |
| `DOCUMENT_UPLOADED` | `autolos.event.income.document.uploaded.queue` | `autolos.income.document-uploaded` | `income-service` |
| `INCOME_ASSESSMENT_COMPLETED` | `autolos.event.income_assessment_completed` | `autolos.application.income-verified` | `application-service` |
| `INCOME_ASSESSMENT_COMPLETED` | `autolos.event.income_assessment_completed` | `autolos.decision.income-verified` | `decision-service` |
| `APPLICATION_READY_FOR_CONTRACT` | `autolos.event.application_ready_for_contract` | `autolos.document.ready-for-contract` | `document-service` |
| `CONTRACT_GENERATED` | `autolos.event.contract_generated` | `autolos.application.contract-generated` | `application-service` |
| `FUNDING_REQUESTED` | `autolos.event.funding_requested` | `autolos.funding.execution` | `funding-service` |
| `LOAN_FUNDED` | `autolos.event.loan_funded` | `autolos.application.loan-funded` | `application-service` |
| `LOAN_FUNDED` | `autolos.event.loan_funded` | `autolos.servicing.loan-funded` | `servicing-service` |
| `APPLICATION_DECLINED` | `autolos.event.application_declined` | `autolos.document.application-declined` | `document-service` |
| `ADVERSE_ACTION_GENERATED` | `autolos.event.adverse_action_generated` | `autolos.application.adverse-action-generated` | `application-service` |
| `CUSTOMER_VERIFICATION_REQUESTED` | `autolos.event.customer_identity_verification` | `autolos.customer.customer_identity_verification` | `customer-service` |
| `CUSTOMER_VERIFICATION_COMPLETED` | `autolos.event.customer_identity_verification_completed` | `autolos.customer.customer_identity_verification_completed` | `customer-service` |
| `CUSTOMER_EXPOSURE_UPDATED` | `autolos.event.customer_exposure_updated` | `autolos.customer.customer_exposure_updated` | `customer-service` |
| `CUSTOMER_MERGED` | `autolos.event.customer_merged` | `autolos.application.customer_merged` | `application-service` |
| `CUSTOMER_MERGED` | `autolos.event.customer_merged` | `autolos.servicing.customer_merged` | `servicing-service` |
| `FUNDING_TITLE_SLA_BREACHED` | `autolos.event.funding.title.sla.breached` | `autolos.dealer.title-sla-breached` | `dealer-service` |
| `FUNDING_RECOURSE_CLAWBACK_TRIGGERED` | `autolos.event.funding.recourse.clawback.triggered` | `autolos.dealer.recourse-clawback-triggered` | `dealer-service` |
| `DEALER_GOVERNANCE_UPDATED` | `autolos.event.dealer.governance.updated` | — | *(Broadcast)* |
| `DEALER_AUTO_SUSPENDED` | `autolos.event.dealer.auto.suspended` | — | *(Broadcast)* |
| `FRAUD_ALERT_RAISED` | `autolos.event.fraud_alert_raised` | `autolos.application.fraud-alert-raised` | `application-service` |
| `FRAUD_ALERT_RAISED` | `autolos.event.fraud_alert_raised` | `autolos.funding.fraud-alert-raised` | `funding-service` |
| `FRAUD_HOLD_CLEARED` | `autolos.event.fraud_hold_cleared` | `autolos.application.fraud-hold-cleared` | `application-service` |
| `FRAUD_CONFIRMED` | `autolos.event.fraud_confirmed` | `autolos.application.fraud-confirmed` | `application-service` |

---

## 3. Core Lifecycle & Fraud Hold Sequence

```mermaid
sequenceDiagram
    autonumber
    actor Dealer as Dealer / F&I
    participant GW as api-gateway (:18053)
    participant APP as application-service (:18083)
    participant RMQ as RabbitMQ (autolos.events.topic)
    participant INC as income-service (:18355)
    participant DEC as decision-service (:18084)
    participant FRAUD as fraud-detection-service (:9963)
    actor Analyst as FRAUD_ANALYST
    participant FUND as funding-service (:18088)

    Dealer->>GW: POST /api/v1/applications (submit)
    GW->>APP: Forward with X-User-Id / X-Dealer-Id
    APP->>RMQ: APPLICATION_SUBMITTED
    RMQ->>INC: autolos.income.application-submitted
    RMQ->>DEC: autolos.decision.application-submitted

    DEC->>FRAUD: POST /api/v1/fraud/evaluate (sync)
    alt Score >= 45 (HOLD_FOR_INVESTIGATION / AUTO_DECLINE)
        FRAUD->>RMQ: FRAUD_ALERT_RAISED
        RMQ->>APP: autolos.application.fraud-alert-raised (applyFraudHold)
        RMQ->>FUND: autolos.funding.fraud-alert-raised (block disbursement)
        Analyst->>GW: POST /api/v1/fraud/cases/{caseId}/resolve
        GW->>FRAUD: Forward (FRAUD_ANALYST)
        alt FALSE_POSITIVE
            FRAUD->>RMQ: FRAUD_HOLD_CLEARED
            RMQ->>APP: autolos.application.fraud-hold-cleared (clearFraudHold)
        else CONFIRMED_FRAUD
            FRAUD->>RMQ: FRAUD_CONFIRMED
            RMQ->>APP: autolos.application.fraud-confirmed (DECLINED)
        end
    end

    INC->>RMQ: INCOME_ASSESSMENT_COMPLETED
    RMQ->>APP: autolos.application.income-verified
    RMQ->>DEC: autolos.decision.income-verified
    DEC->>RMQ: DECISION_RENDERED
    RMQ->>APP: autolos.application.decision-rendered
