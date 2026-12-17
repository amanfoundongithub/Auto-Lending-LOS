# AutoLOS Architecture Decision Records (ADRs)

Short records capturing the key trade-offs behind the platform's design.

---

## ADR-001: Database-per-Service with MongoDB

- **Status:** Accepted
- **Context:** AutoLOS spans 12 distinct bounded contexts (`application`, `customer`, `credit`, `collateral`, `income`, `fraud-detection`, `decision`, `document`, `funding`, `servicing`, `dealer`, `iam`) with different schemas and read/write patterns.
- **Decision:** Assign each microservice its own isolated MongoDB database (e.g., `autolos_iam`, `autolos_fraud`, `autolos_application`) with no cross-service database reads or writes.
- **Consequences:**
  - *Pros:* Independent schema evolution, clear ownership boundaries, and simpler local testing per service.
  - *Cons:* Cross-domain reads require REST aggregation or materialized views built from RabbitMQ events; no multi-service ACID transactions.

---

## ADR-002: Single Topic Exchange (`autolos.events.topic`)

- **Status:** Accepted
- **Context:** Multiple services react to lifecycle milestones (e.g., `APPLICATION_SUBMITTED`, `INCOME_ASSESSMENT_COMPLETED`, `FRAUD_ALERT_RAISED`).
- **Decision:** Route all asynchronous domain events through a single durable RabbitMQ `TopicExchange` (`autolos.events.topic`) wrapped in a standardized `DomainEvent<T>` envelope via `RabbitEventPublisher`.
- **Consequences:**
  - *Pros:* Centralized routing conventions (`MessagingConstants`), automatic `CorrelationId` propagation via MDC headers, and minimal broker topology overhead.
  - *Cons:* Requires disciplined routing-key naming and per-consumer dead-letter queues (`*.dlq`) to isolate poison messages.

---

## ADR-003: Dedicated `FRAUD_ANALYST` Role & Separation of Duties

- **Status:** Accepted
- **Context:** Fraud investigations expose cross-application velocity links (shared SSNs, phones, emails, VINs across unrelated customers) that standard underwriters and dealer staff should not view.
- **Decision:** Introduce a dedicated `FRAUD_ANALYST` role in `iam-service` with exclusive authority to resolve fraud cases (`FALSE_POSITIVE` or `CONFIRMED_FRAUD`). `UNDERWRITER` and `FUNDER_OPS` see only hold status; dealers see generic review status.
- **Consequences:**
  - *Pros:* Prevents conflict of interest with loan volume/funding speed metrics and limits sensitive cross-account data exposure.
  - *Cons:* Adds a manual handoff step for deals scoring above the hold threshold (`>= 45`).

---

## ADR-004: Hybrid Fraud Evaluation (Sync Gate + Async Hold Lifecycle)

- **Status:** Accepted
- **Context:** Auto-approval decisions should not bypass fraud scoring, yet downstream services (`application-service`, `funding-service`) must also react reliably when holds are raised or resolved.
- **Decision:** Use a synchronous REST call (`decision-service` -> `POST /api/v1/fraud/evaluate`) for pre-decision scoring, and RabbitMQ events (`FRAUD_ALERT_RAISED`, `FRAUD_HOLD_CLEARED`, `FRAUD_CONFIRMED`) for asynchronous state updates and funding blocks.
- **Consequences:**
  - *Pros:* Immediate fraud score during underwriting paired with decoupled downstream enforcement.
  - *Cons:* `decision-service` should wrap the sync call with a timeout/circuit breaker (e.g., failing closed to `HOLD_FOR_INVESTIGATION`).

---

## ADR-005: Stateless JWTs + Single-Use Borrower Magic Links

- **Status:** Accepted
- **Context:** Internal staff, dealers, and external borrowers have very different access lifetimes and security requirements.
- **Decision:** Issue stateless JWTs via `iam-service` (`:8090`) validated at `api-gateway` (`:18053`) with header stripping, and use short-lived, single-use magic links exchanged for scoped JWTs for borrower e-signing flows.
- **Consequences:**
  - *Pros:* Avoids forcing borrowers to create permanent accounts while limiting token blast radius.
  - *Cons:* Requires atomic single-use consumption guards on magic-link exchange endpoints.
