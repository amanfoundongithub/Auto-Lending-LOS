# AutoLOS Operations Runbook

Complete operational reference for booting, verifying, and troubleshooting the 12-service AutoLOS stack + `api-gateway`.

---

## 1. Prerequisites & Shared Infrastructure

Start these before booting any microservice:

| Component | Default Address | Purpose |
| :--- | :--- | :--- |
| **MongoDB** | `mongodb://localhost:27017` | Isolated database per service (`autolos_iam`, `autolos_fraud`, `autolos_application`, etc.) |
| **RabbitMQ** | `amqp://localhost:5672` | Topic exchange `autolos.events.topic` |
| **RabbitMQ Management UI** | `http://localhost:15672` | Inspect exchanges, bindings, queues, and message rates (`guest` / `guest` locally) |
| **MinIO** | `http://localhost:9000` (API) | Object storage for `document-service` uploads & generated notices |

---

## 2. Service Port & Startup Order Reference

Boot in layers so edge routing, IAM, and domain dependencies are ready in order:

| Layer | Service | Port | Health Endpoint |
| :--- | :--- | :--- | :--- |
| **1. Edge & Platform** | `iam-service` | `8090` | `http://localhost:8090/actuator/health` |
| | `api-gateway` | `18053` | `http://localhost:18053/actuator/health` |
| | `dealer-service` | `18073` | `http://localhost:18073/actuator/health` |
| **2. Core Origination** | `customer-service` | `18132` | `http://localhost:18132/actuator/health` |
| | `collateral-service` | `18085` | `http://localhost:18085/actuator/health` |
| | `credit-service` | `18086` | `http://localhost:18086/actuator/health` |
| | `income-service` | `18355` | `http://localhost:18355/actuator/health` |
| | `fraud-detection-service` | `9963` | `http://localhost:9963/actuator/health` |
| **3. Workflow & Closing** | `application-service` | `18083` | `http://localhost:18083/actuator/health` |
| | `decision-service` | `18084` | `http://localhost:18084/actuator/health` |
| | `document-service` | `18087` | `http://localhost:18087/actuator/health` |
| **4. Post-Closing** | `funding-service` | `18088` | `http://localhost:18088/actuator/health` |
| | `servicing-service` | `18199` | `http://localhost:18199/actuator/health` |

---

## 3. Environment Variables

| Variable | Local Default | Notes |
| :--- | :--- | :--- |
| `MONGODB_URI` | `mongodb://localhost:27017/<service_db>` | Each service uses its own isolated DB (e.g., `autolos_fraud`) |
| `RABBITMQ_HOST` | `localhost` | RabbitMQ broker hostname |
| `RABBITMQ_PORT` | `5672` | RabbitMQ AMQP port |
| `RABBITMQ_USER` | `guest` | RabbitMQ username |
| `RABBITMQ_PASS` | `guest` | RabbitMQ password |
| `JWT_SECRET` | *(set in `.env`)* | Shared signing key for `iam-service` and `api-gateway` |
| `FRAUD_HOLD_SCORE` | `45` | Overrides `fraud.thresholds.hold-score` |
| `FRAUD_AUTO_DECLINE_SCORE` | `80` | Overrides `fraud.thresholds.auto-decline-score` |
| `POWERBOOKING_VARIANCE_PCT` | `10.0` | Overrides `fraud.thresholds.powerbooking-variance-pct` |

---

## 4. Seeded Dev Accounts (`iam-service`)

| User ID | Email | Role | Scope |
| :--- | :--- | :--- | :--- |
| `USR-FRAUD-01` | `fraud@autolos.com` | `FRAUD_ANALYST` | Global (fraud case queue & resolution) |

*(Add any other seeded accounts for `DEALER_SALES`, `DEALER_FI`, `UNDERWRITER`, `SENIOR_UW`, `FUNDER_OPS`, and `SYSTEM_ADMIN` here as needed.)*

---

## 5. Health Check Sweep

Run this one-liner to verify all 13 JVMs are up:

```bash
for port in 18053 8090 18073 18083 18084 18085 18086 18087 18088 9963 18132 18199 18355; do
  echo -n ":$port -> "
  curl -sf "http://localhost:$port/actuator/health" || echo "DOWN"
  echo
done
```

---

## 6. Fraud Detection Smoke Tests (`:9963`)

