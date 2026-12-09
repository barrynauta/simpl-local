# Operations

## Availability, RTO and RPO (Q104, D157)

These values are provisional (decision D157, approved by the operator on 7 Dec 2026) until the owner sets them.

| Item | Target |
|---|---|
| Availability | 99.5 percent per month in working hours (Monday to Friday, 08:00 to 20:00 CET) |
| Recovery time objective (RTO) | 4 hours |
| Recovery point objective (RPO) | 24 hours |
| Backup | One daily logical dump of the PostgreSQL database, kept 30 days, stored outside the database host |

An attempt cut off by an outage is closed by the recovery job (AD-24), so a restart does not leave an attempt open. The backend container is healthy within 60 seconds of a start (E123). It has `restart: unless-stopped` and `stop_grace_period: 25s`. Graceful shutdown ends calls in flight within 20 s (Q107).

## Backup and restore (E122)

Backup and restore run as the schema owner role `offboarding_owner`, never as the application role `offboarding`. In the test stack the container is `offb-factory-run5-postgres-1`, the database is `offboarding` and the owner password is in `docker-compose.yml` (test value).

Backup (custom format, one file per day):

```
docker exec -e PGPASSWORD=offboarding-owner-pw offb-factory-run5-postgres-1 \
  pg_dump -U offboarding_owner -d offboarding -Fc -f /tmp/offboarding-$(date +%F).dump
docker cp offb-factory-run5-postgres-1:/tmp/offboarding-$(date +%F).dump ./backup/
```

Restore into the same database (the check of Q104: dump, drop, restore, compare the attempt count):

```
# 1. count before
docker exec -e PGPASSWORD=offboarding-owner-pw offb-factory-run5-postgres-1 \
  psql -U offboarding_owner -d offboarding -tAc "select count(*) from attempt_start"
# 2. stop writers
./stack.sh down   # or stop the backend containers only
# 3. drop and recreate the objects, then restore
docker exec -e PGPASSWORD=offboarding-owner-pw offb-factory-run5-postgres-1 \
  pg_restore -U offboarding_owner -d offboarding --clean --if-exists --no-owner --role=offboarding_owner \
  /tmp/offboarding-YYYY-MM-DD.dump
# 4. count after, it must equal the count before
```

`--clean --if-exists` drops the tables and recreates them. The grants of the roles `offboarding` and `offboarding_retention` come back with the dump because they are part of the schema. If the grants were lost, run the last DO block of `V1__offboarding.sql` again as the owner.

The dump holds the reason, user ids and the applicant e-mail address. Keep it with the same access limits as the database. Delete dumps after 30 days.

## Load statement (NFR-12, Q105)

Designed for 1,000 participants, 200 off-boarding attempts per year, at most 10 in one day, 5 concurrent operators and at most 20 agents per participant. The service is stateless (MACH-06): any instance serves any call. State, the lock and the outbox live in PostgreSQL, and jobs take a database lock, so more instances can run side by side. The test stack runs two backend instances (ports 8486 and 8484). It scales vertically through its resources: 1 vCPU and 1 GiB per container, at most 10 database connections, Tomcat 50 threads.

Response targets at the design load (Q101): offboardParticipant and confirmForcedOffboardingRequest at most 3 s (p95) for a participant with one agent and up to 5 credentials; getOffboarding and listForcedOffboardingRequests at most 300 ms; createForcedOffboardingRequest and cancelForcedOffboardingRequest at most 500 ms. Throughput (Q102): 5 requests per second for 10 minutes on one instance.

## Limits (Q103)

Body at most 16 KiB (413). Reason 20 to 2000 characters. One pending forced request per participant. At most 20 agents per attempt. Pool of 10 connections. Per-agent circuit breaker. Container limits 1 vCPU and 1 GiB.

## Jobs

Each job runs under a database lock or SKIP LOCKED (D140). In the stack the intervals are shortened to PT2S so the tests can see the effect.

| Job | Variable | Default | In the stack |
|---|---|---|---|
| expiry | OFFBOARDING_EXPIRY_JOB_INTERVAL | PT1M | PT2S |
| recovery | OFFBOARDING_RECOVERY_JOB_INTERVAL | PT1M | PT2S |
| outbox relay | OFFBOARDING_OUTBOX_RELAY_INTERVAL | PT5S | PT2S |
| retention | OFFBOARDING_RETENTION_JOB_INTERVAL | PT1H | PT1H (default) |

Audit retention is OFFBOARDING_AUDIT_RETENTION, default P10Y.

## Configuration

Every duration and limit is an environment variable in ISO 8601 form (E107). Main ones: OFFBOARDING_CALL_TIMEOUT PT10S, OFFBOARDING_RETRY_WAITS PT1S,PT2S, OFFBOARDING_CHECKS_DEADLINE PT30S, OFFBOARDING_CALL_DEADLINE PT60S, OFFBOARDING_LOCK_TTL PT120S, OFFBOARDING_BREAKER_FAILURES 5, OFFBOARDING_BREAKER_OPEN PT60S, OFFBOARDING_FORCED_REQUEST_EXPIRY_WORKING_DAYS 3, OFFBOARDING_FORCED_REQUEST_EXPIRY (unset), OFFBOARDING_TIME_ZONE Europe/Brussels. The second backend (port 8484) sets OFFBOARDING_FORCED_REQUEST_EXPIRY=PT20S and OFFBOARDING_LOCK_TTL=PT20S. The participants network is `PARTICIPANTS_SUBNET`, set to 198.18.5.0/24 in this stack (E118, see DEVIATIONS.md).

## Health and metrics

Management port 8081 (host 8487):

| Path | Meaning |
|---|---|
| `/health/liveness` | 200 while the process runs |
| `/health/readiness` | 200 when the store answers, else 503 |
| `/metrics` | Prometheus text |

Main metrics (names as scraped):

| Metric | Tags | Meaning |
|---|---|---|
| http_server_requests_seconds | operation, status | Duration and count per operation |
| offboarding_refused_requests_total | operation, status, reason | Refused calls (D144) |
| offboarding_attempts_total | result | Recorded attempts |
| offboarding_job_runs_total | job | Job runs (expiry, recovery, relay, retention) |
| offboarding_job_items_total | job | Items handled |
| offboarding_job_failures_total | job | Failed runs |

## Logs

Logs are structured JSON on standard output (Logstash encoder). Every line has `service`, `traceId`, `spanId` and `correlationId` (D127, D139). Every recorded attempt is logged as one line; the full attempt record is a nested object under the key `offboarding`:

```json
{
  "message": "off-boarding attempt recorded: offboardParticipant",
  "service": "offboarding-be",
  "correlationId": "6c1f...",
  "traceId": "4bf9...",
  "offboarding": {
    "id": "...", "result": "COMPLETED", "requestedBy": "...", "reason": "...",
    "checks": [], "revokedCredentials": 1, "disabledUserIds": []
  }
}
```

Every refused call is one line with `operation`, `method`, `participantId`, `status`, `problemType` and `userId`. Each job run writes under its own correlation id.

## Notices

One e-mail notice per attempt that ends COMPLETED or FORCED goes through the outbox to topic `notifications` (see `asyncapi.yaml`). The Notification Service and a mail server are not part of the stack.
