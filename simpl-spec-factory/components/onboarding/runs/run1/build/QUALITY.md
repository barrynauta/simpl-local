# Quality

How the build meets quality decisions Q1 to Q8, with the limits, container limits, health and shutdown, observability,
backup and restore, and the measurements taken in this build.

## Summary

| Decision | Status | Evidence |
|---|---|---|
| Q1 Response time | Not proven | No load test at design load. Single-machine measurement below is far under the targets but uses a small data set. |
| Q2 Throughput | Not proven | No 10-minute load test. |
| Q3 Limits and bounded resources | Met | Limits enforced in code and tested (`ApiConventionsIT`, `RequestLifecycleIT`); fuzzing found no 5xx. |
| Q4 Availability, recovery, backup | Backup and restore met and tested; availability not measurable in a build | `scripts/backup.sh`, `scripts/restore.sh`, test below. |
| Q5 Design load and scaling | Design met; scaling not load-tested | Stateless service, state in PostgreSQL and Keycloak; jobs under a PostgreSQL advisory lock. |
| Q6 Maintainability | Met | Line coverage 88.4 %, mutation score 91.2 % on the domain, PMD clean (complexity at most 10, methods at most 50 statements). |
| Q7 Recoverability and shutdown | Met in design; shutdown tested by restarts | Graceful shutdown 20 s; stuck-evaluation job; jobs commit per item. |
| Q8 Observability | Met | JSON logs with trace id, per-operation HTTP metrics, job metrics. |

## Q3 Limits

| Limit | Value | Beyond the limit |
|---|---|---|
| Request body | 15 MiB (`ONBOARDING_MAX_BODY_BYTES` default 15728640) | 413 payloadTooLarge |
| Document | 10 MiB (`ONBOARDING_MAX_DOCUMENT_BYTES`) | 413 payloadTooLarge |
| Page size | default 10, at most 100 | 400 invalidInput |
| Page number | any; a page past the last (also past the 32-bit offset) is empty | 200, empty list |
| Arrays and texts | D16 limits (for example 100 rules in a bulk update, composite rules 2 to 10 children, depth 3) | 400 invalidInput |
| Requests per applicant | 10 (`ONBOARDING_MAX_REQUESTS_PER_APPLICANT`) | 409 limitReached |
| Submits per request | 20 (`ONBOARDING_MAX_SUBMISSIONS_PER_REQUEST`) | 409 limitReached |
| Evaluation timeout | 15 min (`ONBOARDING_EVALUATION_TIMEOUT`) | rule FAULT, request recovered by the stuck job |
| Dependency calls | connect 2 s, read 5 s, 2 retries for idempotent calls, circuit breaker (D23) | 504 dependencyTimeout or 503 dependencyUnavailable |
| Database pool | Hikari, at most 20 connections, connection timeout 2 s | 503 dependencyUnavailable |
| Evaluation worker pool | 8 threads, queue 1,000 | queue full: the request stays in evaluation and the stuck job picks it up |
| Mail worker pool | 2 threads, queue 1,000 | mail failure is logged; the business change is kept |
| Unknown or undeclared methods | | 405 with Allow |

## Container limits

| Service | CPU | Memory | Health check |
|---|---|---|---|
| backend (`onboarding-be`) | 1 | 1 GiB (JVM at most 70 % of it) | management port 8081 `/health/readiness` |
| backend-store-down (profile `store-down`) | 1 | 1 GiB | `/health/liveness` |
| ui (nginx-unprivileged) | 0.5 | 128 MiB | `/healthz` |
| postgres | 1 | 512 MiB | `pg_isready` |
| keycloak | 2 | 1.5 GiB | `/health/ready` on 9000 |
| wiremock | 1 | 512 MiB | `/__admin/health` |
| mailpit | 0.5 | 128 MiB | `mailpit readyz` |

Every base image is pinned by digest; the backend and UI run as non-root users.

## Q7 Health and graceful shutdown

- Liveness `/health/liveness` (process state only) and readiness `/health/readiness` (state and database) on the
  management port 8081, mapped to host port 8397.
- `server.shutdown: graceful`, `spring.lifecycle.timeout-per-shutdown-phase: 20s`; Compose `stop_grace_period: 25s`.
  New calls during shutdown are refused; in-flight calls finish. The worker pools wait up to 15 s for their tasks.
- An evaluation cut off by a restart stays in EVALUATING; the stuck-evaluation job (interval 5 min) recovers it after
  the evaluation timeout. Every job handles one item per transaction, so a run never leaves a half-done change.
