# Running the backend services

Install Java 25 and make sure `JAVA_HOME` points to it (or `java` on `PATH`
uses Java 25). Before starting, copy each service's
`src/main/resources/application-local.txt` to `application-local.yml` in the
same directory and supply the appropriate MongoDB, RabbitMQ, and JWT
credentials. The `.txt` files are credential-free templates; the `.yml` files
are ignored by Git. Collateral and credit currently need no local settings.
Services use the `local` profile by default; select a different profile and
supply its configuration for non-local environments.

Local configuration under `src/main/resources` is included in built JARs, so
do not publish or share JARs built with credentials in these files.

Start the services from the repository root with:

```sh
bash run-services.sh
```

The script builds and starts each app containing a Spring Boot entry point,
and skips unfinished app scaffolds. Service logs share the terminal; press
Ctrl+C to stop all services. If one exits, the script stops the others.
Configure MongoDB and RabbitMQ in the local files for the services that use them.

## Test dealer markup and EPO clawback

These examples call the services directly: decision service on port 8084 and
funding service on port 8088. Start RabbitMQ and MongoDB, then start the
services as above. For local MongoDB, set the Spring Boot 4 connection
property before starting the services:

```sh
export SPRING_MONGODB_URI='mongodb://localhost:27017/AutoLOS'
bash run-services.sh
```

Use an isolated test database: the funding examples write loan records and
mark them satisfied. The seed endpoint saves by ID and can overwrite an
existing record.

### Dealer markup and reserve

Request a 2% markup for a platinum dealer on a 72-month loan:

```sh
curl -sS -X POST http://localhost:8084/api/v1/decisions/rate-refresh \
  -H 'Content-Type: application/json' \
  -d '{
    "dealerId": "DEALER-PLATINUM",
    "creditTier": "PRIME",
    "tenorMonths": 72,
    "totalFinanced": 30000,
    "dealerMarkupRate": 2.00
  }'
```

In the response, `dealerReserve.markupRate` should be `1.50` (the 72-month
cap), `dealerReserve.dealerSplitRatio` should be `0.80`, and
`contractApr` should be `8.24`. The response also includes the calculated
dealer reserve and lender-retained reserve.

For comparison, a restricted dealer cannot apply markup:

```sh
curl -sS -X POST http://localhost:8084/api/v1/decisions/rate-refresh \
  -H 'Content-Type: application/json' \
  -d '{
    "dealerId": "DEALER-RESTRICTED",
    "creditTier": "PRIME",
    "tenorMonths": 72,
    "totalFinanced": 30000,
    "dealerMarkupRate": 2.00
  }'
```

Expect `dealerReserve.markupRate` and
`dealerReserve.upfrontReserveDisbursement` to be zero.

### Early payoff on day 90 and day 91

Run these commands in the same shell. The seed payload explicitly enables
recourse because the seed endpoint accepts a loan document directly.

```sh
EPO_TEST_ID="curl-epo-$(date +%s)-$$"

curl -sS -X POST http://localhost:8088/api/v1/funding/loans/seed \
  -H 'Content-Type: application/json' \
  -d "{
    \"id\": \"${EPO_TEST_ID}-90\",
    \"applicationId\": \"${EPO_TEST_ID}-app-90\",
    \"dealerId\": \"DEALER-PLATINUM\",
    \"upfrontDealerReservePaid\": 500.00,
    \"fundedDate\": \"2026-01-01\",
    \"recourseActive\": true
  }"

curl -sS -X POST "http://localhost:8088/api/v1/funding/loans/${EPO_TEST_ID}-90/payoff" \
  -H 'Content-Type: application/json' \
  -d "{
    \"loanId\": \"${EPO_TEST_ID}-90\",
    \"payoffSource\": \"REFINANCE_EXTERNAL\",
    \"payoffDate\": \"2026-04-01\",
    \"payoffAmount\": 10000.00
  }"
```

The payoff response should show `daysActive: 90`,
`recourseTriggered: true`, and `clawbackAmountDue: 500.00`.

