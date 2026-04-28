# Personal Loan Application Platform — Full Architecture

## System Overview

A microservices-based personal loan application platform with AI-powered agent orchestration. The system captures loan applications via conversational interfaces (web/mobile), then routes them through a pipeline of specialized agents for verification, assessment, and decisioning.

```
┌──────────────┐  ┌──────────────┐
│   Web App    │  │  Mobile App  │
└──────┬───────┘  └──────┬───────┘
       │    REST / WebSocket     │
       └──────────┬──────────────┘
                  ▼
       ┌─────────────────────┐
       │  Conversational API  │  :8081
       │       Agent          │
       └──────────┬──────────┘
                  │ HTTP
                  ▼
       ┌─────────────────────┐
       │  Orchestrator Agent  │  :8080
       │  (State Machine)     │
       └──────────┬──────────┘
                  │ Kafka
    ┌─────┬───────┼───────┬─────────┬──────────┐
    ▼     ▼       ▼       ▼         ▼          ▼
 ┌─────┐┌─────┐┌──────┐┌──────┐┌────────┐┌────────────┐
 │ KYC ││ Doc ││Fraud ││Credit││Under-  ││  Pricing   │
 │:8082││:8083││:8084 ││:8085 ││writing ││  & Offer   │
 └─────┘└─────┘└──────┘└──────┘│:8086   ││  :8087     │
                               └────────┘└────────────┘
                  │ Kafka
                  ▼
       ┌─────────────────────┐
       │   Notification &     │  :8088
       │   Engagement Agent   │
       └─────────────────────┘

    ┌──────────┐  ┌──────────┐  ┌───────┐  ┌───────┐
    │PostgreSQL│  │ MongoDB  │  │ Kafka │  │ Redis │
    │  :5432   │  │  :27017  │  │ :9092 │  │ :6379 │
    └──────────┘  └──────────┘  └───────┘  └───────┘
```

---

## Services

### 1. Conversational API Agent (`:8081`)

**Purpose**: Entry point for web and mobile clients. Captures loan application data through a guided chat flow.

**Tech**: Spring Boot + WebSocket + Redis + Bedrock

**Endpoints**:
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/chat/start?channel=WEB` | Start new chat session |
| POST | `/api/v1/chat/message` | Send message in session |
| WS | `/ws/chat` | WebSocket for real-time chat |

**Conversation Flow**:
```
GREETING → COLLECTING_NAME → COLLECTING_AMOUNT → COLLECTING_CURRENCY
→ COLLECTING_TENURE → COLLECTING_INCOME → COLLECTING_EMPLOYMENT
→ CONFIRMING → SUBMITTED
```

**Session State**: Stored in-memory (ConcurrentHashMap). Redis available for distributed sessions.

**Integration**: On confirmation, POSTs to Orchestrator's `/api/v1/applications`.

---

### 2. Orchestrator Agent (`:8080`)

**Purpose**: Central coordinator. Manages the loan lifecycle state machine, routes to agents via Kafka, maintains audit trail.

**Tech**: Spring Boot + JPA/PostgreSQL + Kafka + Bedrock

**Endpoints**:
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/applications` | Initiate loan application |
| GET | `/api/v1/applications/{id}` | Get application status |

**State Machine** (17 states):
```
INITIATED → KYC_PENDING → KYC_COMPLETED → DOCUMENT_PENDING → DOCUMENT_COMPLETED
→ FRAUD_CHECK_PENDING → FRAUD_CHECK_COMPLETED → CREDIT_CHECK_PENDING
→ CREDIT_CHECK_COMPLETED → UNDERWRITING_PENDING → UNDERWRITING_COMPLETED
→ PRICING_PENDING → OFFER_GENERATED → OFFER_ACCEPTED → DISBURSEMENT_PENDING → COMPLETED
```

**Exit States**: `REJECTED`, `OFFER_REJECTED`, `ERROR`

**Rejection Rules**:
- KYC, Fraud, Credit, Underwriting failures → `REJECTED`
- Other agent failures → `ERROR`

**Kafka Topics Managed** (14):
| Pattern | Topics |
|---------|--------|
| Request/Response pairs | `loan.{kyc,document,fraud,credit,underwriting,pricing}.{request,response}` |
| One-way | `loan.notification.request`, `loan.audit.events` |

**Audit**: Every state transition logged to `audit_logs` table + `loan.audit.events` Kafka topic.

---

### 3. KYC Agent (`:8082`)

**Purpose**: Identity verification — validates applicant identity, address, PEP status, and sanctions screening.

**Tech**: Spring Boot + Kafka

**Kafka**: Listens on `loan.kyc.request`, responds on `loan.kyc.response`

