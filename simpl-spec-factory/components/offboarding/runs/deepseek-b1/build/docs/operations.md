# Operations

## Run

The whole stack is brought up with `./stack.sh up` from the `work/` directory (see
`docs/README.md`). Ports:

| Port | Purpose |
|---|---|
| 8486 | Offboarding API (`/v1`) |
| 8487 | Management (`/health/liveness`, `/health/readiness`, `/metrics`, `/prometheus`) |
| 4733 | Participant list UI |
| 8483 | Keycloak |
| 8485 | Kafka |
| 8480 | Neighbour stubs (WireMock) |
| 8481 | Agent mTLS stubs |

The backend container must become healthy within 60 seconds of a start; `smoke.sh` checks this and
then drives one off-boarding end to end (E123).

## Health and readiness

- `/health/liveness` and `/health/readiness` are Spring Boot probes on the management port.
- A store outage is reported as `503 dependencyUnavailable` on operations that need the store; the
  readiness probe reflects the store.

## Metrics and logs

- The management port exposes Prometheus metrics, including
  `offboarding_refused_requests_total{operation,status}` and per-operation request, error and
  duration metrics (D144). All metrics are registered at 0 at startup.
- Logs are structured JSON (Log4j2). Each attempt's full record is logged as a nested `offboarding`
  object with every member as its own field, never serialised into a string (A26, m27).
- Trace ids follow W3C trace context; `X-Correlation-Id` is echoed back and forwarded (D127, D139).

## Graceful shutdown and recovery

- Graceful shutdown within 20 seconds: calls in flight finish or end as the time limits say (Q107).
- After a crash the recovery job closes every attempt without an end entry within the lock expiry
  plus the job interval, reading the participant status back from the Identity Provider.
- A crashed instance cannot block a participant for good: the lock expires after 120 seconds and
  carries an owner token.

## Backup and restore

Provisional targets (D157): availability 99.5 percent per month in working hours, recovery time
objective 4 hours, recovery point objective 24 hours, one daily logical `pg_dump` kept 30 days.
The restore path is a `@slow` scenario that dumps in `POSTGRES_CONTAINER`, drops and recreates the
database, restores the dump, restarts the backend and reads the attempt back (D125, E122). The dump
and restore run as the schema owner role `offboarding_owner`, never as the application role.

## Scheduled jobs

Four jobs run under ShedLock, each taking a database lock for its run (D140): expiry, recovery,
outbox relay and retention. Intervals are configuration (`OFFBOARDING_*`): expiry and recovery 1
minute, outbox relay 5 seconds by default. Retention uses the `offboarding_retention` role and
`purge_attempts`.

## Configuration reference

Every value binds through `OffboardingProperties` (prefix `offboarding`) from `OFFBOARDING_*`
environment variables with the spec's defaults (E107):

| Variable | Default |
|---|---|
| `OFFBOARDING_CALL_TIMEOUT` | PT10S |
| `OFFBOARDING_RETRY_WAITS` | PT1S,PT2S |
| `OFFBOARDING_CHECKS_DEADLINE` | PT30S |
| `OFFBOARDING_CALL_DEADLINE` | PT60S |
| `OFFBOARDING_LOCK_TTL` | PT120S |
| `OFFBOARDING_BREAKER_FAILURES` | 5 |
| `OFFBOARDING_BREAKER_OPEN` | PT60S |
| `OFFBOARDING_FORCED_REQUEST_EXPIRY_WORKING_DAYS` | 3 |
| `OFFBOARDING_TIME_ZONE` | Europe/Brussels |
| `OFFBOARDING_MAX_BODY_SIZE` | 16384 |
| `OFFBOARDING_MAX_AGENTS_PER_ATTEMPT` | 20 |
| `OFFBOARDING_KAFKA_TOPIC` | notifications |
| `OFFBOARDING_DATA_SPACE_NAME` | Example Health Data Space |
| `OFFBOARDING_AUTHORITY_NAME` | Example Governance Authority |
| `OFFBOARDING_AUTHORITY_CONTACT` | support@ga.example |

Neighbour base URLs come from `OFFBOARDING_IDP_BASE_URL`, `OFFBOARDING_CATALOGUE_BASE_URL`,
`OFFBOARDING_ONBOARDING_BASE_URL` and `OFFBOARDING_USERS_ROLES_BASE_URL`. Security and mTLS
material come from `OFFBOARDING_ISSUER_URI`, `OFFBOARDING_JWKS_URI`, `OFFBOARDING_CLIENT_ID`,
`OFFBOARDING_CLIENT_SECRET`, `OFFBOARDING_TOKEN_URL`, `OFFBOARDING_CLIENT_KEYSTORE`,
`OFFBOARDING_TRUSTSTORE` and the related password and type variables. The allowed host suffixes are
`OFFBOARDING_ALLOWED_AGENT_SUFFIXES` (never empty in production). `OFFBOARDING_TEST_CLOCK` enables
the test clock endpoint and is set only in the test stack (E117).

The test clock endpoint on the management port (`PUT /test/clock`) drives only the domain time:
`requestedAt`, `expiresAt`, the expiry job and working days. Token validation uses the system clock
(E120).
