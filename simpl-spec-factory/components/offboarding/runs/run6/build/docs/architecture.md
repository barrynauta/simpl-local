# Architecture

This page describes the Offboarding component as built. The decided design is in `input/specs/architecture/ARCHITECTURE.md` and its ADRs; decision ids (AD-, D, E, M, C) point there and to `input/decisions/decisions.md`.

## Components

```mermaid
flowchart LR
  UI[offboarding-fe<br>Angular micro-frontend] -->|Bearer user token| BE[offboarding-be]
  UI -->|login, PKCE| KC[Keycloak realm simpl]
  BE -->|JWKS, client credentials, token exchange| KC
  BE -->|service token or exchanged token| IDP[Identity Provider Tier 1]
  BE -->|service token| CAT[Catalogue]
  BE -->|service token| ONB[Onboarding]
  BE -->|service token + X-Simpl-Operator-Id| UR[Users and Roles]
  BE -->|mTLS, GA credential, no token| AG[Contract Manager on each participant agent]
  BE -->|JdbcClient| PG[(PostgreSQL 16)]
  BE -->|outbox relay| K[(Kafka topic notifications)]
  K --> NS[Notification Service]
```

| Part | Code |
|---|---|
| HTTP entry, filters | `web/CorrelationFilter`, `config/SecurityConfig`, `web/ApiGateFilter`, `web/OffboardingController`, `web/ApiExceptionHandler`, `web/ProblemWriter`, `web/CallLog` |
| Flow | `service/OffboardingService` (normal and forced attempt, recovery), `service/ForcedRequestService`, `service/CheckRunner` |
| Domain rules | `domain/CheckEvaluator`, `domain/WorkingDays`, `domain/EmailRenderer`, `domain/CredentialIdFunction`, `domain/DomainClock`, `domain/Model` |
| Outbound calls | `client/HttpCaller` (time limits and retries), `client/Neighbours` (I3 to I8, I13, I14), `client/AgentChecker` (I10), `client/AddressGuard`, `client/CircuitBreakers`, `client/TokenProvider` |
| Store | `store/Store` (JdbcClient), schema `db/changelog/001-schema.sql` |
| Jobs | `jobs/Jobs` (expiry, recovery, outbox relay, retention, each under a ShedLock database lock) |
| Logs | `service/AttemptLog`, `web/CallLog`, `log4j2-offboarding-template.json` |

All code paths above are under `offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/`.

## Request flow

Every call to `/v1` passes these steps in this order:

1. `CorrelationFilter` takes or creates the correlation id and the W3C trace context.
2. Spring Security validates the bearer token (signature from the realm JWKS, issuer, audience `offboarding-be`, expiry with zero clock skew). No or bad token: 401. No role `IATTR_M` (realm role or client role of `offboarding-be`): 403.
3. `ApiGateFilter` checks the path (404), the method (405 with `Allow`), `Accept` (406), `Content-Type` (415), size up to 16 KiB (413), then path ids, query and body (400).
4. `OffboardingController` calls the service. Errors become `application/problem+json` through `ApiExceptionHandler`.
5. `CallLog` writes one line per call (`call` or `call.refused`).

Details are in [api-notes.md](api-notes.md).

## Check run

`CheckRunner` starts every applicable check at the same time (OFFB-5 to OFFB-8, D152):

- ACTIVE_CONTRACTS: one call per agent whose latest credential is VALID, at most `OFFBOARDING_MAX_AGENTS` (20) in parallel, to `GET /v1/activeContractSummary` on the agent (I10).
- ACTIVE_RESOURCE_DESCRIPTIONS: only for a provider, one call to the Catalogue (I8).

The checks end at `OFFBOARDING_CHECKS_DEADLINE` (30 s). A check without a valid answer by then is NOT_POSSIBLE. `CheckEvaluator` then decides: any FAILED or NOT_POSSIBLE stops the attempt (result STOPPED). A forced request is offered only when the stop came from NOT_POSSIBLE alone.

## Attempt sequence

```mermaid
sequenceDiagram
  participant Op as GA operator
  participant BE as offboarding-be
  participant DB as PostgreSQL
  participant IDP as Identity Provider
  participant X as Agents and Catalogue
  participant UR as Onboarding, Users and Roles
  Op->>BE: POST /v1/participants/{id}/offboardings {reason}
  BE->>IDP: getParticipant (404 unknown, 503 unreadable)
  BE->>BE: state rules (409 invalidState)
  BE->>DB: take participant_lock (409 resourceInUse when held)
  BE->>X: checks in parallel
  BE->>DB: insert attempt_start
  alt a check failed or was not possible
    BE->>DB: insert attempt_end STOPPED
  else all passed
    BE->>IDP: PUT status OFFBOARDING (the mark; read back on a failed answer)
    BE->>IDP: suspend VALID credentials, then revoke each not yet revoked
    BE->>UR: read Tier 1 user ids, disable each account
    BE->>DB: probe the store
    BE->>IDP: PUT status OFFBOARDED (read back on a failed answer)
    BE->>DB: insert attempt_end + outbox row
  end
  BE->>DB: release lock
  BE-->>Op: 201 Offboarding
```