### A. Evaluate a Deal (Triggers Powerbooking + Straw-Borrower Hold)
```bash
curl -s -X POST http://localhost:9963/api/v1/fraud/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "applicationId": "APP-SMOKE-001",
    "dealerId": "DLR-APEX-001",
    "rooftopId": "ROOF-HYD-01",
    "primaryCustomerId": "CUST-101",
    "primaryTaxId": "ABCDE1234F",
    "primaryEmail": "buyer@example.com",
    "primaryPhone": "+919876543210",
    "primaryPostalCode": "500081",
    "coApplicants": [
      {
        "customerId": "CUST-201",
        "taxId": "XYZPQ5678G",
        "email": "cosigner@example.com",
        "phone": "+919123456780",
        "postalCode": "500034",
        "statedMonthlyIncome": 120000,
        "verifiedMonthlyIncome": 115000,
        "creditScore": 765
      }
    ],
    "vin": "MAT626281PKA12345",
    "submittedBookValue": 1450000,
    "factoryBaseBookValue": 1200000,
    "requestedLoanAmount": 1100000,
    "statedMonthlyIncome": 80000,
    "verifiedMonthlyIncome": 78000,
    "creditScore": 560
  }' | jq
```
Expected: `fraudScore: 60`, `riskLevel: "HIGH"`, `recommendedAction: "HOLD_FOR_INVESTIGATION"`, `fundingBlocked: true`, `caseId` returned, and `FRAUD_ALERT_RAISED` published to `autolos.events.topic`.

### B. List Open Investigation Cases
```bash
curl -s "http://localhost:9963/api/v1/fraud/cases?status=INVESTIGATING" | jq
```

### C. Fetch Fraud Assessment by Application ID
```bash
curl -s "http://localhost:9963/api/v1/fraud/applications/APP-SMOKE-001" | jq
```

### D. Resolve a Fraud Case (`FALSE_POSITIVE` or `CONFIRMED_FRAUD`)
```bash
curl -s -X POST http://localhost:9963/api/v1/fraud/cases/<CASE_ID>/resolve \
  -H "Content-Type: application/json" \
  -H "X-User-Id: USR-FRAUD-01" \
  -d '{
    "resolution": "FALSE_POSITIVE",
    "analystNotes": "Verified upgraded factory trim package and co-applicant relationship.",
    "blacklistEntity": false
  }' | jq
```
Expected: `disposition: "FALSE_POSITIVE"`, `fundingBlocked: false`, `recommendedAction: "PROCEED"`, and `FRAUD_HOLD_CLEARED` published to `autolos.events.topic`.

### E. Trigger Velocity Ring Check
Re-run step **A** with `"applicationId": "APP-SMOKE-002"` while keeping the same `vin`, `primaryTaxId`, or `coApplicants[0].taxId`. Expected: velocity signals fire and push the score to `CRITICAL` / `AUTO_DECLINE`.

---

## 7. RabbitMQ Verification Checklist

1. Open `http://localhost:15672` $\rightarrow$ **Exchanges** $\rightarrow$ `autolos.events.topic`.
2. Verify bindings exist for the fraud queues:
   - `autolos.application.fraud-alert-raised` $\leftarrow$ `autolos.event.fraud_alert_raised`
   - `autolos.funding.fraud-alert-raised` $\leftarrow$ `autolos.event.fraud_alert_raised`
   - `autolos.application.fraud-hold-cleared` $\leftarrow$ `autolos.event.fraud_hold_cleared`
   - `autolos.application.fraud-confirmed` $\leftarrow$ `autolos.event.fraud_confirmed`
3. Check **Queues** to confirm active consumers (`>= 1`) and `Ready` / `Unacked` draining to `0`.

---

## 8. Troubleshooting

| Symptom | Likely Cause | Fix |
| :--- | :--- | :--- |
| **Port already in use** | Stray JVM process from an earlier run | Run `lsof -i :<port>` (macOS/Linux) and `kill -9 <PID>` |
| **Fraud hold never updates `application-service`** | Queue binding mismatch or listener down | Check `autolos.events.topic` bindings and `application-service` logs for `[FRAUD ALERT RECEIVED]` |
| **Velocity check not firing on repeat apps** | TTL expired or different `attributeHash` normalization | Inspect `autolos_fraud.velocity_fingerprints` in MongoDB (`recordedAt` has a 90-day TTL) |
| **Missing correlation ID in async logs** | Request bypassed `api-gateway` or `CorrelationIdFilter` | Pass the correlation header on inbound calls and verify `RabbitEventPublisher` sets it on AMQP properties |
| **401/403 from `api-gateway` (`:18053`)** | Mismatched `JWT_SECRET` or missing role (`FRAUD_ANALYST`) | Confirm `iam-service` and `api-gateway` share the exact same `JWT_SECRET` and inspect token `roles` claim |
