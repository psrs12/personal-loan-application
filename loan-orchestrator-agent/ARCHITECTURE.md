# Loan Orchestrator Agent — Architecture Documentation

## Overview

The Loan Orchestrator Agent is the central coordinator for a personal loan application system. It manages the end-to-end loan lifecycle by routing requests through a pipeline of specialized agents via Kafka, persisting state in PostgreSQL, and maintaining a full audit trail.

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Channels (Web / Mobile)                       │
└──────────────────────────────┬──────────────────────────────────────┘
                               │
                    ┌──────────▼──────────┐
                    │  Conversational API  │
                    │      Agent          │
                    └──────────┬──────────┘
                               │
                    ┌──────────▼──────────┐
                    │   Orchestrator Agent │
                    │  (State, Routing,   │
                    │   Message Flow)      │
                    └──────────┬──────────┘
                               │
        ┌──────┬───────┬───────┼───────┬────────┬──────────┐
        ▼      ▼       ▼       ▼       ▼        ▼          ▼
     ┌─────┐┌─────┐┌──────┐┌──────┐┌───────┐┌────────┐┌────────────┐
     │ KYC ││Doc  ││Fraud ││Credit││Under- ││Pricing ││Notification│
     │Agent││Agent││Agent ││Score ││writing││& Offer ││& Engagement│
     └──┬──┘└──┬──┘└──┬───┘└──┬───┘└───┬───┘└───┬────┘└─────┬──────┘
        │      │      │       │        │        │            │
        └──────┴──────┴───────┼────────┴────────┴────────────┘
                              │
              ┌───────────────┼───────────────┐
              ▼               ▼               ▼
        ┌──────────┐   ┌──────────┐   ┌──────────────┐
        │ PostgreSQL│   │ MongoDB  │   │    Kafka     │
        │(Relational│   │(Documents│   │(Event Stream)│
        │  Data)    │   │  & Logs) │   │              │
        └──────────┘   └──────────┘   └──────────────┘

Cross-cutting: TLS + AES encryption | Audit Logs | RBAC | Regulatory Compliance
```

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 21 |
| Framework | Spring Boot 3.3 |
| Database | PostgreSQL (relational data) |
| Event Streaming | Apache Kafka (agent communication) |
| LLM Provider | AWS Bedrock (Claude 3 Sonnet) |
| Security | TLS (in-transit), AES (at-rest), PKCS12 keystores |
| Deployment | AWS |

---

## Project Structure

```
loan-orchestrator-agent/
├── pom.xml
└── src/main/
    ├── java/com/loanapp/orchestrator/
    │   ├── OrchestratorApplication.java
    │   ├── config/
    │   │   ├── KafkaConfig.java
    │   │   └── BedrockConfig.java
    │   ├── model/
    │   │   ├── ApplicationState.java
    │   │   ├── LoanApplication.java
    │   │   └── AuditLog.java
    │   ├── statemachine/
    │   │   └── StateTransitions.java
    │   ├── event/
    │   │   └── AgentEvent.java
    │   ├── service/
    │   │   ├── OrchestratorService.java
    │   │   ├── AgentResponseListener.java
    │   │   └── AuditService.java
    │   └── controller/
    │       └── OrchestratorController.java
    └── resources/
        ├── application.yml
        └── db/migration/V1__init_schema.sql
```

---

## Part 1: Project Setup — `pom.xml`

Maven project with Spring Boot 3.3 parent. Dependencies:

| Dependency | Purpose |
|-----------|---------|
| `spring-boot-starter-web` | REST API endpoints |
| `spring-boot-starter-data-jpa` | PostgreSQL ORM via Hibernate |
| `spring-boot-starter-validation` | Request body validation (`@NotBlank`, `@Positive`, etc.) |
| `spring-kafka` | Kafka producer/consumer for agent communication |
| `postgresql` | JDBC driver for PostgreSQL |
| `bedrockruntime` (AWS SDK 2.25.60) | AWS Bedrock client for LLM-powered agents |
| `jackson-databind` | JSON serialization/deserialization |
| `spring-boot-starter-actuator` | Health checks and monitoring endpoints |

Java version: 21 (required for record patterns and switch expressions).

---

## Part 2: Configuration — `application.yml`

### Server
- Port `8080` with TLS enabled via PKCS12 keystore
- Keystore password externalized as `${SSL_KEYSTORE_PASSWORD}`

### Database
- PostgreSQL connection via env vars: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`
- Hibernate `ddl-auto: validate` — schema managed by migration scripts, not auto-generated

