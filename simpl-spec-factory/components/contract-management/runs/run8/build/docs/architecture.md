# Architecture

## Context

```
 connector (EDC) --X-Api-Key--> Contract Manager <--X-Api-Key-- Contract UI backend <--Bearer-- user (cm-writer, cm-reader)
                                  |  |  |  |  |
     VC Issuer, Signer, wallet <--+  |  |  |  +--> Kafka topic "notifications" (CloudEvents, email)
     counter-party Contract Manager <+  |  +-----> MinIO (contract clause documents)
     Consent Management, participant directory <+--> PostgreSQL contract_manager
```

The Contract UI backend owns only a presentation copy of offers (database `contract_ui`) and forwards decisions to the Contract Manager. Each service owns its database (MSV-02). They talk only through their published APIs (MACH-02).

## Layers per service

| Layer | Contract Manager package | Contract UI package |
|---|---|---|
| API (controllers, request parsing, views) | `manager.api` | `ui.api` |
| Services (flows, sagas, background tasks) | `manager.service` | `ui.service` |
| Domain (state rules, credential checks) | `manager.domain` | `ui.domain` |
| Store (JdbcClient repositories, Flyway) | `manager.store` | `ui.store` |
| Configuration | `manager.config` | `ui.config` |

`common` holds the cross-cutting web layer shared by both services.

## Request path

1. `CorrelationIdFilter`: takes or creates `X-Correlation-Id` (E7), puts it in the MDC and the response, adds `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.
2. `GateFilter`: one place for the D60 order: 401 (no or invalid credentials, or a credential of the wrong kind for the operation: API key for service operations, bearer token for user operations (D26); JWT checked for signature, issuer, audience and expiry with zero skew), 404 unknown path, 405 with `Allow`, 403 (role or key scope), 406, 415, 413, 400 for unknown, repeated, nameless or unreadable query parameters. The body stream is limited (2 MiB JSON, 10 MiB upload).
3. Controller: parses the body with `JsonBody` (unknown members refused, types, patterns, control characters, plain text, HTML allow list with jsoup), then 404 for unknown objects, then 409 for state conflicts.
4. Every error leaves through `ProblemWriter` as RFC 9457 `application/problem+json` with `urn:problem-type:simpl:...`, the correlation id and field errors. Store and dependency failures are 500 (D27).

## Establishment (D5 to D19, D38 to D47, D66)

* Provider: existence check registers an INITIATED record and notifies EXISTENCE_CHECK_COMPLETED; create moves it to CREATED and notifies OFFER_CREATED; `PUT /verifications` stores the Consumer's signed offer and validates it asynchronously (seven checks of D17 and D47); SUCCESS triggers Provider signing (issue, sign, wallet, `USAGE_CONTRACT_SIGNED`), retried 1 s, 2 s, 4 s; the record stays FINALIZING until `PATCH .../status FINALIZED` (D40).
* Consumer: `POST /contractOffers/{id}` first presents the offer to the UI backend, then stores the record; accept runs issue, sign, wallet, `/signed/{id}/true` with a 60 s decision marker (D42), reject calls `/signed/{id}/false` and terminates; `PUT /verifications` validates the Provider's usage contract, stores it in the wallet and confirms (FINALIZED, ACTIVE).
* REJECTED terminates the establishment, notifies NEGOTIATION_TERMINATED and, on the Provider side, publishes an email request on Kafka for the Consumer (D20). FAILED notifies VALIDATION_FAILED and allows a new submission.
* The establishment timeout job (D41) and the offer timeout job (D15) page with a keyset through every candidate, under a PostgreSQL advisory lock so one replica runs at a time.

## Outbox and resilience

Connector notifications, email requests, validation and Provider signing are rows in `background_task`, written in the same transaction as the state change. `TaskWorker` claims due rows with `FOR UPDATE SKIP LOCKED` and a lease, runs them on a bounded pool, retries after 1 s, 2 s and 4 s and gives up after the deadline. Outgoing calls go through `Neighbour`: connect timeout 2 s, read timeout 5 s, no redirects, one circuit breaker per neighbour and per request or background use (50% of 10 calls, only 5xx, timeouts and connection failures count). An open breaker answers 500 with "<neighbour> unavailable".

## Lifecycle (D7, D22, D43, D44, D65)

`LifecycleRules` holds the state table for the acting side and the counter-party side. An action is first sent to the counter-party (`POST /usageContracts/{id}/lifecycleMessages`, message id UUIDv5 so retries are idempotent) and applied locally only after it answered 2xx. Inbound messages are checked against the sender (403), the allowed side (403) and the state (409), and are idempotent on the message id.

## Observability

JSON log lines (own `JsonLogFormatter`: MDC and key-values as top-level fields, no duplicate keys), trace ids from Micrometer Tracing (Brave) propagated with `traceparent`, Prometheus metrics with HTTP server metrics per route plus `contract_validation_results_total`, `contract_connector_notifications_total` and `contract_email_notifications_total`, all registered at 0 at startup.