- Jobs take a PostgreSQL advisory lock (`pg_try_advisory_lock`), so with several replicas each run happens once.
- With the database unreachable (`./stack.sh store-down-up`, port 8399), store operations answer 503
  dependencyUnavailable; GET /participantTypes and GET /info/version still answer 200; the process stays alive.

## Q8 Observability

- Logs: one JSON object per line (`JsonLineFormatter`) with timestamp, level, logger, thread, trace id and span id.
  Business events (created, status changed, approved, deleted, access denied, rule and template changes) go to the
  `business` logger with fixed field names. No tokens, document content or passwords are logged.
- Tracing: W3C `traceparent` read or created (Micrometer Tracing with Brave), passed on every outgoing call (D30).
- Metrics on `/metrics` (Prometheus format) on port 8081: `http_server_requests_seconds` per method, URI template and
  status (rate, errors, duration); JVM, Hikari pool and executor metrics; job metrics `onboarding_job_runs_total`,
  `onboarding_job_items_total`, `onboarding_job_failures_total` per job, and the `onboarding.job` observation timer.

## Q4 Backup and restore

- `scripts/backup.sh [dir]`: `pg_dump -Fc` through the postgres container into `dir` (default `./backups`, meant to be
  a mount outside the database host); files older than 30 days are deleted. Run it daily (cron or a scheduler).
- `scripts/restore.sh <file>`: stops the backend, drops and recreates the database, restores the dump, starts the
  backend and waits for readiness.
- Test done in this build: 5 requests with 5 documents (362 bytes in total) in the store; backup; database dropped;
  restore; request count 5 and the 5 documents (362 bytes in total) matched after the restore.
- RPO 24 hours follows from the daily dump; RTO 4 hours is met by the restore time (seconds at this size).
- Keycloak data is backed up by its own deployment (Q4).

## Q6 Maintainability (own measurements)

| Measure | Target | Result |
|---|---|---|
| Line coverage (JaCoCo, unit and integration tests) | at least 80 % | 88.4 % (2,956 of 3,345 lines); branch coverage 65.3 % |
| Mutation score on the domain package (PIT 1.20.4) | at least 60 % | 91.2 % (160 mutations) |
| Static analysis (PMD 7.17, `config/pmd-ruleset.xml`: security, error-prone, complexity, size) | no HIGH findings | 0 findings of any priority; the build fails on any finding |
| Cyclomatic complexity per method | at most 10 | met (PMD CyclomaticComplexity, report level 11) |
| Method length | at most 50 lines | met as at most 50 statements (PMD NcssCount) |
| Formatting | | Spotless with Palantir Java Format, checked in `mvn verify`; Prettier check in the UI image build |

Tests: 87 (69 unit tests of the domain rules, 18 integration tests with PostgreSQL in Testcontainers, in-process
WireMock and MockMvc). Reports: `reports/jacoco/`, `reports/pit/`, `reports/pmd.xml`.

## Robustness (fuzzing)

Schemathesis 4.34.4 against the running stack, checks `not_a_server_error` and `unsupported_method`, on onboarding v1
(as manager1 and as notary1) and tier1 v2 (as applicant2). Final run: 93,551 generated cases, 0 failures. Earlier runs
found 6 defects, all fixed (BUILD-LOG.md). Outputs in `reports/fuzz/`.

## Own measurements (Q1, Q2 indication only)

`scripts/measure.sh 200` on a MacBook (Docker, the limits above), 200 calls per operation, sequential (1) and 10 in
parallel; store with few requests. Output in `reports/measurements.txt`.

| Operation | Parallel | p50 ms | p95 ms | p99 ms | 5xx |
|---|---|---|---|---|---|
| GET /v1/participantTypes | 1 | 1.4 | 1.7 | 2.1 | 0 |
| GET /v1/mimeTypes (size 50) | 1 | 1.3 | 3.5 | 6.1 | 0 |
| GET /v1/onboardingRequests (notary, size 50) | 1 | 2.3 | 3.4 | 4.5 | 0 |
| GET /v1/participantTypes | 10 | 1.0 | 2.5 | 4.6 | 0 |
| GET /v1/mimeTypes (size 50) | 10 | 1.9 | 56.2 | 59.4 | 0 |
| GET /v1/onboardingRequests (notary, size 50) | 10 | 1.9 | 48.8 | 51.9 | 0 |

Resource use after the measurement (`docker stats`): backend 380 MiB of 1 GiB, PostgreSQL 32 MiB, Keycloak 542 MiB,
WireMock 124 MiB, UI 14 MiB, Mailpit 10 MiB.

What this does not show: behaviour with 10,000 requests in the store, write and upload latency, dependency calls at
100 ms, 20 requests per second for 10 minutes, and two replicas. A load test (NFR-03) is still needed for Q1 and Q2.
