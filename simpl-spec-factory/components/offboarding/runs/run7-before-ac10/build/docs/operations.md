# Operations

## Start, stop, check (test stack)
- `./stack.sh up` builds and starts everything and waits until all services are healthy. `./stack.sh down` removes the containers (named volumes stay).
- `./smoke.sh` runs the finish-line smoke; `./smoke.sh --recreate` also recreates the agents containers and runs it again (E119).
- `./stack.sh store-down-up` starts a backend whose store is unreachable on port 8489; `./stack.sh store-down-down` removes it.

## Health and metrics (port 8081, host 8487)
- `/health/liveness`: the process runs. `/health/readiness`: the process runs and the database answers.
- `/metrics` (Prometheus): `http_server_requests_seconds{operation=...}`, `offboarding_refused_requests_total{operation,status,reason}`, `offboarding_attempts_total{result}`, `offboarding_job_runs_total{job}`, `offboarding_job_items_total{job}`, `offboarding_job_failures_total{job}`.

## Logs
JSON lines on stdout, one object per event, with `timestamp` (microseconds, UTC), `level`, `logger`, `message`, `traceId`, `spanId`, `correlationId`, and for attempts the full record under `offboarding` with `event` offboardingAttempt. Refused calls log `event` refusedRequest with status and problem type.

## Jobs (ShedLock in PostgreSQL, one instance runs each job at a time)
| Job | Interval | Does |
|---|---|---|
| expiry | OFFBOARDING_EXPIRY_JOB_INTERVAL | marks forced requests past expiresAt as EXPIRED (reads also derive it) |
| recovery | OFFBOARDING_RECOVERY_JOB_INTERVAL | closes attempts without end entry whose lock is gone; least recently tried first |
| outbox relay | OFFBOARDING_OUTBOX_RELAY_INTERVAL | sends QUEUED e-mails to Kafka; least recently tried first |
| retention | OFFBOARDING_RETENTION_JOB_INTERVAL | purges attempts older than OFFBOARDING_AUDIT_RETENTION |

## Backup and restore (Q104)
Daily `pg_dump -Fc offboarding`, kept 30 days outside the database host. Restore with `pg_restore` into an empty database owned by the owner role, then start the service: Liquibase sees the change sets as applied. Open attempts after a restore are closed by the recovery job.

## Shutdown
Graceful within 20 s: calls in flight finish or time out as configured; the recovery job of any instance closes what is left.

## Common faults
| Symptom | Cause | Action |
|---|---|---|
| 503 dependencyUnavailable on every POST | database, IdP or token endpoint down | check readiness and the neighbour; the attempt is recorded or recovered |
| Check NOT_PERFORMED for an agent | agent unreachable, certificate not bound, breaker open | check the agent; a forced off-boarding may be requested |
| E-mail not received | outbox QUEUED, Kafka down | entries are retried by the relay; check `offboarding_job_failures_total{job="outbox"}` |
