# Operations

## Availability, RTO and RPO (provisional, D157)

Until the owner sets them: availability 99.5 % per month in working hours (Monday to Friday, 08:00 to 20:00 CET),
recovery time objective 4 hours, recovery point objective 24 hours.

## Backup and restore (Q104, E122)

A daily logical dump as the schema owner, kept 30 days outside the database host:

    docker exec offb-factory-run8-postgres-1 pg_dump -U offboarding_owner -d offboarding -Fc > offboarding-$(date +%F).dump

Restore into an empty database, then compare the attempt count:

    docker exec -i offb-factory-run8-postgres-1 pg_restore -U offboarding_owner -d offboarding --clean --if-exists < offboarding-YYYY-MM-DD.dump
    docker exec offb-factory-run8-postgres-1 psql -U offboarding_owner -d offboarding -c 'SELECT count(*) FROM attempt_start'

An attempt cut off by an outage is closed by the recovery job after the lock expiry plus one job interval (AD-24).

## Load statement (NFR-12, Q105)

Design load: 1,000 participants, 200 attempts a year, at most 10 a day, 5 concurrent operators, at most 20 agents per
participant. One instance with 1 vCPU and 1 GiB. Stateless: two instances (backend and backend-short) share the
store; jobs take a database lock (ShedLock).

## Limits (Q103)

Body 16 KiB, reason 20 to 2000 characters, one pending forced request per participant, database pool 10, at most 20
agents and the Catalogue in parallel per attempt (pool of 32 check threads), Tomcat 64 threads, call timeout 10 s,
retry waits 1 s and 2 s, checks deadline 30 s, call deadline 60 s, lock TTL 120 s, breaker 5 failures then 60 s open.

## Shutdown and restart (Q107)

Graceful shutdown (server.shutdown graceful, stop_grace_period 25 s). The backend is healthy within 60 s of a start
(smoke.sh measures it). The relay publishes every released outbox entry after a restart, at least once.

## Configuration

All settings are environment variables OFFBOARDING_* (see application.yaml). Secrets have no default, so the service
does not start without them (MACH-07): OFFBOARDING_DB_PASSWORD, OFFBOARDING_DB_OWNER_PASSWORD,
OFFBOARDING_DB_RETENTION_PASSWORD, OFFBOARDING_CLIENT_SECRET and the SSL bundle "agents"
(SPRING_SSL_BUNDLE_PEM_AGENTS_*). stack.sh generates them at the first start and keeps them only in the container
environment.
