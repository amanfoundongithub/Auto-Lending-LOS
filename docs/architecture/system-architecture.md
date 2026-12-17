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
        GW["api-gateway :8080<br/>JWT Validation, Header Stripping<br/>& Role Routing"]
    end

    Clients --> GW

    %% Domain Microservices
    subgraph Platform["Platform & Security"]
        IAM["iam-service :8090<br/>Auth, Sessions, RBAC, Magic Links"]
    end

    subgraph Origination["Origination Domain"]
        APP["application-service<br/>Deal Lifecycle & Stipulations"]
        CUST["customer-service<br/>Profiles & Identity"]
        CRED["credit-service<br/>Bureau Pulls & Scoring"]
        COLL["collateral-service<br/>VIN Decode & Valuation"]
        INC["income-service :8089<br/>Paystub & Variance Checks"]
        FRAUD["fraud-detection-service :8091<br/>Powerbooking, Velocity & Rings"]
    end

    subgraph Underwriting["Underwriting & Closing"]
        DEC["decision-service<br/>Credit Policy & Auto-Approval"]
        DOC["document-service<br/>Uploads, MinIO & Adverse Action"]
        CONT["contract-service<br/>Generation & E-Sign"]
    end

    subgraph PostClosing["Post-Closing"]
        FUND["funding-service<br/>Disbursement & Title SLA"]
        SERV["servicing-service<br/>Schedules, EMIs & Amortization"]
    end

    %% Gateway Routing
    GW --> IAM
    GW --> APP
    GW --> CUST
    GW --> CRED
    GW --> COLL
    GW --> INC
    GW --> FRAUD
    GW --> DEC
    GW --> DOC
    GW --> CONT
    GW --> FUND
    GW --> SERV

    %% Key Synchronous Calls
    DEC -. "REST /evaluate" .-> FRAUD

    %% Messaging Infrastructure
    subgraph Broker["Event Bus (RabbitMQ)"]
        RMQ(("autolos.events.topic<br/>Topic Exchange"))
    end

    %% Async Publishing / Subscribing
    APP <--> RMQ
    CUST <--> RMQ
    INC <--> RMQ
    FRAUD <--> RMQ
    DEC <--> RMQ
    DOC <--> RMQ
    CONT <--> RMQ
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
    CONT --> MINIO

```
