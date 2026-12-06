# Architecture overview

The specs (ARCHITECTURE.md, AD-01 to AD-26) are the design. This page says how the build realises it.

## Runtime

One Spring Boot 4.1 process on Java 21. Port 8080 serves the API under `/v1`. Port 8081 serves management only. A filter refuses API paths on 8081 and management paths on 8080. The service is stateless (Q105): state, the participant lock, the job lock and the e-mail outbox live in PostgreSQL. Two instances run in the stack against one store.

## Packages

| Package | Role |
|---|---|
| `domain` | Pure logic: check evaluation (`ContractCheck`), working-day expiry (`WorkingDayExpiry`), credentialId function (`CredentialIdFunction`, D119), address policy (`AddressPolicy`), text rules (`TextRules`), e-mail rendering (`EmailRenderer`). No framework code. |
| `web` | Controller, security (`SecurityConfig`), filters (correlation id, port separation, 405), problem bodies (`Problems`, `ProblemType`), request checks (`RequestGate`: 415, 413, 400 in D120 order; 406), OpenAPI at `/v1/openapi.yaml`. |
| `api` | Use cases: `OffboardingService` (lock, checks, changes, record), `Checks` (parallel checks), `Changes` (mark, suspend, revoke, disable accounts, Offboarded), `ForcedService` (four eyes), `RecordLog` (attempt record in the log). |
| `client` | Neighbour calls: `Tokens` (service tokens per scope, token exchange RFC 8693), `Neighbours` (Identity Provider, Catalogue, Onboarding, Users and Roles), `SimplHttpClientAdapter` (mTLS to agents), `Retrying` (1 s and 2 s waits). |
| `store` | JDBC access to the tables of [data-model.md](data-model.md). |
| `jobs` | Scheduled jobs with a database lock: expiry of forced requests, recovery of open attempts (AD-24), outbox relay to Kafka, retention purge (D123). |
| `config` | Properties (`OffboardingProperties`), clock (`AppClock`, test clock E117), startup checks. |

## Flow of one off-boarding

1. Token check (issuer, audience offboarding-be, zero clock skew D122, IATTR_M in realm or client roles).
2. Body checks, then a participant lock (TTL 120 s) and the start entry of the attempt.
3. Checks in parallel within 30 s: active contracts on each agent with a VALID credential (at most 20), and active resource descriptions for providers. A check that cannot be performed is NOT_POSSIBLE and stops the attempt (OB-R08).
4. Mark OFFBOARDING with read-back, suspend VALID credentials (AD-23), revoke all VALID and SUSPENDED credentials (a credential read as REVOKED is skipped, A25), disable the recorded Tier 1 accounts (M1), set OFFBOARDED. Whole call within 60 s, else INTERRUPTED.
5. End entry of the attempt, e-mail outbox entry, attempt record logged under `offboarding`.

## Outbound calls to agents

Apache HttpClient 5 behind `SimplHttpClientAdapter`, with the GA client certificate. Before each call: the host must end in an allowed suffix, resolve to an address outside the blocked ranges, and the DNS answer is pinned for the call. The server certificate's credentialId must be one of the participant's credentials (D119, AD-25). A Resilience4j count-based breaker per `tier2Fqdn` counts transport failures only (D126). No Authorization header is sent to agents (m4).

## E-mail

The attempt writes an outbox row in the same transaction as its end entry. The relay job publishes `EmailNotification` to topic `notifications` with a `correlationId` header (D127) and marks the row SENT. If Kafka is down, the row stays QUEUED and is sent later (at least once, C13).

## Stubs and test infrastructure

Keycloak 26.2 with token exchange. WireMock `stubs` with a small Java extension that keeps participant and credential state (E113, E116). WireMock `agents` behind an nginx TLS front (`agents-tls`) with one certificate per agent host from a test CA (`certgen`), standing in for EJBCA (E110). Kafka 4.0 stands in for the Notification Service topic (E105).
