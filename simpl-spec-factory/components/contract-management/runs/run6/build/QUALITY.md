# Quality

Measured on 18 Dec 2026 on the local stack (OrbStack on Apple silicon, container limits as in `docker-compose.yml`), stubs answering at once.

## Q6 Maintainability (blocking in `mvn verify`)

| Check | Target | Contract Manager | Contract UI backend |
|---|---|---|---|
| Line coverage (JaCoCo, gate) | at least 80% | 93.3% | 91.1% |
| Branch coverage | not set | 83.9% | 77.4% |
| Tests | | 111 | 15 |
| Mutation score (PIT, domain packages) | at least 60% | 90% (264 of 294) | 100% (11 of 11) |
| SpotBugs, effort Max, threshold Medium | no HIGH | 0 findings | 0 findings |
| PMD: cyclomatic complexity per method | at most 10 | 0 above | 0 above |
| PMD: method size (NCSS) | at most 50 | 0 above | 0 above |
| Formatting (Spotless, Palantir) | CODE-01 | check passes | check passes |

SpotBugs excludes `EI_EXPOSE_REP` and `EI_EXPOSE_REP2` (`backend/spotbugs-exclude.xml`): Spring injects shared beans by constructor, so these reports are all false.

Test layers: unit tests for the domain rules (D7 table row by row, D17 checks in order, state changes) and shared input rules; integration tests with Testcontainers PostgreSQL for every flow through HTTP, store, jobs and configuration; MinIO adapter against a real MinIO; jobs with a backlog of 230 (Contract Manager) and 210 (UI backend) items, larger than the page of 100, and one item that fails; the store paused in the middle of operation answers 500 and recovers.

Run: `cd backend && ./mvnw verify` (needs Docker for Testcontainers). Mutation: `./mvnw org.pitest:pitest-maven:mutationCoverage -Dtest='*Test'`.

## Q1, Q2, Q5 Performance and design load

Tool: `python3 tools/load.py <seconds> <rate>`. It seeds 10,000 usage contracts and 2,000 offers, runs 50 concurrent clients with 70% reads and 30% writes (connector existence checks), then removes the seed data.

Design load, 20 requests per second for 120 s (Q2 asks 10 minutes, DEVIATIONS 4): 2,400 requests, 0 errors.

| Operation | p95 | Q1 target |
|---|---|---|
| GET /usageContracts/{id} | 50 ms | below 300 ms |
| GET /usageContracts, size 20 over 10,000 | 29 ms | below 500 ms |
| GET /contractOffers/{id} | 19 ms | below 300 ms |
| GET /contractOffers, size 20 | 18 ms | below 500 ms |
| POST /agreements/{id}/search (write) | 36 ms | below 500 ms |
| PATCH /contractOffers/{id}/accept (5 dependency calls, 20 runs) | 240 ms (max) | below 2 s |

Stress, unthrottled for 30 s: 310 requests per second, 0 errors, p95 at most 800 ms. Before fix 14 of BUILD-LOG the same run gave 12% answers of 500.

Scaling (Q5): both services keep no session and no state in memory apart from post-commit notification retries (DEVIATIONS 3). Jobs take a ShedLock lock; lock time (`SCHEDULER_LOCK_AT_MOST_FOR`, PT2M production, PT20S test) is below the recovery time.

## Q3 Limits

Enforced and tested: page size 100 (400 above), reason 1000 characters, humanReadable 1 MiB, JSON body 2 MiB (413), upload 10 MiB (413). Containers have CPU and memory limits. Bounded pools: Hikari 10 connections with 2 s wait, executor 4 to 8 threads with a queue of 1000 and caller-runs backpressure, Tomcat defaults. JDBC socket timeout 5 s, so a hung store gives 500 and never a hanging request. Fuzzing (`python3 tools/fuzz.py`): 625 malformed requests over every operation of both OpenAPI files, 0 answers of 5xx.

## Q4 Reliability, backup and restore

- Graceful shutdown: `server.shutdown=graceful`, 30 s phase timeout, Compose `stop_grace_period` 35 s.
- Store down: `bash stack.sh store-down-up` starts a Contract Manager whose store is unreachable. Every operation answers the 500 problem within about 2 s; `/health` answers 503. Tested in `StoreDownIT` and in the UI backend tests by pausing PostgreSQL.
- Backup procedure (RPO 1 hour, RTO 4 hours):
  - PostgreSQL: daily `pg_dump -Fc` of each database plus continuous WAL archiving (`archive_mode=on`, `archive_command` to the backup store); restore with `pg_restore` into an empty database, then replay WAL to the wanted time.
  - MinIO: bucket versioning is on (set by the service at first use); daily `mc mirror --preserve` of `contract-clause-documents` to a second location.
- Restore test: `bash tools/backup-restore.sh` dumps the Contract Manager database, restores it into an empty database and compares the usage contracts and the Contract Clause document metadata. Result: `restore check: OK`.

## Q7 Observability

- Correlation id: `X-Correlation-Id` taken (pattern `[A-Za-z0-9-]{1,64}`) or created, returned, logged on every line, sent on every outgoing call and in the CloudEvent extension `correlationid`.
- Trace context: W3C `traceparent` on every outgoing call (seen in the stub records).
- Logs: JSON (Logstash layout); business ids as fields (`contractNegotiationId`, `contractAgreementId`, `operation`, `status`, `problemType`).
- Metrics at `/actuator/prometheus`: HTTP rate, errors and duration per operation (`http_server_requests_seconds`), `contract_validation_results`, `contract_lifecycle_actions`, `contract_connector_notifications`, registered at 0 at start.
