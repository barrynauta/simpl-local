# Operations

## Start and stop

- `bash stack.sh up` runs `docker compose up -d --build --wait`. Every service has a health check.
- `bash stack.sh down` removes the stack and its volumes. `bash stack.sh images` lists the images.
- `bash stack.sh store-down-up` and `store-down-down` start and remove the backend with an unreachable store (port 8489).
- `bash smoke.sh` runs the finish-line smoke test.

## Health and metrics (management port 8487)

- `/health/liveness`, `/health/readiness` (includes the database), `/metrics` (Prometheus).
- Metrics: `http_server_requests_seconds{operation}`, `offboarding_attempts{result}`, `offboarding_refused_calls{reason}`, `offboarding_job_runs|items|failures{job}`, resilience4j breaker state.

## Logs

JSON on stdout (logstash encoder). Each line has timestamp, level, logger, correlationId, traceId, spanId. Call lines carry a nested `call` object; attempt lines carry a nested `offboarding` object (the API representation).

## Configuration

All `OFFBOARDING_*` variables of E107 with the specs' defaults (see `backend/src/main/resources/application.yml`). The service refuses to start, and logs the missing names, when OFFBOARDING_DATA_SPACE_NAME, OFFBOARDING_AUTHORITY_NAME or OFFBOARDING_AUTHORITY_CONTACT is empty (OFFB-12/AC11). Secrets come from the environment and mounted files only.

## Recovery

- Backend crash during an attempt: the recovery job closes the attempt after the lock TTL (120 s) from the participant status it reads.
- Kafka down: notices stay QUEUED in the outbox and are sent when Kafka is back.
- Store down: calls answer 503; the service stays live.
- Availability target and RTO or RPO are not set by the specs; the store is the only state (back it up with pg_dump; RPO is the backup interval).
