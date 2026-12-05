# Operator guide: running the Offboarding stack

This guide describes the build of run 1 as it is in `build/work`. All commands run from that directory. The stack is a local test stack (Docker Compose project `offb-factory-run1`); the neighbours of the service are stubs.

Contents:

1. [What runs](#1-what-runs)
2. [Start and stop](#2-start-and-stop)
3. [Configuration](#3-configuration)
4. [Health and metrics](#4-health-and-metrics)
5. [Logs](#5-logs)
6. [Background jobs](#6-background-jobs)
7. [Failure states and what to do](#7-failure-states-and-what-to-do)
8. [Stored data and backup](#8-stored-data-and-backup)
9. [Upgrade](#9-upgrade)
10. [Known limits for operators](#10-known-limits-for-operators)

## 1. What runs

| Service | Image | Host port | Role |
|---|---|---|---|
| `backend` | `offb-factory-run1/offboarding-be:1.0.0` (Java 21, Spring Boot 4.1.3) | 8486 (API, `/v1`), 8487 (management) | The Offboarding service |
| `backend-short` | same | 8484 (API) | Second instance on the same store, with the forced request expiry set to 20 seconds (for tests) |
| `backend-store-down` | same | 8489 (API) | Only with `./stack.sh store-down-up`: an instance whose store cannot be reached (for tests) |
| `ui` | `offb-factory-run1-ui:1.0.0` (Vue 3, nginx) | 4733 | The web UI; proxies `/v1/` to `backend` and `/tier1/v2/` to the Identity Provider stub |
| `postgres` | `postgres:16-alpine` | none | The store, database `offboarding` |
| `keycloak` | `quay.io/keycloak/keycloak:26.8.2` | 8483 | Realm `simpl`, users, roles and token exchange |
| `kafka` | `apache/kafka:4.1.1` | 8485 | One KRaft broker, topic `notifications` |
| `stubs` | `wiremock/wiremock:3.13.2` | 8480 | Identity Provider, Catalogue, Onboarding, Users and Roles |
| `agents`, `agent-untrusted` | `wiremock/wiremock:3.13.2` | 8481 (admin of `agents`) | Participant agents over mTLS on 443 |
| `certs` | `offb-factory-run1/certs:1.0.0` | none | Generates the test CA and certificates at start |

Every container has CPU and memory limits (the backends 1 vCPU and 1 GiB).

## 2. Start and stop

| Task | Command | Notes |
|---|---|---|
| Start everything | `./stack.sh up` | Builds the images and waits up to 600 seconds until every service is healthy. If the backend is already healthy, it builds and starts only the UI |
| Check | `./smoke.sh` | Off-boards a fresh smoke participant (201 COMPLETED), checks 403 for other1 and 401 without a token. Prints `SMOKE PASSED` |
| Rebuild only the UI | `./stack.sh ui-up` | Leaves the backends running |
| Start the store-down instance | `./stack.sh store-down-up` | Port 8489. Stop it with `./stack.sh store-down-down` |
| Stop everything | `./stack.sh down` | Removes the containers. The volumes `pgdata` and `certs` are kept |
| List the images | `./stack.sh images` | |

The backend shuts down gracefully: it finishes running requests for up to 20 seconds, and Compose waits 25 seconds before it kills the container.

The test secrets (database passwords, client secret, certificate password) are read from `work/.env` at start. They are not in the images. Replace them before any use outside a test machine.

## 3. Configuration

### 3.1 Backend (`offboarding-be`)

Every setting below can be given as an environment variable. The variable name is the setting name in upper case with dots and dashes turned into underscores (for example `offboarding.lock-ttl` becomes `OFFBOARDING_LOCK_TTL`). Durations use the ISO 8601 form (`PT10S`). The column "Stack" shows what `compose.yaml` sets when it differs from the default.

**Service and identity**

| Setting | Default | Stack | Meaning |
|---|---|---|---|
| `server.port` | 8080 | | API port inside the container |
| `management.server.port` | 8081 | | Health and metrics port inside the container |
| `offboarding.issuer` (`OFFBOARDING_ISSUER`) | `http://localhost:8483/realms/simpl` | same | Issuer the access token must carry |
| `offboarding.audience` (`OFFBOARDING_AUDIENCE`) | `offboarding-be` | | Audience the access token must carry |
| `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` (`OFFBOARDING_JWKS_URI`) | `http://keycloak:8180/realms/simpl/protocol/openid-connect/certs` | same | Where the token signing keys are read |
| `offboarding.token-url` (`OFFBOARDING_TOKEN_URL`) | `http://keycloak:8180/realms/simpl/protocol/openid-connect/token` | same | Token endpoint for the service's own tokens and the token exchange |
| `offboarding.client-id` | `offboarding-be` | | The service's client in the realm |
| `offboarding.client-secret` (`OFFBOARDING_CLIENT_SECRET`) | empty | from `.env` | Secret of that client |
| `offboarding.exchange-audience` | `identity-provider` | | Audience asked for in the token exchange towards the Identity Provider |

**Store**

| Setting | Default | Stack | Meaning |
|---|---|---|---|
| `spring.datasource.url` (`OFFBOARDING_DB_URL`) | `jdbc:postgresql://postgres:5432/offboarding` | same | The store |
| `spring.datasource.username` (`OFFBOARDING_DB_USER`) | `offboarding` | same | Application role. It may insert attempt entries but not change or delete them |
| `spring.datasource.password` (`OFFBOARDING_DB_PASSWORD`) | empty | from `.env` | |
| `spring.flyway.user` (`OFFBOARDING_DB_OWNER_USER`) | `offboarding_owner` | same | Owner role that runs the schema migration at start |
| `spring.flyway.password` (`OFFBOARDING_DB_OWNER_PASSWORD`) | empty | from `.env` | |
| `spring.flyway.enabled` (`SPRING_FLYWAY_ENABLED`) | true | `false` on `backend-store-down` only | Runs the migration at start |
| `spring.datasource.hikari.maximum-pool-size` | 10 | | Database connections |
| `spring.datasource.hikari.connection-timeout` | 3000 ms | | Wait for a connection |

**Neighbours and agents**

| Setting | Default | Stack | Meaning |
|---|---|---|---|
| `offboarding.idp-base-url` (`OFFBOARDING_IDP_BASE_URL`) | `http://stubs:8080/idp/tier1/v2` | same | Identity Provider |
| `offboarding.catalogue-base-url` (`OFFBOARDING_CATALOGUE_BASE_URL`) | `http://stubs:8080/catalogue/v1` | same | Catalogue |
| `offboarding.onboarding-base-url` (`OFFBOARDING_ONBOARDING_BASE_URL`) | `http://stubs:8080/onboarding/v1` | same | Onboarding (recorded Tier 1 user ids) |
| `offboarding.usersroles-base-url` (`OFFBOARDING_USERSROLES_BASE_URL`) | `http://stubs:8080/usersroles` | same | Users and Roles (disables accounts). The operator id is sent in the header `X-Simpl-Operator-Id` |
| `offboarding.allowed-agent-suffixes` (`OFFBOARDING_ALLOWED_AGENT_SUFFIXES`) | `.example` | same | Host name endings an agent may have. Other hosts are not called |
| `offboarding.blocked-address-ranges` | loopback, link-local, private and unspecified ranges (IPv4 and IPv6) | | Agent addresses that are never called |
| `offboarding.own-address-ranges` (`OFFBOARDING_OWN_ADDRESS_RANGES`) | empty | `172.30.86.0/24` | Address ranges of the stack itself, also never called as an agent |
| `offboarding.agent-port` | 443 | | Port of the agents |
| `offboarding.agent-contract-path` | `/contract/v1/activeContractSummary` | | Path of the active contract check on an agent |
| `offboarding.agent-keystore` (`OFFBOARDING_AGENT_KEYSTORE`) | `/run/certs/ga-client.p12` | same | Client certificate of the governance authority for mTLS |
| `offboarding.agent-keystore-password` | `changeit` | from `.env` | |
| `offboarding.agent-truststore` (`OFFBOARDING_AGENT_TRUSTSTORE`) | `/run/certs/test-ca.p12` | same | CA that agent certificates must chain to |
| `offboarding.agent-truststore-password` | `changeit` | from `.env` | |
| `offboarding.max-parallel-calls` | 21 | | Outbound calls in parallel per attempt |

**Times and limits**

| Setting | Default | Stack | Meaning |
|---|---|---|---|
| `offboarding.call-timeout` | `PT10S` | | Time limit of one outbound call |
| `offboarding.retry-waits` | `PT1S,PT2S` | | Waits before the retries of a failed call |
| `offboarding.checks-deadline` | `PT30S` | | The checks end at most this long after the call started. A check without an answer then is NOT_POSSIBLE |
| `offboarding.call-deadline` | `PT60S` | | The whole call ends at most this long after it started. A change step still running is abandoned and the attempt ends INTERRUPTED |
| `offboarding.lock-ttl` | `PT120S` | | Lifetime of the per-participant lock |
| `offboarding.breaker-failures` | 5 | | Failures in a row that open the circuit breaker of a neighbour or agent |
| `offboarding.breaker-open` | `PT60S` | | How long an open breaker refuses calls |
| `offboarding.forced-request-expiry-working-days` | 3 | | Working days (Monday to Friday) after which a pending forced request expires. Public holidays are not counted |
| `offboarding.forced-request-expiry` (`OFFBOARDING_FORCED_REQUEST_EXPIRY`) | not set | `PT20S` on `backend-short` only | When set, a fixed period that replaces the working days. For tests |
| `offboarding.time-zone` (`OFFBOARDING_TIME_ZONE`) | `Europe/Brussels` | same | Time zone of the governance authority, for the working days and the date in the e-mail |
| `offboarding.max-body-bytes` | 16384 | | Largest request body. Larger gives 413 |
| `offboarding.audit-retention` | `P10Y` | | Read at start, but no job in this build deletes old entries. It has no effect |

**Jobs**

| Setting | Default | Stack | Meaning |
|---|---|---|---|
| `offboarding.expiry-job-interval` (`OFFBOARDING_EXPIRY_JOB_INTERVAL`) | `PT1M` | `PT2S` | Pause between runs of the expiry job |
| `offboarding.recovery-job-interval` (`OFFBOARDING_RECOVERY_JOB_INTERVAL`) | `PT1M` | `PT2S` | Pause between runs of the recovery job |
| `offboarding.outbox-relay-interval` (`OFFBOARDING_OUTBOX_RELAY_INTERVAL`) | `PT5S` | `PT2S` | Pause between runs of the e-mail relay |

**E-mail and messaging**

| Setting | Default | Stack | Meaning |
|---|---|---|---|
| `offboarding.data-space-name` (`OFFBOARDING_DATA_SPACE_NAME`) | none, mandatory | `Simpl Test Data Space` | `{dataSpaceName}` in the e-mail. Without it the service refuses to start |
| `offboarding.authority-name` (`OFFBOARDING_AUTHORITY_NAME`) | none, mandatory | `Test Governance Authority` | `{governanceAuthorityName}` in the e-mail. Mandatory as above |
| `offboarding.authority-contact` (`OFFBOARDING_AUTHORITY_CONTACT`) | none, mandatory | `governance@ga.example` | `{governanceAuthorityContact}` in the e-mail. Mandatory as above |
| `spring.kafka.bootstrap-servers` (`OFFBOARDING_KAFKA_BOOTSTRAP`) | `kafka:9092` | same | Kafka broker |
| `offboarding.kafka-topic` | `notifications` | | Topic of the e-mail messages |

**Health (store-down instance only)**

| Setting | Default | Stack | Meaning |
|---|---|---|---|
| `management.endpoint.health.group.readiness.include` (`MANAGEMENT_ENDPOINT_HEALTH_GROUP_READINESS_INCLUDE`) | `readinessState,db` | `readinessState` on `backend-store-down` | What readiness includes. The store-down instance leaves out the database so it can start |

### 3.2 UI

| Variable | Default | Stack | Meaning |
|---|---|---|---|
| `OIDC_ISSUER` | none | `http://localhost:8483/realms/simpl` | Realm the UI logs in with. Written to `/config.json` at start |
| `OIDC_CLIENT_ID` | none | `offboarding-ui` | Public client of the UI |
| `OIDC_ORIGIN` | none | `http://localhost:8483` | Allowed in the Content Security Policy for login |
| `BACKEND_URL` | none | `http://backend:8080` | Where nginx sends `/v1/` |
| `IDP_URL` | none | `http://stubs:8080/idp/tier1/v2/` | Where nginx sends `/tier1/v2/` |
| `UI_API_BASE` | `/v1` | | API base the browser uses |
| `UI_IDP_BASE` | `/tier1/v2` | | Identity Provider base the browser uses |

The UI waits at most 75 seconds for an off-boarding answer. This is fixed in the code.

### 3.3 Store and certificates

| Variable | Meaning |
|---|---|
| `POSTGRES_PASSWORD` | Password of the database superuser `postgres` (from `.env`) |
| `OFFBOARDING_DB_PASSWORD`, `OFFBOARDING_DB_OWNER_PASSWORD` | Passwords of the application and owner roles, set by `postgres/init.sh` at first start |
| `CERT_PASSWORD` | Password of the generated key stores; passed to the backend as the key store and trust store password |

## 4. Health and metrics

All on the management port 8487. The API port does not serve them (it answers 401).

| Endpoint | Answer when healthy | Meaning |
|---|---|---|
| `GET /health/liveness` | 200 `{"status":"UP"}` | The process runs |
| `GET /health/readiness` | 200 `{"status":"UP"}` | The process runs and the store answers. Kafka is not part of readiness |
| `GET /metrics` | Prometheus text | All metrics |

Metrics of the service itself:

| Metric | Labels | Meaning |
|---|---|---|
| `offboarding_refused_requests_total` | `operation`, `status` | Refused calls (4xx and 5xx problems). Use it for the alert on refused calls (D113) |
| `offboarding_job_runs_total` | `job` (`expiry`, `recovery`, `outbox`) | Runs of each job on this instance |
| `offboarding_job_items_total` | `job` | Items handled by each job |
| `offboarding_job_failures_total` | `job` | Failed job runs. Appears only after the first failure |

Spring also exports the standard HTTP server, JVM and connection pool metrics.

The UI answers `GET /healthz` with `ok` on port 4733.

## 5. Logs

The backend writes one JSON line per event in the ECS format to standard output. Read them with `docker logs offb-factory-run1-backend-1`.

| Message | Level | When |
|---|---|---|
| `off-boarding attempt ended` | INFO | Every attempt that ends. The field `offboarding` holds the record |
| `off-boarding attempt recovered` | INFO | The recovery job closed an attempt |
| `call refused` | WARN | A refused call. Fields: `correlationId` (the `instance` of the problem answer), `operation`, `participantId`, `status`, `problemType`, `userId` |
| `unexpected error, correlation id {}` | ERROR | A 500 answer |
| `unexpected error after the Offboarding mark; attempt {} ends INTERRUPTED` | ERROR | An error after the mark |
| `end entry of attempt {} could not be written; the recovery job closes it` | ERROR | Store lost after changes |
| `unexpected error before the Offboarding mark` | ERROR | An error before any change (answer 500) |
| `start entry {} could not be closed as void; the recovery job will close it` | WARN | Store lost before changes |
| `store not available: {}` | WARN | The store cannot be reached |
| `lock release failed; it expires by itself` | WARN | The lock is freed after `lock-ttl` |
| `attempt {} found another successful end entry for the participant; recorded INTERRUPTED` | WARN | A second success for the same participant was prevented |
| `job {} failed: {}` | WARN | A job run failed, for example because Kafka is down |

To find the log line of a refused call, search for the UUID in the `instance` of the problem answer (`urn:uuid:<id>`).

Known limit: the attempt record in `off-boarding attempt ended` is one escaped JSON string in the field `offboarding`, not separate fields (Q108, OFFB-11/AC15). Parse the string to read it.

## 6. Background jobs

Three jobs run in every backend instance. Each run takes a PostgreSQL advisory lock, so only one instance runs a job at a time when several share the store. The first run starts 5 seconds after start.

| Job | Interval setting | What it does |
|---|---|---|
| Expiry | `expiry-job-interval` | Sets pending forced requests past `expiresAt` to EXPIRED. A forced request call also expires them first for its participant |
| Recovery | `recovery-job-interval` | Finds attempts with a start entry, no end entry and no live lock (up to 50 per run). It reads the participant's status from the Identity Provider and writes an end entry with `recovered: true`: OFFBOARDED gives COMPLETED (or FORCED), any other status INTERRUPTED. The counts are 0 because they are not known. It releases or drops the held e-mail. If the Identity Provider cannot be read, it tries again on the next run |
| E-mail relay | `outbox-relay-interval` | Publishes queued e-mails (up to 50 per run) to the topic `notifications`, key = attempt id, value `{"channel":"email","to":...,"subject":...,"message":...}`. Then marks them SENT and the attempt's `notification` reads SENT. Delivery is at least once |

## 7. Failure states and what to do

| State | How you see it | What to do |
|---|---|---|
| Attempt ended INTERRUPTED | Result INTERRUPTED; participant in status Offboarding; `failedRevocations` or `failedAccounts` above 0 | Find out why the Identity Provider or Users and Roles refused (logs, the neighbour). Then repeat the off-boarding (same call). The checks are not run again. Repeat until COMPLETED |
| Attempt interrupted by a crash (no end entry) | `getOffboarding` answers 404 for the attempt id; a later call answers 409 resourceInUse until the lock expires | Wait. The lock expires after `lock-ttl` (120 s) and the recovery job closes the attempt within one interval. The attempt then reads `recovered: true`. If its result is INTERRUPTED, repeat the off-boarding |
| Attempt ended STOPPED with NOT_POSSIBLE | A neighbour or agent did not answer in time, could not be trusted, or its breaker was open | Check the neighbour and the agent certificates. Wait at least `breaker-open` (60 s) and try again. If the participant can no longer answer, use the forced off-boarding (two operators) |
| 409 resourceInUse | Another attempt runs, or a forced request is pending | Wait for the attempt to end (at most 60 s, lock at most 120 s), or cancel the pending request |
| 503 dependencyUnavailable | The store, or the Identity Provider before any change, cannot be reached | Nothing changed. Restore the store or the Identity Provider and try again. Readiness includes the store, so it should report DOWN while the store is lost (not checked live) |
| Kafka down | Attempts complete with `notification` QUEUED; `offboarding_job_failures_total{job="outbox"}` rises; log `job outbox failed` | Restore Kafka. The relay sends the queued e-mails on its next run |
| Forced request expired | State EXPIRED | Ask an operator to request a new one after a new stopped attempt |
| Service does not start | Log names `OFFBOARDING_DATA_SPACE_NAME`, `OFFBOARDING_AUTHORITY_NAME` or `OFFBOARDING_AUTHORITY_CONTACT is not configured` | Set the three e-mail settings |
| Token refused (401) | Every call 401 | Check that the issuer, audience and JWKS settings match the realm. Access tokens of the test realm live 900 seconds |

The behaviour for a crash between changes and for a lost store after changes was not verified by the tests of run 1 (scenarios `@wip` and `@store-down` not run). See DOC-CHECK.md.

## 8. Stored data and backup

The store is the PostgreSQL database `offboarding` in the volume `pgdata`.

| Table | Holds | Changes |
|---|---|---|
| `offboarding_entry` | Attempt entries: START, END and VOID, each with the record as JSON | Insert only. The application role cannot update or delete |
| `participant_lock` | One lock per participant with its expiry | Inserted and deleted |
| `email_outbox` | One e-mail per attempt: HELD, QUEUED, SENT. Recipient and body are cleared once SENT | Updated |
| `forced_request` | Forced requests and their state | Updated |

Backup (as written in the build's `QUALITY.md`; the dump command was run once while writing this guide and produced a dump):

```
docker exec offb-factory-run1-postgres-1 pg_dump -U postgres -Fc offboarding > offboarding-$(date +%F).dump
```

Run it daily and keep the dumps 30 days, off the host (target: RPO 24 hours).

Restore (not exercised in run 1):

```
docker exec -i offb-factory-run1-postgres-1 pg_restore -U postgres -d offboarding --clean < offboarding-YYYY-MM-DD.dump
docker exec offb-factory-run1-postgres-1 psql -U postgres -d offboarding -c "SELECT count(*) FROM offboarding_entry WHERE kind='END'"
```

Compare the count with the one before the backup. Stop the backends during a restore.

`./stack.sh down` keeps the volume. `docker compose -p offb-factory-run1 down -v` deletes it and every recorded attempt with it.

## 9. Upgrade

1. Take a backup (section 8).
2. Build and start the new version with `./stack.sh down` and `./stack.sh up`. Running requests finish within 20 seconds of the stop.
3. At start the owner role runs the Flyway migrations in `backend/src/main/resources/db/migration` (now only `V1__init.sql`). A failed migration stops the start; restore the backup.
4. Run `./smoke.sh`.

Two backends can share one store (tested with `backend` and `backend-short`), so a rolling replacement of instances is possible in principle. Run 1 did not test a rolling upgrade.

The UI can be replaced alone with `./stack.sh ui-up`.

## 10. Known limits for operators

| Limit | Source |
|---|---|
| The attempt record in the log is one escaped string | REPORT failure 4, Q108 |
| No load test was run; response time and throughput targets (Q101, Q102) are not measured | REPORT section 5 |
| Restore was not exercised | Q104 |
| `audit-retention` has no effect | Code |
| A participant with more than 20 agents: only the first 20 are asked, and the contract check is NOT_POSSIBLE | R-008 |
| Kafka 4.1.1, PostgreSQL, WireMock and Keycloak images carry open HIGH and CRITICAL findings, accepted for a test stack | SECURITY-SCAN.md |
| The three images built here are tagged by version, not pinned by digest | DEVIATIONS.md |
| Test secrets are in `work/.env` | E110 |
