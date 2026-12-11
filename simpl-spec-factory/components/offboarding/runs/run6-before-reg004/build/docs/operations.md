# Operations

How to configure, watch and recover the Offboarding backend. Contents follow D124 and D157.

## Service levels (provisional, D157)

These values are approved by the operator on 7 Dec 2026 (D157, Q104) and stay provisional until the owner sets final ones:

| Item | Value |
|---|---|
| Availability | 99.5 % per month in working hours (Monday to Friday, 08:00 to 20:00 CET) |
| RTO | 4 hours |
| RPO | 24 hours |
| Backup | One daily logical dump (`pg_dump`) of database `offboarding`, kept 30 days, stored outside the database host |

## Load statement (NFR-12)

The service is sized for the governance authority's operators, a handful of calls per day. The limits of Q103 hold under load: request body at most 16 KiB, database pool at most 10 connections, at most 20 agents and the Catalogue called in parallel per attempt, at most 100 Tomcat threads, container limits 1 vCPU and 1 GiB (compose: `cpus 1`, `memory 1g`, `restart unless-stopped`, `stop_grace_period 25s`). Beyond a limit the service answers a defined error (413, 409 resourceInUse, 503), never a crash or a timeout. No load test was run in this build.

## Configuration

Every setting is an environment variable. Durations are ISO 8601. Defaults come from `offboarding-be/src/main/resources/application.yaml`.

### Store, messaging, identity

| Variable | Default | Meaning |
|---|---|---|
| OFFBOARDING_DB_URL | jdbc:postgresql://localhost:5432/offboarding | JDBC URL |
| OFFBOARDING_DB_USER | offboarding | Application role (insert-only on attempt entries) |
| OFFBOARDING_DB_PASSWORD | offboarding-pw | Its password; set from a secret |
| OFFBOARDING_DB_MIGRATE | true | Run Liquibase at start |
| OFFBOARDING_DB_OWNER_USER | offboarding_owner | Schema owner used by Liquibase |
| OFFBOARDING_DB_OWNER_PASSWORD | offboarding_owner-pw | Its password; set from a secret |
| OFFBOARDING_DB_RETENTION_USER | offboarding_retention | Role of the retention job; empty disables the job |
| OFFBOARDING_DB_RETENTION_PASSWORD | offboarding_retention-pw | Its password; set from a secret |
| OFFBOARDING_KAFKA_BOOTSTRAP | localhost:9092 | Kafka bootstrap servers |
| OFFBOARDING_KAFKA_TOPIC | notifications | Topic of the e-mail notice |
| OFFBOARDING_ISSUER_URI | http://localhost:8483/realms/simpl | Accepted token issuer |
| OFFBOARDING_JWKS_URI | http://localhost:8483/realms/simpl/protocol/openid-connect/certs | Keys for token signatures |
| OFFBOARDING_TOKEN_URI | http://localhost:8483/realms/simpl/protocol/openid-connect/token | Token endpoint (client credentials, token exchange) |
| OFFBOARDING_CLIENT_ID | offboarding-be | Own client id |
| OFFBOARDING_CLIENT_SECRET | (empty) | Own client secret; set from a secret |
| OFFBOARDING_AUDIENCE | offboarding-be | Audience required in user tokens |
| OFFBOARDING_IDP_AUDIENCE | identity-provider | Audience of the exchanged token |

### Neighbours and agents

| Variable | Default | Meaning |
|---|---|---|
| OFFBOARDING_IDP_BASE_URL | http://localhost:8480/idp/tier1/v2 | Identity Provider Tier 1 |
| OFFBOARDING_CATALOGUE_BASE_URL | http://localhost:8480/catalogue/v1 | Catalogue |
| OFFBOARDING_ONBOARDING_BASE_URL | http://localhost:8480/onboarding/v1 | Onboarding |
| OFFBOARDING_USERSROLES_BASE_URL | http://localhost:8480/usersroles | Users and Roles |
| OFFBOARDING_AGENT_PORT | 443 | Port of the agents' Contract Manager |
| OFFBOARDING_ALLOWED_AGENT_SUFFIXES | .example | Host name suffixes an agent may have |
| OFFBOARDING_BLOCKED_ADDRESS_RANGES | 127.0.0.0/8, ::1/128, 169.254.0.0/16, fe80::/10, 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16, fc00::/7, 0.0.0.0/8 | Addresses an agent may not resolve to |
| OFFBOARDING_OWN_ADDRESS_RANGES | (empty) | The authority's own ranges, also blocked |
| OFFBOARDING_TLS_CA | (empty) | CA file for agent server certificates |
| OFFBOARDING_TLS_CLIENT_CERT | (empty) | GA client certificate for mTLS |
| OFFBOARDING_TLS_CLIENT_KEY | (empty) | Its private key |
| OFFBOARDING_MAX_AGENTS | 20 | Agents checked in parallel per attempt |