**Result Model**:
| Field | Type | Description |
|-------|------|-------------|
| `verified` | boolean | Overall verification status |
| `identityMatch` | boolean | ID document matches applicant |
| `addressVerified` | boolean | Address proof validated |
| `pepCheck` | boolean | Politically Exposed Person flag |
| `sanctionsCheck` | boolean | Sanctions list match |
| `riskLevel` | String | LOW, MEDIUM, HIGH |
| `remarks` | String | Verification notes |

**Integration Points**: Onfido, Jumio, Trulioo, or similar KYC providers.

---

### 4. Document Agent (`:8083`)

**Purpose**: Document upload, storage, OCR extraction, classification, and validation.

**Tech**: Spring Boot + Kafka + S3 + Textract

**Kafka**: Listens on `loan.document.request`, responds on `loan.document.response`

**Result Model**:
| Field | Type | Description |
|-------|------|-------------|
| `allDocumentsReceived` | boolean | All required docs present |
| `ocrCompleted` | boolean | OCR extraction done |
| `documents` | List | Per-document info (type, S3 key, validated, extracted data) |
| `remarks` | String | Processing notes |

**Document Types**: ID_PROOF, INCOME_PROOF, ADDRESS_PROOF

**Integration Points**: AWS S3 for storage, AWS Textract for OCR.

---

### 5. Fraud Agent (`:8084`)

**Purpose**: Fraud detection — device fingerprinting, IP risk analysis, behavioral scoring, velocity checks.

**Tech**: Spring Boot + Kafka + Bedrock

**Kafka**: Listens on `loan.fraud.request`, responds on `loan.fraud.response`

**Result Model**:
| Field | Type | Description |
|-------|------|-------------|
| `fraudScore` | double | 0.0 (clean) to 1.0 (fraud) |
| `flagged` | boolean | Manually flagged for review |
| `deviceTrusted` | boolean | Device fingerprint check |
| `ipRiskClean` | boolean | IP reputation check |
| `velocityCheckPassed` | boolean | Application velocity check |
| `riskCategory` | String | LOW, MEDIUM, HIGH, CRITICAL |
| `remarks` | String | Analysis notes |

**Threshold**: Score ≥ 0.7 or `flagged=true` → FAILURE (application rejected)

**Integration Points**: AWS Fraud Detector, Sift, or similar.

---

### 6. Credit Score Agent (`:8085`)

**Purpose**: Credit bureau pull, score calculation, debt-to-income analysis, eligibility determination.

**Tech**: Spring Boot + Kafka

**Kafka**: Listens on `loan.credit.request`, responds on `loan.credit.response`

**Result Model**:
| Field | Type | Description |
|-------|------|-------------|
| `creditScore` | int | 300-850 range |
| `bureau` | String | Experian, Equifax, TransUnion |
| `existingLoans` | int | Number of active loans |
| `totalOutstanding` | double | Total outstanding debt |
| `debtToIncomeRatio` | double | DTI ratio |
| `eligible` | boolean | Meets minimum criteria |
| `grade` | String | A, B, C, D, F |
| `remarks` | String | Assessment notes |

**Threshold**: Score < 600 or `eligible=false` → FAILURE (application rejected)

**Integration Points**: Experian, Equifax, TransUnion APIs.

---

### 7. Underwriting Agent (`:8086`)

**Purpose**: Loan decisioning — risk evaluation, eligibility assessment, approval/rejection with conditions.

**Tech**: Spring Boot + Kafka + Bedrock

**Kafka**: Listens on `loan.underwriting.request`, responds on `loan.underwriting.response`

**Result Model**:
| Field | Type | Description |
|-------|------|-------------|
| `decision` | String | APPROVED, REJECTED, MANUAL_REVIEW |
| `approvedAmount` | double | Amount approved |
| `maxEligibleAmount` | double | Maximum eligible amount |
| `riskTier` | String | PRIME, NEAR_PRIME, SUBPRIME |
| `debtServiceRatio` | double | Debt service coverage |
| `conditions` | String | Approval conditions |
| `remarks` | String | Decision rationale |

**Decision Logic**: Aggregates KYC, fraud, and credit results. Uses Bedrock for AI-assisted decisioning.

---

### 8. Pricing & Offer Agent (`:8087`)

**Purpose**: Interest rate calculation, EMI computation, offer generation with validity period.

**Tech**: Spring Boot + Kafka

**Kafka**: Listens on `loan.pricing.request`, responds on `loan.pricing.response`

**Result Model**:
| Field | Type | Description |
|-------|------|-------------|
| `interestRate` | double | Annual percentage rate |
| `monthlyEmi` | double | Equated monthly installment |
| `totalRepayment` | double | Total amount to be repaid |
| `totalInterest` | double | Total interest payable |
| `processingFee` | double | 1% of loan amount |
| `tenureMonths` | int | Loan tenure |
| `approvedAmount` | double | Approved loan amount |
| `offerValidUntil` | String | ISO date (7 days from generation) |
| `remarks` | String | Offer notes |

