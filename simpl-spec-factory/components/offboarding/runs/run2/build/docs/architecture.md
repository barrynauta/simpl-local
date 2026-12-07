# Architecture overview

## Containers

```
            browser
               |  4733
            [ui nginx] --/v1/--> [backend] --JDBC--> [postgres]
               |                    |  \--Kafka producer--> [kafka] topic notifications
               |                    |  \--HTTP--> [stubs WireMock] (IdP, Catalogue, Onboarding, Users and Roles)
               \--/tier1/v2/--> [stubs] |  \--client credentials, token exchange--> [keycloak]
                                    \--mTLS, network participants--> [agents-tls nginx, SNI] --> [agents WireMock]
            [certgen] one-shot: test CA, GA client certificate, 61 agent certificates, nginx config, stub mappings
            [backend-short] same image, forced request expiry PT20S; [backend-store-down] profile store-down
```

## Backend layers (package `eu.simpl.offboarding`)

| Package | Role |
|---|---|
| `domain` | Pure rules: check outcomes (`CheckEvaluator`), expiry (`ExpiryCalculator`), credentialId (`CredentialIds`, D119), e-mail rendering (`EmailRenderer`), problem types (`ProblemType`). No framework code; PIT runs on it. |
| `web` | Filters in the D5 order (`MethodGuard` 405, Spring Security 401 and 403, `RequestGuard` 413, 415, 406), the controller (400 validation), problem writer, error handling. |
| `service` | `OffboardingService` (checks, mark, change steps, end entry), `ForcedRequests`, `ChangeSteps`, `Jobs` (expiry, recovery), `OutboxRelay`, `AttemptLog`. |
| `client` | `Neighbours` (JDK HttpClient, retries), `AgentClient` (HttpClient5, pinned DNS, address checks, certificate binding, Resilience4j breaker per tier2Fqdn), `TokenService` (client credentials per scope, RFC 8693 exchange). |
| `store` | `OffboardingStore` on JdbcTemplate: insert-only attempt entries, per-participant lock with owner and expiry, forced requests, outbox. |

## Key mechanisms

- Order of checks (D5): 405, 401, 403, 413, 415, 406, 400 path then body, 404 or 409 from the participant read,
  409 resourceInUse from the lock, then the checks.
- Lock: row per participant with owner token and `expires_at` (120 s); taken with `INSERT ... ON CONFLICT DO UPDATE
  WHERE expired`; released only by its owner.
- Attempt record: `attempt_start` and `attempt_end` are insert-only for the app role (grants SELECT, INSERT); unique
  partial indexes allow one COMPLETED or FORCED end per participant and one QUEUED or SENT e-mail.
- Checks run in parallel on virtual threads and end at 30 s; the whole call ends at 60 s.
- Transactional outbox: the end entry and the e-mail state are written in one transaction; a relay publishes to
  Kafka (acks all) and marks SENT, clearing recipient and body.
- Recovery job: closes attempts with a start and no end once the lock has expired, from the status read back.
- Logs: JSON (logstash encoder), correlation id per call, one access line per `/v1/` call, and the attempt record
  nested under `offboarding`.

## Stubs

- `stubs` WireMock with an extension (`stack/stubs/extension`, decision E113) that keeps the status the service
  sets with PUT and shows it in later reads, until a test changes a mapping for that participant.
- Default mappings for participant ids starting `5a0e0000-` (smoke) and `10ad0000-` (load): ACTIVE, one agent
  `agent-default.example`, one VALID credential, 0 resource descriptions, one Tier 1 user.
- `agents`: nginx with one TLS server per host name (SNI), client certificate required, Host passed on to WireMock;
  `agent-default.example` answers 0 agreements and 0 negotiations, other hosts 404 unless a test adds a mapping.