### Time limits and jobs (E107)

| Variable | Default | Meaning |
|---|---|---|
| OFFBOARDING_CALL_TIMEOUT | PT10S | One outbound call |
| OFFBOARDING_RETRY_WAITS | PT1S,PT2S | Waits before the two retries |
| OFFBOARDING_CHECKS_DEADLINE | PT30S | End of the check run |
| OFFBOARDING_CALL_DEADLINE | PT60S | End of the whole attempt for outbound calls |
| OFFBOARDING_LOCK_TTL | PT120S | Life of the participant lock |
| OFFBOARDING_BREAKER_FAILURES | 5 | Failures in a row that open an agent's breaker |
| OFFBOARDING_BREAKER_OPEN | PT60S | How long the breaker stays open |
| OFFBOARDING_FORCED_REQUEST_EXPIRY_WORKING_DAYS | 3 | Life of a forced request in working days |
| OFFBOARDING_FORCED_REQUEST_EXPIRY | (empty) | Fixed period that replaces the working days when set (D112) |
| OFFBOARDING_TIME_ZONE | Europe/Brussels | Zone for working days and e-mail dates |
| OFFBOARDING_EXPIRY_JOB_INTERVAL | PT1M | Expiry job delay |
| OFFBOARDING_RECOVERY_JOB_INTERVAL | PT1M | Recovery job delay |
| OFFBOARDING_OUTBOX_RELAY_INTERVAL | PT5S | Outbox relay delay |
| OFFBOARDING_RETENTION_JOB_INTERVAL | PT1H | Retention job delay |
| OFFBOARDING_AUDIT_RETENTION | P3650D | How long attempt records are kept |

### E-mail and test

| Variable | Default | Meaning |
|---|---|---|
| OFFBOARDING_DATA_SPACE_NAME | (empty) | Data space name in the e-mail |
| OFFBOARDING_AUTHORITY_NAME | (empty) | Authority name in the e-mail |
| OFFBOARDING_AUTHORITY_CONTACT | (empty) | Contact in the e-mail |
| OFFBOARDING_TEST_CLOCK | false | Lets tests set the clock. Never true in production |

Fixed in `application.yaml` (not variables): API port 8080, management port 8081, body limit 16384 bytes, pool size 10, Tomcat 100 threads, graceful shutdown with 20 s per phase.

## Health and metrics

All on port 8081, without a token. Port 8081 must not be exposed outside the cluster.

| Path | Meaning |
|---|---|
| /health/liveness | The process runs. Restart the pod when it fails. |
| /health/readiness | Ready for traffic: readiness state and the database (`db`). Goes down when PostgreSQL is unreachable. |
| /metrics | Prometheus format |

Metrics of the service (on top of the standard JVM, HTTP, Hikari and Kafka client metrics):

| Metric | Tags | Meaning |
|---|---|---|
| offboarding_attempts_total | result | Attempts recorded, by COMPLETED, STOPPED, INTERRUPTED, FORCED |
| offboarding_refused_requests_total | operation, status, reason | Refused calls (D144) |
| offboarding_job_runs_total | job | Runs of expiry, recovery, relay, retention |
| offboarding_job_items_total | job | Items handled (requests expired, attempts recovered, notices sent, entries purged) |
| offboarding_job_failures_total | job | Runs that failed |

Suggested alerts: `offboarding_job_failures_total` rising; QUEUED outbox rows older than 15 minutes (relay stuck, check the logs); readiness down longer than 5 minutes.