### Kafka
- Bootstrap servers via `${KAFKA_BOOTSTRAP_SERVERS}` (default: `localhost:9092`)
- JSON serializer/deserializer for message values
- SSL/TLS enabled with separate trust store and key store
- Consumer group: `orchestrator-group`

### AWS Bedrock
- Region via `${AWS_REGION}` (default: `us-east-1`)
- Model ID via `${BEDROCK_MODEL_ID}` (default: `anthropic.claude-3-sonnet-20240229-v1:0`)

### Kafka Topics (14 total)

| Topic | Purpose |
|-------|---------|
| `loan.kyc.request` / `loan.kyc.response` | KYC agent communication |
| `loan.document.request` / `loan.document.response` | Document agent communication |
| `loan.fraud.request` / `loan.fraud.response` | Fraud agent communication |
| `loan.credit.request` / `loan.credit.response` | Credit score agent communication |
| `loan.underwriting.request` / `loan.underwriting.response` | Underwriting agent communication |
| `loan.pricing.request` / `loan.pricing.response` | Pricing & offer agent communication |
| `loan.notification.request` | Notification agent (one-way) |
| `loan.audit.events` | Audit event stream |

All secrets are externalized as environment variables — nothing hardcoded.

---

## Part 3: Models

### `ApplicationState` — Loan Lifecycle Enum

17 states representing the full loan application lifecycle:

```
INITIATED → KYC_PENDING → KYC_COMPLETED → DOCUMENT_PENDING → DOCUMENT_COMPLETED
→ FRAUD_CHECK_PENDING → FRAUD_CHECK_COMPLETED → CREDIT_CHECK_PENDING → CREDIT_CHECK_COMPLETED
→ UNDERWRITING_PENDING → UNDERWRITING_COMPLETED → PRICING_PENDING → OFFER_GENERATED
→ OFFER_ACCEPTED → DISBURSEMENT_PENDING → COMPLETED
```

Terminal/exit states: `OFFER_REJECTED`, `REJECTED`, `ERROR`

### `LoanApplication` — JPA Entity

Persisted to `loan_applications` table in PostgreSQL.

| Field | Type | Description |
|-------|------|-------------|
| `id` | `VARCHAR(36)` | UUID primary key, auto-generated via `@PrePersist` |
| `applicantId` | `VARCHAR(255)` | Reference to the applicant |
| `state` | `VARCHAR(50)` | Current `ApplicationState` (stored as string) |
| `requestedAmount` | `DOUBLE PRECISION` | Loan amount requested |
| `currency` | `VARCHAR(10)` | Currency code (e.g., USD) |
| `tenureMonths` | `INTEGER` | Loan tenure in months |
| `kycResult` | `TEXT` | JSON result from KYC agent |
| `fraudResult` | `TEXT` | JSON result from Fraud agent |
| `creditResult` | `TEXT` | JSON result from Credit agent |
| `underwritingResult` | `TEXT` | JSON result from Underwriting agent |
| `pricingResult` | `TEXT` | JSON result from Pricing agent |
| `errorReason` | `TEXT` | Error/rejection reason |
| `createdAt` | `TIMESTAMP WITH TIME ZONE` | Auto-set on creation |
| `updatedAt` | `TIMESTAMP WITH TIME ZONE` | Auto-set on every update |

Agent results are stored as TEXT (JSON strings) to keep the schema flexible as agent outputs evolve.

### `AuditLog` — JPA Entity

Persisted to `audit_logs` table. Every state transition is recorded.

| Field | Type | Description |
|-------|------|-------------|
| `id` | `VARCHAR(36)` | UUID primary key |
| `applicationId` | `VARCHAR(36)` | FK to loan application |
| `action` | `VARCHAR(100)` | Action name (e.g., `APPLICATION_INITIATED`, `AGENT_COMPLETED`) |
| `agent` | `VARCHAR(50)` | Which agent performed the action |
| `fromState` | `VARCHAR(50)` | Previous state |
| `toState` | `VARCHAR(50)` | New state |
| `payload` | `TEXT` | Event payload (JSON) |
| `performedBy` | `VARCHAR(100)` | Actor (e.g., `orchestrator`) |
| `timestamp` | `TIMESTAMP WITH TIME ZONE` | When it happened |

---

## Part 4: Event Model — `AgentEvent`

Java record used as the universal Kafka message format across all agents:

```java
public record AgentEvent(
    String applicationId,  // Which loan application
    String agent,          // Which agent (kyc, fraud, credit, etc.)
    String action,         // What action (PROCESS, STATUS_UPDATE, etc.)
    String status,         // SUCCESS, FAILURE, or PENDING
    String payload,        // JSON payload with agent-specific data
    Instant timestamp      // Auto-set to now if null
)
```

