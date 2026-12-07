# Quality targets

| Target | How the build meets it | Measured |
|---|---|---|
| Q101 response time | Reads hit one indexed table; offboarding calls neighbours in parallel; timeouts bound every call | Not load tested. Smoke main flow on the local stack: about 0.5 s (requestedAt to finishedAt 0.52 s) |
| Q102 throughput | Virtual threads, pool of 10 DB connections | Not measured |
| Q103 limits | Body 16 KiB (413), reason 20 to 2000, at most 100 items per list, one pending request per participant (unique index), 10 s per call, retries 1 s and 2 s, checks 30 s, call 60 s, lock 120 s, breaker 5 failures and 60 s, pool 10, at most 20 agents asked per attempt (more gives NOT_POSSIBLE), container limits 1 vCPU and 1 GiB for each backend | 413 and 406 checked by hand and in tests |
| Q104 availability, backup | Backup: `docker exec offb-factory-run1-postgres-1 pg_dump -U postgres -Fc offboarding > offboarding-$(date +%F).dump` daily, kept 30 days outside the host. Restore: `pg_restore -U postgres -d offboarding --clean` then compare `SELECT count(*) FROM offboarding_entry WHERE kind='END'` | Restore not exercised in this run |
| Q105 scaling | Stateless; lock, outbox and jobs in PostgreSQL; two backends share the store (backend, backend-short) | Both run on the stack |
| Q106 maintainability | Line coverage target 80 percent | 75.6 percent line coverage (JaCoCo, reports/jacoco). Below target: AgentClient TLS paths are covered only by the stack. No mutation testing or static analysis run |
| Q107 shutdown, recovery | server.shutdown=graceful, 20 s phase timeout, stop_grace_period 25 s; recovery job every 2 s on the stack closes start entries whose lock is gone or expired; outbox at least once | Recovery path not exercised by an own test |
| Q108 observability | ECS JSON logs; correlation id in every refusal line and in problem instance; full attempt record in the log line; Prometheus metrics on 8487 (http server metrics per URI, offboarding_refused_requests_total, offboarding_job_runs_total, offboarding_job_items_total, offboarding_job_failures_total) | Checked on the stack |

Health: liveness `/health/liveness`, readiness `/health/readiness` (includes the database). The store-down backend reports readiness without the database so it can start.
