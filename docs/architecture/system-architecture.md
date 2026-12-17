```mermaid
flowchart TB
%% Clients
  subgraph Clients["Clients & Portals"]
    Dealer["Dealer Portal<br/>(DEALER_SALES / DEALER_FI)"]
    Ops["Internal Workbench<br/>(UNDERWRITER / SENIOR_UW /<br/>FUNDER_OPS / FRAUD_ANALYST)"]
    Borrower["Borrower E-Sign<br/>(Magic Link / Scoped JWT)"]
  end

%% Edge Layer
  subgraph Edge["Edge Layer"]
    GW["api-gateway :18053<br/>JWT Validation, Header Stripping<br/>& Role Routing"]
  end

  Clients --> GW

%% Domain Microservices
  subgraph Platform["Platform & Governance"]
    IAM["iam-service :8090<br/>Auth, Sessions, RBAC, Magic Links"]
    DLR["dealer-service :18073<br/>Governance, Rooftops & Clawbacks"]
  end

  subgraph Origination["Origination Domain"]
    APP["application-service :18083<br/>Deal Lifecycle & Stipulations"]
    CUST["customer-service :18132<br/>Profiles & Identity"]
    CRED["credit-service :18086<br/>Bureau Pulls & Scoring"]
    COLL["collateral-service :18085<br/>VIN Decode & Valuation"]
    INC["income-service :18355<br/>Paystub & Variance Checks"]
    FRAUD["fraud-detection-service :9963<br/>Powerbooking, Velocity & Rings"]
  end

  subgraph Underwriting["Underwriting & Closing"]
    DEC["decision-service :18084<br/>Credit Policy & Auto-Approval"]
    DOC["document-service :18087<br/>Uploads, MinIO & Adverse Action"]
  end

  subgraph PostClosing["Post-Closing"]
    FUND["funding-service :18088<br/>Disbursement & Title SLA"]
    SERV["servicing-service :18199<br/>Schedules, EMIs & Amortization"]
  end

%% Gateway Routing
  GW --> IAM
  GW --> DLR
  GW --> APP
  GW --> CUST
  GW --> CRED
  GW --> COLL
  GW --> INC
  GW --> FRAUD
  GW --> DEC
  GW --> DOC
  GW --> FUND
  GW --> SERV

%% Key Synchronous Calls
  DEC -. "REST /evaluate" .-> FRAUD

%% Messaging Infrastructure
  subgraph Broker["Event Bus (RabbitMQ)"]
    RMQ(("autolos.events.topic<br/>Topic Exchange"))
  end

%% Async Publishing / Subscribing
  DLR <--> RMQ
  APP <--> RMQ
  CUST <--> RMQ
  INC <--> RMQ
  FRAUD <--> RMQ
  DEC <--> RMQ
  DOC <--> RMQ
  FUND <--> RMQ
  SERV <--> RMQ

%% Persistence & Storage
  subgraph Data["Data Layer (Database-per-Service)"]
    MONGO[("MongoDB<br/>12 Isolated Databases<br/>(autolos_iam, autolos_fraud, ...)")]
    MINIO[("MinIO / Object Store<br/>Documents & Contracts")]
  end

  Platform --> MONGO
  Origination --> MONGO
  Underwriting --> MONGO
  PostClosing --> MONGO
  DOC --> MINIO

```
