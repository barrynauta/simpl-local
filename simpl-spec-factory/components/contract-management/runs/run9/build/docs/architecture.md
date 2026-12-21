# Architecture overview

## Building blocks

```
 connector (API key) ──┐                         ┌── VC issuer, signer, wallet, consent, participant directory (stubs)
 UI backend (API key) ─┼─> Contract Manager ─────┼── counter-party Contract Manager (lifecycle messages, own key, D65)
 users (Keycloak JWT) ─┘     │      │     │      ├── connector notifications (outbox)
                             │      │     │      └── UI backend (offer receipt)
                        Postgres  MinIO  Kafka (email notification, CloudEvents, D20/D51)

 users (Keycloak JWT) ───> UI backend ──> Contract Manager (accept / reject, D14)
                               │
                           Postgres
```

One Contract Manager holds both sides of a negotiation when the Provider and the Consumer use the same
instance (D2): every record has a `side`.

## Request path

Every request passes three filters from `common` before a controller runs:

1. `CorrelationIdFilter`: takes a valid `X-Correlation-Id` or makes one, puts it in the MDC and the answer.
2. `HealthForwardFilter`: `/health` and `{base}/health` to the actuator health endpoint, without details.
3. `GateFilter`: the checks of D60/D63 in their order, from one route table per service: 401 credentials,
   403 role or key scope (D26, D50), 404 unknown path, 405 with `Allow`, 406 `Accept`, 415 `Content-Type`,
   413 size. Then the controller does 400 (field checks with every invalid field named), 404 object, 409 state.

Every failure becomes `application/problem+json` with `urn:problem-type:simpl:<slug>` (D27). A store or
dependency failure is 500 with a fixed sentence; nothing internal reaches the caller.

## Contract Manager internals

| Package | Content |
|---|---|
| `domain` | `UsageContract` (aggregate root), `LifecycleRules` (D7 transitions for acting and receiving side), `CredentialChecks` (D17 checks 1 to 4), `AvailableActions` (D21) |
| `store` | `UsageContractStore`, `TaskStore` (outbox), `MessageStore` (inbound message dedupe), `DocumentStore`; JdbcClient, optimistic version column, Flyway `V1__usage_contract.sql` |
| `service` | `EstablishmentService`, `DecisionService`, `VerificationService`, `ProviderSigningService`, `LifecycleService`, `DocumentService`, `EmailNotifier`, `TaskWorker`, `EstablishmentTimeoutJob` |
| `web` | Controllers per resource, `Views` for the answers, `Paging`, `BodyRules` |

Patterns (named from the Simpl-Open architectural patterns): transactional outbox for connector
notifications, validation runs and email (`task` table, claimed with `FOR UPDATE SKIP LOCKED`); saga for the
accept and lifecycle flows (counter-party first, then the local change); retries after 1 s, 2 s and 4 s;
two Resilience4j circuit breakers per neighbour (request and background, 50 % over 10 calls, D62/D64);
ShedLock for the timeout jobs (one replica at a time, Q5); stateless services (Q5).

## Establishment flow (main path)

1. Connector: existence check (D11) creates an INITIATED Provider record, then `create` (D12, D38) makes it CREATED.
2. Connector on the Consumer side: offer receipt; the UI backend stores the presentation first.
3. Consumer user accepts through the UI backend; the Contract Manager issues and signs the VC, stores it in the
   wallet and calls the connector `/signed/{id}/true` (D14).
4. Provider: `PUT /verifications` with the Consumer's signed VC; the task worker runs D17 (data, trust,
   signature, existing contract), then signs automatically (D66 guard) and sends the signed usage contract.
5. Consumer: `PUT /verifications` with the Provider's VC; SUCCESS stores it and gives FINALIZED and ACTIVE.
6. Provider: `PATCH .../status FINALIZED` from the Consumer's confirmation (D40) gives FINALIZED and ACTIVE.

Timeouts: the UI backend terminates CREATED offers after OFFER_TIMEOUT (D15); the Contract Manager
terminates Provider records and Consumer records in FINALIZING after ESTABLISHMENT_TIMEOUT (D47).

## Data

Postgres, one database and user per service. MinIO for contract clause documents (bucket versioning on).
Kafka only for the outgoing email notification (no consumer in this component).

## Observability

ECS JSON logs on stdout with the correlation id, trace id and span id; Prometheus metrics at
`/actuator/prometheus` with the custom counters registered at 0; W3C trace context on incoming requests and
outgoing neighbour calls (OpenTelemetry through Micrometer, export off unless configured).
