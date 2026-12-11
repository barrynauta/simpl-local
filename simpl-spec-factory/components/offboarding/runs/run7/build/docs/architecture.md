# Architecture of the build

## Building blocks (backend packages)

| Package | Role |
|---|---|
| `web` | Controllers, request rules in the order of D153 (RequestGuard, RequestGuardFilter), problem bodies (ProblemWriter, ApiExceptionHandler, ProblemErrorController), correlation id and traceparent (CorrelationFilter), test clock controller (management port, test stack only). |
| `service` | Use cases: OffboardingService (lock, read participant, checks, change flow), CheckRunner (parallel checks within 30 s), ChangeRunner (mark, suspend, revoke, accounts, final mark with read back), AttemptRecorder, ForcedRequestService, RecoveryService. Neighbours and store are interfaces (`Ports`, `Stores`, CODE-11). |
| `domain` | Pure rules: check evaluation, reason rule, working-day expiry, credentialId function, address policy, e-mail text, attempt record. Target of PIT. |
| `client` | HTTP clients for the Identity Provider, Catalogue, Onboarding, Users and Roles (RestClient on HttpClient 5, service tokens through Spring Security OAuth2 client incl. token exchange) and the agents (HttpClient 5 with mTLS, guarded DNS, resilience4j breaker). |
| `store` | JDBC stores on PostgreSQL (JdbcClient), append-only attempts, lock with database time, outbox, retention through `purge_attempts`. |
| `jobs` | Scheduled jobs under ShedLock: expiry, recovery, outbox relay, retention. |
| `observability` | Attempt and refusal log events (log4j2 MapMessage), job metrics. |
| `config` | Spring wiring, security, clients, store, web server (second connector 8081). |

## Off-boarding flow (POST /v1/participants/{id}/offboardings)

```mermaid
sequenceDiagram
    participant UI
    participant OB as Offboarding
    participant DB as PostgreSQL
    participant IdP as Identity Provider
    participant CM as Contract Manager (agents)
    participant Cat as Catalogue
    participant ON as Onboarding
    participant UR as Users and Roles
    participant K as Kafka
    UI->>OB: POST offboardings {reason}
    OB->>IdP: read participant (404 / 409 OFFBOARDED or authority)
    OB->>DB: take lock (409 resourceInUse)
    par checks within 30 s
      OB->>CM: activeContractSummary per agent (mTLS, bound credentialId)
      OB->>Cat: activeResourceDescriptionSummary (providers)
    end
    alt a check failed or not performed
      OB->>DB: attempt STOPPED (start and end in one go)
    else all passed
      OB->>DB: start entry + held e-mail
      OB->>IdP: status OFFBOARDING, read back
      OB->>IdP: suspend VALID, revoke SUSPENDED and VALID
      OB->>ON: Tier 1 user ids
      OB->>UR: disable each user
      OB->>IdP: status OFFBOARDED, read back
      OB->>DB: end entry COMPLETED, e-mail QUEUED
    end
    OB->>DB: release lock
    OB-->>UI: 201 attempt
    Note over OB,K: outbox relay job sends the e-mail to topic notifications
```

Failure rules: any store failure gives 503 and releases the lock; the recovery job closes an attempt whose start entry exists without an end entry. A second completion for the same participant is refused by a unique index and recorded as INTERRUPTED with ANOTHER_ATTEMPT_COMPLETED. The whole call has a 60 s deadline.

## Forced off-boarding
A request (POST forcedOffboardingRequests) needs the latest ended attempt to be STOPPED with only NOT_PERFORMED failures. A second operator confirms it (POST .../confirmation); the checks run again; if they still cannot be performed the change flow runs with result FORCED. Requests expire after 3 working days in Europe/Brussels (EXPIRED is derived on read and written by the expiry job).

## Deployment view (test stack)
One container per service on two networks: `default` (backend, Keycloak, PostgreSQL, Kafka, stubs, UI) and `participants` (backend and the agent hosts). The backend reaches agents only through the guarded resolver; agent-private lives on the internal network to prove the address guard.