## Logs

One JSON object per line on stdout (Log4j 2, `log4j2-offboarding-template.json`). Fields: `timestamp` (UTC, microseconds), `level`, `logger`, `thread`, `message`, `service` (`offboarding-be`), `correlationId`, `traceId`, `spanId`, `event`, `operation`, `method`, `status`, `participantId`, `userId`, `problemType`, `note`, `offboarding`, and on errors `exception`, `exceptionMessage`, `stackTrace` (cut at Tomcat frames).

Events:

- `call` and `call.refused`: one per API call (`web/CallLog`), with operation, method and status.
- `attempt.recorded`: one per attempt (`service/AttemptLog`, logger `offboarding.attempts`). The field `offboarding` holds the attempt record as a nested JSON object, the same shape as the API's `Offboarding` (id, participantId, requestedBy, requestedAt, finishedAt, reason, result, checks, counts, notification, forcedRequest, recovered, interruptionReason). This is the audit line of m27 and A26.

Tokens, passwords, e-mail bodies and stack traces in answers are never logged or returned.

## Backup and restore

- Backup: `pg_dump -Fc -d offboarding` once a day, kept 30 days off the database host.
- Restore: create the roles (`offboarding_owner`, `offboarding`, `offboarding_retention`), `pg_restore -d offboarding`, start the backend with `OFFBOARDING_DB_MIGRATE=true` (Liquibase sees the changelog as applied). Compare the attempt count (`SELECT count(*) FROM attempt_start`) with the dump.
- After a restore, attempts that ran after the dump are lost from the store (RPO 24 h). The attempt log lines still hold them. The participant status at the Identity Provider stays the truth for each participant.

## Runbooks

### A neighbour is down (Identity Provider, Catalogue, agents, Onboarding, Users and Roles)

1. Symptom: 503 dependencyUnavailable, or STOPPED attempts with NOT_POSSIBLE checks.
2. Check the logs for `call.refused` and the outbound errors; check the neighbour's health.
3. Before the Offboarding mark nothing changed; the operator repeats after the neighbour is back.
4. An agent whose breaker is open is skipped for `OFFBOARDING_BREAKER_OPEN`. Wait, then repeat.
5. If an agent stays unreachable, the operator may use a forced off-boarding (two operators).

### The store is down (PostgreSQL)

1. Symptom: readiness down, 503 dependencyUnavailable. The test stack shows it with `bash stack.sh store-down-up`.
2. Restore PostgreSQL. The service reconnects on its own (Hikari); no restart is needed.
3. An attempt cut off after the mark has no end entry. The recovery job closes it within `OFFBOARDING_RECOVERY_JOB_INTERVAL` once `lock_expires_at` has passed, with `recovered` true and the result read back from the Identity Provider.

### Stuck attempts

1. Find them: `SELECT s.id, s.participant_id, s.lock_expires_at FROM attempt_start s LEFT JOIN attempt_end e ON e.attempt_id = s.id WHERE e.attempt_id IS NULL;`
2. Rows with `lock_expires_at` in the future are running. Older rows are closed by the recovery job; if they stay, check `offboarding_job_failures_total{job="recovery"}` and the logs.
3. A participant left in OFFBOARDING (result INTERRUPTED) is finished by a repeat of the off-boarding from the UI or the API. Never edit attempt rows by hand: the application role cannot, and the audit trail must stay whole.

### E-mail not delivered

1. QUEUED outbox rows: `SELECT id, attempt_id, created_at FROM outbox WHERE state = 'QUEUED';`
2. Check Kafka and the relay logs (`relay: Kafka not available`). The relay sends them again on its own.
3. SENT rows were accepted by Kafka; delivery from there is the Notification Service's job.

### Retention

1. The retention job runs every `OFFBOARDING_RETENTION_JOB_INTERVAL` as `offboarding_retention` and logs `retention: N attempt entries purged`.
2. To run it by hand: connect as `offboarding_retention` and run `SELECT purge_attempts(now() - interval '3650 days');`.
3. The role has no DELETE grant; only the function deletes, and only entries older than the cutoff.
4. To stop purging, set `OFFBOARDING_DB_RETENTION_USER` to empty.
