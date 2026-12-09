# Architecture

The Offboarding service (`offboarding-be`) is one Spring Boot process with PostgreSQL as its only state. It runs next to the Identity Provider of the governance authority (GA) agent. In this build the neighbours run as WireMock stubs (D102, E102) and only the Offboarding service is built.

## Components

| Component | Package or place | Job |
|---|---|---|
| API front controller | `web/ApiGate` | One servlet filter. Judges every request in the order of D153, then calls the operation. Writes problem+json. |
| Token validation | `support/TokenValidator` | Validates the bearer token (signature, issuer, audience, expiry with zero skew) and finds the role IATTR_M. |
| Off-boarding flow | `service/OffboardingService` | Lock, checks, start entry, Offboarding mark, suspension, revocation, Tier 1 accounts, OFFBOARDED, end entry. |
| Checks | `service/CheckRunner`, `domain/CheckRules` | Runs every applicable check in parallel and turns answers into check outcomes. |
| Forced requests | `service/ForcedRequests` | Four-eyes forced off-boarding: create, list, confirm, cancel. |
| Attempt reads | `service/AttemptQueries`, `AttemptJson` | Reads an attempt back in the shape of the OpenAPI. |
| Clients | `clients/*` | Identity Provider, Catalogue, Onboarding, Users and Roles (HTTP, retries, token exchange) and participant agents (mutual TLS, address policy, per-agent circuit breaker). |
| Store | `store/Store` | JDBC access to PostgreSQL. Attempt entries are insert-only. |
| Jobs | `jobs/Jobs` | Expiry, recovery, outbox relay, retention. Each runs under a database lock. |
| Management | `ops/ManagementServer` | JDK HttpServer on 8081: health, metrics, test clock. |

The stack around it (docker-compose project `offb-factory-run5`): `postgres`, `keycloak` (realms `simpl` and `other`), `kafka` (one KRaft broker), `stubs` (WireMock), `agents` and `agents-tls` (WireMock behind nginx with TLS and client certificates), `certgen` (test CA), `backend`, `backend-short`, `backend-storedown` (profile), and the UI.

## Component diagram

```mermaid
flowchart LR
  subgraph Callers
    UI[Participant list UI]
    OP[GA operator token]
  end
  subgraph Offboarding["Offboarding service (offboarding-be)"]
    GATE[ApiGate: order of checks D153]
    TV[TokenValidator]
    SVC[OffboardingService]
    FR[ForcedRequests]
    CR[CheckRunner]
    CL[Clients and AgentClient]
    ST[Store]
    JOBS[Jobs: expiry, recovery, relay, retention]
    MGMT[ManagementServer :8081]
  end
  DB[(PostgreSQL)]
  KC[Keycloak]
  IDP[Identity Provider]
  CAT[Catalogue]
  ONB[Onboarding]
  UR[Users and Roles]
  AG[Participant agents Contract Manager]
  KF[[Kafka topic notifications]]
  NS[Notification Service]
  UI --> GATE
  OP --> GATE
  GATE --> TV
  TV -. JWKS .-> KC
  GATE --> SVC
  GATE --> FR
  FR --> SVC
  SVC --> CR
  SVC --> CL
  CR --> CL
  SVC --> ST
  FR --> ST
  JOBS --> ST
  ST --> DB
  CL -->|I3 I4 I5 I6, token exchange| IDP
  CL -->|I8| CAT
  CL -->|I14| ONB
  CL -->|I13| UR
  CL -->|I10 mTLS| AG
  JOBS -->|I12 outbox relay| KF
  KF --> NS
  MGMT --> ST
```

## Main flow: offboardParticipant

1. The front controller judges the request (token, role, path, method, media type, size, Accept, parameters, body).
2. The service reads the participant from the Identity Provider (404 if unknown, 503 if unreadable). OFFBOARDED answers 409 invalidState. The governance authority itself answers 409 invalidState.
3. It takes the participant lock in PostgreSQL (409 resourceInUse if held). The lock expires after OFFBOARDING_LOCK_TTL.
4. It runs the checks in parallel: ACTIVE_CONTRACTS on every agent whose latest credential is VALID, and ACTIVE_RESOURCE_DESCRIPTIONS at the Catalogue for a provider. Every check runs and shows its own outcome (D152).
5. If any check is not PASSED, it writes one start entry and one end entry with result STOPPED and changes nothing else. The answer is 201 with the attempt.
6. Otherwise it writes the start entry (and a held e-mail row in the outbox), sets the status OFFBOARDING, suspends every VALID credential, then revokes every VALID or SUSPENDED credential (a credential found REVOKED on the read before the PATCH is skipped and not counted), disables the recorded Tier 1 accounts, and sets OFFBOARDED.
7. It writes the end entry: COMPLETED, FORCED (when it came from a forced request) or INTERRUPTED. The e-mail row is released to QUEUED for COMPLETED and FORCED.
8. The relay job publishes the notice to Kafka. The attempt record is also written as one structured log line.

A repeated call on a participant already in OFFBOARDING, with a recorded attempt, skips the checks and goes on with the change (AD-04).

## Forced off-boarding flow (four eyes)

- createForcedOffboardingRequest: operator 1 gives a reason. It needs the latest attempt of the participant to be STOPPED with a check NOT_POSSIBLE and none FAILED. The request expires after 3 working days in the time zone of the governance authority (D112), or after OFFBOARDING_FORCED_REQUEST_EXPIRY when set.
- confirmForcedOffboardingRequest: a different operator confirms. The checks run again. If a check fails, the attempt is STOPPED. Otherwise the change runs and ends FORCED.
- cancelForcedOffboardingRequest: any GA operator cancels a PENDING request.
- listForcedOffboardingRequests: reads the requests, filtered by `states`. A PENDING request whose expiry has passed shows EXPIRED at once (D146).

## Jobs

| Job | Default interval | Stack interval | What it does |
|---|---|---|---|
| expiry | PT1M | PT2S | Sets PENDING forced requests past their expiry to EXPIRED. |
| recovery | PT1M | PT2S | Closes attempts that have a start entry and no end entry after the lock expired (AD-24). |
| relay (outbox) | PT5S | PT2S | Publishes QUEUED notices to Kafka with headers eventId, correlationId, traceparent. |
| retention | PT1H | PT1H | Calls `purge_attempts(cutoff)` as role offboarding_retention (D123). |

Every job takes a database lock or claims rows with SKIP LOCKED, so two instances never handle the same item (D140). Each run has its own correlation id (D127).

## Resilience

- Calls to neighbours: timeout PT10S, retries after PT1S and PT2S, checks deadline PT30S, call deadline PT60S.
- Per-agent circuit breaker: opens after 5 consecutive failed calls, stays open PT60S (D126, D147).
- At most 20 agents are asked per attempt. At most 10 database connections. Tomcat has at most 50 threads.
- A store error during an attempt answers 503 dependencyUnavailable, never 500.
- Graceful shutdown within 20 s. The container has stop_grace_period 25s.

## Trust boundaries

The operator token reaches only this service. For suspension and revocation the service exchanges the operator token for one with the Identity Provider audience (RFC 8693, D150); the operator token is never forwarded. Other neighbours get the service's own client token with a narrow scope. The call to a participant agent carries no Authorization header, only mutual TLS with the GA credential, and the agent's server certificate must match one of the participant's VALID credentials (AD-25).
