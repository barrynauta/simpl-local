# Architecture

## Context

```
 connector (EDC adapter) --X-Api-Key--> Contract Manager <--Bearer (Keycloak)-- contract UI / users
                                          |   |   |   \--> Kafka topic "notifications" (e-mail, CloudEvents)
 Contract UI backend <--X-Api-Key---------+   |   \------> MinIO (contract clause documents)
     |  (offer presentation, D3)              \----------> PostgreSQL
     \--PATCH accept/reject--> Contract Manager
 Contract Manager --> VC Issuer, Signer Service, Wallet, Consent Management, Participant directory, counter-party Contract Manager (via connector)
```

Patterns used (architectural-patterns of the reuse catalogue): microservices, stateless services, asynchronous processing through a transactional outbox, event-driven notification (Kafka), least privilege per API key (D50), defence in depth (gate filter plus service checks).

## Modules

* **common**: everything both services share.
  * `GateFilter` runs before Spring MVC. Order: public route, unknown path (401 without credentials, else 404), undeclared method (401, else 405 with Allow, D63), credentials (401 missing or invalid, 403 wrong key or role, D28 and D50), 406 Accept, 415 Content-Type, 413 Content-Length, 400 unknown query parameter. It wraps the body in a size-limited stream.
  * `GlobalExceptionHandler` and `ProblemWriter` produce `application/problem+json` with type `urn:problem-type:simpl:<code>`, a fixed detail per type, a relative `instance`, `correlationId` and field `errors` (D27). Store errors, including `TransactionException`, answer 500 with "The data store is not available" (D27, D24). `JsonErrorReportValve` gives the same JSON for requests Tomcat rejects itself (bad encoded paths).
  * `Correlation`: keeps a valid `X-Correlation-Id` or makes one, creates or continues `traceparent`, puts both in the log context and on every outgoing call (Q7).
  * `Outbound`: RestClient on the JDK HTTP client (connect 2 s, read 5 s; the UI backend waits 30 s for the Contract Manager, see DEVIATIONS.md), one Resilience4j circuit breaker per neighbour (window 10, 50 %, only 5xx, timeouts and connection errors count).
  * `TokenVerifier`: Nimbus JWT decoder on the Keycloak JWKS, checks signature, expiry (no skew), issuer and audience; roles from `realm_access.roles`.
  * `HtmlPolicy` (jsoup allow list of D30), `Hashes` (SHA-256), `JsonBody` (strict JSON object parsing, field patterns, unknown fields refused).
* **contract-manager**
  * `domain`: `UsageContract`, `LifecycleRules` (D7 acting and receiving transitions), `AvailableActions` (D21), `CredentialChecks` (fixed check order D16, D17, D47), rejection reasons.
  * `store`: plain SQL with `JdbcClient`; optimistic `version` column; Flyway migration `V1__schema.sql`.
  * `service`: establishment (existence check, create, offer receipt, accept and reject with the D42 marker, status change, verification submit), signing, validation (asynchronous after commit), lifecycle (counter-party first, then local commit, idempotent messages by UUIDv5 messageId D43), queries with live consent (D23), documents (Tika type check, MinIO with versioning, D25), metrics registered at 0.
  * `jobs`: `TaskWorker` drains the outbox table every 250 ms with 8 workers (claim with `FOR UPDATE SKIP LOCKED`, 60 s lease, retries 1, 2, 4 s, oldest due first so every task gets a turn); `EstablishmentTimeoutJob` (D41, ShedLock lock at most 30 s, keyset pages of 100); `EmailPublisher` (Kafka, CloudEvents binary headers, D20).
* **contract-ui**: offer store, `ContractManagerClient`, `OfferService` (decision goes to the Contract Manager first, then the local copy), `OfferTimeoutJob` (D15, ShedLock, keyset pages of 50).

## Data

Contract Manager tables: `usage_contract` (one row per negotiation and side; unique `(contract_agreement_id, side)`), `lifecycle_message` (seen message ids), `task` (outbox), `contract_clause_document`, `shedlock`. Contract UI: `contract_offer`, `shedlock`.

## Reliability

* Post-commit work (connector notifications, validation, signing retries, e-mail) goes through the `task` table in the same transaction as the state change, so a crash never loses it.
* Scheduled jobs hold a ShedLock row for at most 30 s and page with a keyset cursor, so one replica works at a time and a failing record never blocks the rest.
* JDBC socket timeout 5 s and Hikari connection timeout 2 s: a hung or absent store answers 500 within seconds, not minutes.
* Graceful shutdown with a 30 s phase timeout.
* Backup: daily `pg_dump`, continuous WAL archive, MinIO versioning plus a data copy (`ops/`).

## Observability

Logs are JSON (logstash layout) with fields `correlationId`, `traceId`, `operation`, `status`, `problemType`, `contractNegotiationId`. Prometheus at `/actuator/prometheus` with `http_server_requests` per operation and the business counters `contract_validation_results`, `contract_connector_notifications`, `contract_email_notifications`, `contract_establishment_timeouts`, `contract_offer_timeouts`, all registered at 0.