Every agent sends and receives this same structure, keeping the contract simple and consistent.

---

## Part 5: State Machine — `StateTransitions`

The routing brain of the orchestrator. Pure static utility class with three methods:

### `isValid(from, to)` — Transition Guard

Returns `true` only if the transition is allowed. Prevents illegal state jumps. The full transition map:

| From State | Allowed Transitions |
|-----------|-------------------|
| `INITIATED` | `KYC_PENDING`, `ERROR` |
| `KYC_PENDING` | `KYC_COMPLETED`, `REJECTED`, `ERROR` |
| `KYC_COMPLETED` | `DOCUMENT_PENDING`, `ERROR` |
| `DOCUMENT_PENDING` | `DOCUMENT_COMPLETED`, `ERROR` |
| `DOCUMENT_COMPLETED` | `FRAUD_CHECK_PENDING`, `ERROR` |
| `FRAUD_CHECK_PENDING` | `FRAUD_CHECK_COMPLETED`, `REJECTED`, `ERROR` |
| `FRAUD_CHECK_COMPLETED` | `CREDIT_CHECK_PENDING`, `ERROR` |
| `CREDIT_CHECK_PENDING` | `CREDIT_CHECK_COMPLETED`, `REJECTED`, `ERROR` |
| `CREDIT_CHECK_COMPLETED` | `UNDERWRITING_PENDING`, `ERROR` |
| `UNDERWRITING_PENDING` | `UNDERWRITING_COMPLETED`, `REJECTED`, `ERROR` |
| `UNDERWRITING_COMPLETED` | `PRICING_PENDING`, `ERROR` |
| `PRICING_PENDING` | `OFFER_GENERATED`, `ERROR` |
| `OFFER_GENERATED` | `OFFER_ACCEPTED`, `OFFER_REJECTED` |
| `OFFER_ACCEPTED` | `DISBURSEMENT_PENDING`, `ERROR` |
| `DISBURSEMENT_PENDING` | `COMPLETED`, `ERROR` |

Note: `REJECTED` is only reachable from KYC, Fraud, Credit, and Underwriting stages.

### `nextPendingState(current)` — Next Agent Routing

Given a completed state, returns the next `_PENDING` state:

| Current State | Next State |
|--------------|-----------|
| `INITIATED` | `KYC_PENDING` |
| `KYC_COMPLETED` | `DOCUMENT_PENDING` |
| `DOCUMENT_COMPLETED` | `FRAUD_CHECK_PENDING` |
| `FRAUD_CHECK_COMPLETED` | `CREDIT_CHECK_PENDING` |
| `CREDIT_CHECK_COMPLETED` | `UNDERWRITING_PENDING` |
| `UNDERWRITING_COMPLETED` | `PRICING_PENDING` |
| `OFFER_ACCEPTED` | `DISBURSEMENT_PENDING` |

Returns `null` for terminal states (pipeline complete).

### `agentForState(state)` — State-to-Agent Mapping

Maps a `_PENDING` state to the agent name used for Kafka topic routing:

| State | Agent |
|-------|-------|
| `KYC_PENDING` | `kyc` |
| `DOCUMENT_PENDING` | `document` |
| `FRAUD_CHECK_PENDING` | `fraud` |
| `CREDIT_CHECK_PENDING` | `credit` |
| `UNDERWRITING_PENDING` | `underwriting` |
| `PRICING_PENDING` | `pricing` |

---

## Part 6: Core Orchestration Service — `OrchestratorService`

The heart of the system. Manages the full lifecycle.

### `initiate(applicantId, amount, currency, tenureMonths)`
1. Creates a new `LoanApplication` with state `INITIATED`
2. Persists to PostgreSQL
3. Writes audit log
4. Calls `advanceToNextAgent()` to kick off the pipeline

### `handleAgentResponse(AgentEvent event)`
1. Loads the application from DB
2. If status is `FAILURE` → delegates to `handleFailure()`
3. Stores the agent's result in the appropriate field
4. Validates the state transition via `StateTransitions.isValid()`
5. Transitions to the completed state
6. Writes audit log
7. Sends notification event
8. Calls `advanceToNextAgent()` to continue the pipeline

### `advanceToNextAgent(LoanApplication app)`
1. Looks up the next pending state via `StateTransitions.nextPendingState()`
2. If `null` → pipeline is complete, logs and returns
3. Maps state to agent name via `StateTransitions.agentForState()`
4. Transitions application to the pending state
5. Writes audit log
6. Publishes `AgentEvent` to the agent's Kafka request topic