Rules that shape the sequence:

- Before the mark, a failure answers 503 and nothing has changed (M5).
- After the mark, every error ends the attempt INTERRUPTED (C9). The participant stays OFFBOARDING, and a GA operator can repeat the off-boarding. A repeat does not run the checks again.
- OFFBOARDED is set only after a probe shows the store can take the end entry and the outbox row (C9).
- When the store is lost while the end entry is written, the call answers 503 and the recovery job writes the record later (A38).
- A unique index allows at most one COMPLETED or FORCED end entry per participant.
- A forced attempt starts from a CONFIRMED forced request (AD-20, OFFB-26). The confirming operator must differ from the requester (409 sameOperator). The checks run again; contract and resource description findings still stop it.

## Jobs

Each job runs on a fixed delay and holds a ShedLock row in table `shedlock`, so only one instance runs it at a time. Each counts runs, items and failures in metrics (see [operations.md](operations.md)).

| Job | Interval | What it does |
|---|---|---|
| expiry | `OFFBOARDING_EXPIRY_JOB_INTERVAL` (PT1M) | Sets PENDING forced requests past `expires_at` to EXPIRED. Expiry is after `OFFBOARDING_FORCED_REQUEST_EXPIRY_WORKING_DAYS` (3) working days in `OFFBOARDING_TIME_ZONE`, or after the fixed period `OFFBOARDING_FORCED_REQUEST_EXPIRY` when set. |
| recovery | `OFFBOARDING_RECOVERY_JOB_INTERVAL` (PT1M) | Finds up to 20 attempts with a start entry, no end entry and `lock_expires_at` in the past, and closes each one (AD-24, `OffboardingService.recover`). The end entry carries `recovered` true. |
| outbox relay | `OFFBOARDING_OUTBOX_RELAY_INTERVAL` (PT5S) | Claims up to 50 QUEUED outbox rows, publishes each as `EmailNotification` (`channel`, `to`, `subject`, `message`) to topic `OFFBOARDING_KAFKA_TOPIC` with key = participant id and headers `eventId`, `offboardingId`, `correlationId`, `traceparent`. Marks the row SENT on acknowledgement (acks all). If Kafka is down the row stays QUEUED and is sent on a later run. |
| retention | `OFFBOARDING_RETENTION_JOB_INTERVAL` (PT1H) | Connects as `offboarding_retention` and calls `purge_attempts(now - OFFBOARDING_AUDIT_RETENTION)`. Logs the count. Skipped when no retention user is set. |

## mTLS calls to the agents

`AgentChecker` calls the Contract Manager of each agent over Tier 2 (AD-25, D119, D135):

1. `AddressGuard` checks that `tier2Fqdn` is a host name under an allowed suffix (`OFFBOARDING_ALLOWED_AGENT_SUFFIXES`) and that no resolved address is in `OFFBOARDING_BLOCKED_ADDRESS_RANGES` or `OFFBOARDING_OWN_ADDRESS_RANGES`.
2. `CircuitBreakers` skips an agent whose breaker is open (5 failures in a row open it for 60 s).
3. The call uses the governance authority's client certificate (`OFFBOARDING_TLS_CLIENT_CERT`, `OFFBOARDING_TLS_CLIENT_KEY`) and trusts `OFFBOARDING_TLS_CA`. No `Authorization` header is sent.
4. The server certificate must match a credential of the participant (`CredentialIdFunction` derives the credential id from the certificate).
5. Anything other than 200 with a valid body makes the check NOT_POSSIBLE for that agent.

## Tokens

`TokenProvider` uses the Spring Security OAuth2 client against `OFFBOARDING_TOKEN_URI`:

- Service token: client credentials of `offboarding-be`, scopes `participant:read`, `participant:offboard`, `resourceDescription:read`, `user:disable`, `tier1Users:read`. Used for the Identity Provider reads and status changes, the Catalogue, Onboarding and Users and Roles.
- Exchanged token: the operator's token exchanged (RFC 8693) for audience `OFFBOARDING_IDP_AUDIENCE` (`identity-provider`), with the operator as subject. Used for the credential list, suspension and revocation (I5, I6), so the Identity Provider sees who acted.
- Users and Roles gets the operator id in header `X-Simpl-Operator-Id` for its audit trail only (A27).

## Outbound time limits

`HttpCaller` gives each call `OFFBOARDING_CALL_TIMEOUT` (10 s) and retries twice after `OFFBOARDING_RETRY_WAITS` (1 s, 2 s) on a timeout, a connection failure, 502, 503 or 504. It never starts a call after the attempt deadline `OFFBOARDING_CALL_DEADLINE` (60 s).

## UI

`offboarding-fe` is an Angular 21 micro-frontend (module federation remote) with eUI. It logs in through Keycloak (client `offboarding-ui`, PKCE) and reads `/config.json` at start. Screens: participant list (SC1), participant detail (SC2), off-boarding dialog (D1) and forced off-boarding dialog (D2). It reads participants from the Identity Provider and calls the backend on `/v1`.