Use a separate loan to test day 91; a paid-off loan cannot be processed again:

```sh
curl -sS -X POST http://localhost:8088/api/v1/funding/loans/seed \
  -H 'Content-Type: application/json' \
  -d "{
    \"id\": \"${EPO_TEST_ID}-91\",
    \"applicationId\": \"${EPO_TEST_ID}-app-91\",
    \"dealerId\": \"DEALER-PLATINUM\",
    \"upfrontDealerReservePaid\": 500.00,
    \"fundedDate\": \"2026-01-01\",
    \"recourseActive\": true
  }"

curl -sS -X POST "http://localhost:8088/api/v1/funding/loans/${EPO_TEST_ID}-91/payoff" \
  -H 'Content-Type: application/json' \
  -d "{
    \"loanId\": \"${EPO_TEST_ID}-91\",
    \"payoffSource\": \"REFINANCE_EXTERNAL\",
    \"payoffDate\": \"2026-04-02\",
    \"payoffAmount\": 10000.00
  }"
```

Expect `daysActive: 91`, `recourseTriggered: false`, and
`clawbackAmountDue: 0`. The service records the assessed clawback but does
not perform a ledger debit; `ledgerTransactionId` remains null.

## Postman collection

Import [Auto-LOS.postman_collection.json](./Auto-LOS.postman_collection.json)
in Postman. It includes the mapped application, decision, credit, collateral,
document, and funding endpoints, with direct service URLs configured as
collection variables. Start the services and dependencies as described above.

Use an isolated test database and synthetic data. Create a draft first to
capture `applicationId` and `customerId`; Get application also captures a
funded `loanId` and contract document ID when present. Application actions
require the appropriate state, and decisions, documents, and funding may
arrive asynchronously. Accept and reject are alternative paths, not sequential
steps. Set `stipCode` to a stipulation on the application. The direct Evaluate
and Upload requests publish events; the upload request also requires selecting
a local file in Postman. Generate contract captures its document ID for
download.

For the standalone EPO examples, run each seed request before its matching
payoff request. Seeding generates a new ID; repeat the seed before repeating a
payoff. The collection includes response checks for the markup and EPO
boundary examples. Do not run all requests blindly: some mutate state, require
specific workflow states, or represent mutually exclusive paths.

### Approval and decline scenarios

Import [Auto-LOS-workflows.postman_collection.json](./Auto-LOS-workflows.postman_collection.json)
for separate decision scenarios. The synthetic credit simulator derives its
score from the tax ID: the earlier example `111-22-3333` produces a 551 score
and simulated bankruptcy, so it is declined. The standard example now uses
`111-22-0000`, which produces a 735 score.

| Scenario | Expected decision |
| --- | --- |
| Prime, near-prime, or joint applicants | Approved, with stipulations |
| Credit score below 600 or simulated bankruptcy | Declined |
| Excessive DTI, LTV, negative equity, or vehicle mileage | Declined |
| Deceased tax ID in the simulated compliance list | Declined |
| LTV above tier policy but within the hard limit | Counteroffer; accept and reject are separate examples |
| Borderline credit tier or DTI, elevated PTI, or high exposure | Manual review; approve and decline examples are separate |

Run **one folder at a time**: create the draft, submit it, then repeat
**Inspect decision** until the asynchronous decision has arrived. Its tests
check the decision, application status, score, and reason where applicable.
Continue with that folder's remaining requests in order. Approval initially
appears as `STIPULATIONS_PENDING`, not `DECIDED_APPROVED`, on the application:
the decision is available in `snapshot.decisionStatus`. After verifying the
stipulations, repeat **Wait for contract generated** before signing, and
repeat **Wait for funded** after requesting funding. The joint example needs
both signatures.

Creating a draft in any scenario replaces the shared `applicationId`; finish
or record the previous application ID before switching folders. These
scenarios create records and can sign and fund test loans, so use only an
isolated test environment. They exercise the application's simulated rules,
not actual credit decisions or payment processing.