### `handleFailure(LoanApplication app, AgentEvent event)`
- Fraud, credit, or underwriting failures → state becomes `REJECTED`
- All other agent failures → state becomes `ERROR`
- Stores the error reason
- Writes audit log
- Sends notification

### `notifyProgress(LoanApplication app)`
Publishes a `STATUS_UPDATE` event to `loan.notification.request` on every state change so the user gets real-time updates.

---

## Part 7: Kafka Listeners — `AgentResponseListener`

One `@KafkaListener` method per agent response topic:

| Method | Topic |
|--------|-------|
| `onKycResponse()` | `loan.kyc.response` |
| `onDocumentResponse()` | `loan.document.response` |
| `onFraudResponse()` | `loan.fraud.response` |
| `onCreditResponse()` | `loan.credit.response` |
| `onUnderwritingResponse()` | `loan.underwriting.response` |
| `onPricingResponse()` | `loan.pricing.response` |

All methods funnel into a single `handle()` method that logs the event and delegates to `OrchestratorService.handleAgentResponse()`.

---

## Part 8: REST Controller — `OrchestratorController`

Base path: `/api/v1/applications`

### `POST /api/v1/applications` — Initiate Loan Application

Request body (validated):
```json
{
  "applicantId": "string (required)",
  "requestedAmount": 50000.00,
  "currency": "USD (required)",
  "tenureMonths": 36
}
```

Response: Full `LoanApplication` object with generated ID and initial state.

### `GET /api/v1/applications/{id}` — Check Application Status

Returns the current application state and all agent results collected so far. Returns `404` if not found.

---

## Part 9: Database Schema — `V1__init_schema.sql`

### `loan_applications` table
- Primary key: `id` (UUID as VARCHAR(36))
- Indexes on `applicant_id` and `state` for fast lookups

### `audit_logs` table
- Primary key: `id` (UUID as VARCHAR(36))
- Indexes on `application_id`, `timestamp`, and `agent` for audit queries

Schema is managed via migration scripts (Flyway-compatible naming). Hibernate is set to `validate` mode — it verifies the schema matches entities but never modifies it.

---

## End-to-End Flow

```
1. POST /api/v1/applications
     → OrchestratorService.initiate()
       → Persist LoanApplication (state: INITIATED)
       → Audit log: APPLICATION_INITIATED
       → advanceToNextAgent()
         → State → KYC_PENDING
         → Publish AgentEvent to loan.kyc.request

2. KYC Agent processes → publishes to loan.kyc.response
     → AgentResponseListener.onKycResponse()
       → handleAgentResponse()
         → Store KYC result
         → State → KYC_COMPLETED
         → Audit log: AGENT_COMPLETED
         → Notify: STATUS_UPDATE
         → advanceToNextAgent()
           → State → DOCUMENT_PENDING
           → Publish to loan.document.request

3. Document Agent → Fraud Agent → Credit Agent → Underwriting Agent → Pricing Agent
   (same pattern repeats for each)

4. Pricing Agent completes → State: OFFER_GENERATED
     → User accepts offer → State: OFFER_ACCEPTED
       → advanceToNextAgent() → DISBURSEMENT_PENDING → COMPLETED

   OR at any point:
     → Fraud/Credit/Underwriting failure → REJECTED
     → Other agent failure → ERROR
```

---

## Security

| Concern | Implementation |
|---------|---------------|
| In-transit encryption | TLS on server (PKCS12 keystore) + Kafka SSL |
| Secrets management | All credentials externalized as environment variables |
| Audit trail | Every state transition logged to PostgreSQL + Kafka |
| Access control | RBAC (to be implemented per agent) |
| Regulatory compliance | Full audit log with actor, action, timestamp, payload |

---

## Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `SSL_KEYSTORE_PASSWORD` | Server TLS keystore password | — |
| `DB_HOST` | PostgreSQL host | `localhost` |
| `DB_PORT` | PostgreSQL port | `5432` |
| `DB_NAME` | Database name | `loan_orchestrator` |
| `DB_USERNAME` | Database username | — |
| `DB_PASSWORD` | Database password | — |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker addresses | `localhost:9092` |
| `KAFKA_TRUSTSTORE_LOCATION` | Kafka SSL trust store path | — |
| `KAFKA_TRUSTSTORE_PASSWORD` | Kafka SSL trust store password | — |
| `KAFKA_KEYSTORE_LOCATION` | Kafka SSL key store path | — |
| `KAFKA_KEYSTORE_PASSWORD` | Kafka SSL key store password | — |
| `AWS_REGION` | AWS region for Bedrock | `us-east-1` |
| `BEDROCK_MODEL_ID` | Bedrock model identifier | `anthropic.claude-3-sonnet-20240229-v1:0` |
