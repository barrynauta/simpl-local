# Operations

## Service levels (Q104)

- Availability: 99.5 percent per month in working hours (Monday to Friday, 08:00 to 20:00 CET).
- Recovery time objective 4 hours. Recovery point objective 24 hours.
- Backup: a daily logical dump (`pg_dump`) of the `offboarding` database, kept 30 days, stored outside the database host.
- Restore: create the roles, restore the dump as the owner role, start the service. Flyway sees the schema as current. Check the attempt count against the dump.
- An attempt cut off by an outage is closed by the recovery job (AD-24).

## Load statement (NFR-12, Q105)

Design load: 1,000 participants, 200 attempts per year, at most 10 in one day, 5 concurrent operators, at most 20 agents per participant. The service is stateless. Any instance serves any call. Two instances share one store in the test stack. Jobs take a database lock so one instance runs each job run.

## Container settings (Q103, D124)

cpus 1, memory 1g, restart unless-stopped, stop_grace_period 25s. Graceful shutdown inside the service is 20 s (Q107). Database pool at most 10.

## Configuration

All values are environment variables. Defaults in brackets.

| Group | Variables |
|---|---|
| Token checks | `OFFBOARDING_ISSUER`, `OFFBOARDING_JWKS_URI`, `OFFBOARDING_AUDIENCE` (offboarding-be) |
| Service tokens | `OFFBOARDING_TOKEN_URI`, `OFFBOARDING_CLIENT_ID`, `OFFBOARDING_CLIENT_SECRET`, `OFFBOARDING_EXCHANGE_AUDIENCE` (identity-provider) |
| Neighbours | `OFFBOARDING_IDP_BASE_URL`, `OFFBOARDING_CATALOGUE_BASE_URL`, `OFFBOARDING_ONBOARDING_BASE_URL`, `OFFBOARDING_USERSROLES_BASE_URL` |
| Agents | `OFFBOARDING_AGENT_PORT` (443), `OFFBOARDING_AGENT_PATH`, `OFFBOARDING_AGENT_CA`, `OFFBOARDING_AGENT_CLIENT_CERT`, `OFFBOARDING_AGENT_CLIENT_KEY`, `OFFBOARDING_ALLOWED_AGENT_SUFFIXES`, `OFFBOARDING_BLOCKED_ADDRESS_RANGES`, `OFFBOARDING_OWN_ADDRESS_RANGES`, `OFFBOARDING_MAX_AGENTS` (20) |
| Time limits | `OFFBOARDING_CALL_TIMEOUT` (PT10S), `OFFBOARDING_CHECKS_DEADLINE` (PT30S), `OFFBOARDING_CALL_DEADLINE` (PT60S), `OFFBOARDING_RETRY_WAITS` (PT1S,PT2S), `OFFBOARDING_LOCK_TTL` (PT120S) |
| Circuit breaker | `OFFBOARDING_BREAKER_FAILURES` (5), `OFFBOARDING_BREAKER_OPEN` (PT60S) |
| Forced requests | `OFFBOARDING_FORCED_REQUEST_EXPIRY_WORKING_DAYS` (3), `OFFBOARDING_FORCED_REQUEST_EXPIRY` (a fixed period, wins when set), `OFFBOARDING_TIME_ZONE` (Europe/Brussels), `OFFBOARDING_TEST_CLOCK` (false) |
| Store | `OFFBOARDING_DB_URL`, `OFFBOARDING_DB_OWNER_USER`/`_PASSWORD`, `OFFBOARDING_DB_APP_USER`/`_PASSWORD`, `OFFBOARDING_DB_RETENTION_USER`/`_PASSWORD`, `OFFBOARDING_DB_MIGRATE` (true), `OFFBOARDING_AUDIT_RETENTION` (P3650D) |
| E-mail | `OFFBOARDING_KAFKA_BOOTSTRAP`, `OFFBOARDING_KAFKA_TOPIC` (notifications), `OFFBOARDING_DATA_SPACE_NAME`, `OFFBOARDING_AUTHORITY_NAME`, `OFFBOARDING_AUTHORITY_CONTACT` (the service does not start without the last three) |
| Jobs | `OFFBOARDING_EXPIRY_JOB_INTERVAL` (PT1M), `OFFBOARDING_RECOVERY_JOB_INTERVAL` (PT1M), `OFFBOARDING_OUTBOX_RELAY_INTERVAL` (PT5S), `OFFBOARDING_RETENTION_JOB_INTERVAL` (PT1H) |
| Ports | `OFFBOARDING_MANAGEMENT_PORT` (8081) |

Secrets come from environment variables or mounted files, never from the image. In production they come from OpenBao (E110).

## Metrics (`/metrics` on 8081)

- HTTP server metrics per operation: rate, errors, duration (`http_server_requests_seconds`).
- `offboarding_refused_requests_total{operation,status}` for every refused call (D113).
- `offboarding_job_runs_total`, `offboarding_job_items_total`, `offboarding_job_failures_total`, labelled by job (expiry, recovery, relay, retention).
- JVM, Hikari pool and Kafka producer metrics.

## Logs

JSON on stdout (logstash encoder). Every line has `correlationId` and `traceId`. Each finished attempt logs one line whose field `offboarding` holds the full attempt record (A26). Each refused call logs one line with the operation and status.

## Jobs

| Job | What it does |
|---|---|
| expiry | Sets PENDING forced requests past `expires_at` to EXPIRED. |
| recovery | Closes attempts without an end entry once their lock expired, from the participant status read back (AD-24). |
| relay | Publishes QUEUED outbox rows to Kafka and marks them SENT. |
| retention | Calls `purge_attempts` with the retention role (D123). |

## Runbook

| Symptom | Action |
|---|---|
| Readiness down | The store is not reachable. Check PostgreSQL. API calls answer 503 meanwhile. `./stack.sh store-down-up` shows this state on port 8489. |
| Mails stay QUEUED | Kafka is not reachable. The relay retries every 5 s. Nothing to replay by hand. |
| Attempts INTERRUPTED | A neighbour failed during the changes. Repeat the off-boarding; it is safe (OB-R07). |
| STOPPED with NOT_POSSIBLE | An agent or the Catalogue did not answer. Retry later or start a forced request (four eyes). |
| Many 403 | See `offboarding_refused_requests_total`; the alert rule is in central monitoring. |