**EMI Formula**: `EMI = P × r × (1+r)^n / ((1+r)^n - 1)` where P=principal, r=monthly rate, n=months.

---

### 9. Notification & Engagement Agent (`:8088`)

**Purpose**: Multi-channel notifications — email, SMS, push notifications for every status change.

**Tech**: Spring Boot + Kafka + SES + SNS

**Kafka**: Listens on `loan.notification.request` (one-way, no response)

**Status Messages**:
| Status | Message |
|--------|---------|
| `KYC_PENDING` | Your identity verification is in progress. |
| `DOCUMENT_COMPLETED` | Document verification completed. |
| `FRAUD_CHECK_COMPLETED` | Security checks passed. |
| `OFFER_GENERATED` | Great news! Your loan offer is ready. |
| `COMPLETED` | Your loan has been disbursed. Thank you! |
| `REJECTED` | Your application could not be approved at this time. |

**Channels**: Email (AWS SES), SMS (AWS SNS), Push (Firebase/APNs).

---

## Data Layer

### PostgreSQL (`:5432`)
- **Database**: `loan_orchestrator`
- **Tables**: `loan_applications`, `audit_logs`
- **Used by**: Orchestrator Agent
- **Purpose**: Relational data — application state, agent results, audit trail

### MongoDB (`:27017`)
- **Purpose**: Document storage — OCR results, unstructured agent data, conversation logs
- **Used by**: Document Agent, Conversational Agent (future)

### Redis (`:6379`)
- **Purpose**: Session cache for conversational agent
- **Used by**: Conversational Agent

### Kafka (`:9092`)
- **Purpose**: Event streaming — async agent communication, event sourcing
- **Topics**: 14 (see Orchestrator section)
- **Used by**: All agents

---

## Security & Compliance

| Concern | Implementation |
|---------|---------------|
| In-transit encryption | TLS on all HTTP endpoints (PKCS12 keystore) |
| Kafka encryption | SSL protocol with trust/key stores |
| At-rest encryption | AES-256 (configured at infrastructure level) |
| Secrets management | Environment variables, no hardcoded credentials |
| Audit trail | Every state transition → `audit_logs` table + `loan.audit.events` Kafka topic |
| Access control | RBAC per service (to be implemented with Spring Security) |
| Regulatory compliance | Full audit log with actor, action, timestamp, payload |
| Data encryption | PostgreSQL TDE, S3 SSE, MongoDB encryption at rest |

---

## Environment Variables

| Variable | Used By | Default |
|----------|---------|---------|
| `DB_HOST` | Orchestrator | `localhost` |
| `DB_PORT` | Orchestrator | `5432` |
| `DB_NAME` | Orchestrator | `loan_orchestrator` |
| `DB_USERNAME` | Orchestrator | — |
| `DB_PASSWORD` | Orchestrator | — |
| `KAFKA_BOOTSTRAP_SERVERS` | All agents | `localhost:9092` |
| `AWS_REGION` | All agents | `us-east-1` |
| `BEDROCK_MODEL_ID` | Conversational, KYC, Fraud, Underwriting | `anthropic.claude-3-sonnet-20240229-v1:0` |
| `REDIS_HOST` | Conversational | `localhost` |
| `ORCHESTRATOR_URL` | Conversational | `https://localhost:8080` |
| `DOCUMENT_BUCKET` | Document | `loan-documents` |
| `SES_FROM_EMAIL` | Notification | `noreply@example.com` |
| `SSL_KEYSTORE_PASSWORD` | Orchestrator | — |

---

## Running Locally

```bash
# Start everything
docker-compose up -d

# Check service health
docker-compose ps

# Start a loan application
curl -X POST http://localhost:8081/api/v1/chat/start?channel=WEB

# Send messages
curl -X POST http://localhost:8081/api/v1/chat/message \
  -H "Content-Type: application/json" \
  -d '{"sessionId": "<session-id>", "message": "<name>"}'

# Check application status
curl http://localhost:8080/api/v1/applications/<app-id>

# View logs
docker-compose logs -f orchestrator
docker-compose logs -f kyc fraud credit

# Stop everything
docker-compose down
```

---

## Port Map

| Port | Service |
|------|---------|
| 5432 | PostgreSQL |
| 6379 | Redis |
| 9092 | Kafka |
| 27017 | MongoDB |
| 8080 | Orchestrator Agent |
| 8081 | Conversational Agent |
| 8082 | KYC Agent |
| 8083 | Document Agent |
| 8084 | Fraud Agent |
| 8085 | Credit Score Agent |
| 8086 | Underwriting Agent |
| 8087 | Pricing & Offer Agent |
| 8088 | Notification Agent |
