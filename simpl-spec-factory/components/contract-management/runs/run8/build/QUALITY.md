# Quality (Q1 to Q7)

Measured on 19 Dec 2026 on one Mac (OrbStack), test stack of `docker-compose.yml`, stubs answering at once.

| Id | Target | Result | How measured | Status |
|---|---|---|---|---|
| Q1 | p95 under 300 ms for single reads; list size 20 over 10,000 contracts under 500 ms; at 50 concurrent users | details p95 103.7 ms; list size 20 p95 171.6 ms; filtered list p95 193.0 ms; UI list p95 86.3 ms | `tools/load.py`, 50 workers, 45 s, 10,000 stored usage contracts (removed afterwards); `reports/load-measurement.txt` | met for reads; writes and PATCH accept not load tested (single calls in smoke and tests stay far below 500 ms and 2 s) |
| Q2 | 20 req/s mixed for 10 min, errors under 1% | 1,061 req/s read traffic for 45 s, 0 errors | same run | met for reads at 50 times the target rate; the 10-minute mixed run with 30% writes was not run (time) |
| Q3 | limits enforced with 400 or 413 | page size over 100: 400; reason over 1000: 400; humanReadable over 1 MiB: 400; JSON body over 2 MiB: 413; upload over 10 MiB: 413 | GateIT, LifecycleIT, DocumentIT, ContractUiIT | met |
| Q3 | container and pool limits | every container has CPU and memory limits (CM 1 CPU / 1 GiB, UI 1 CPU / 768 MiB, see compose); Hikari pool 10; Tomcat 50 threads, accept queue 100; task pool bounded (4 workers, bounded queue); page size 100 | compose, application.yaml | met |
| Q4 | availability 99.5%, RTO 4 h, RPO 1 h, backup and restore, graceful shutdown in 30 s | backup and restore scripts run end to end (`ops/backup.sh`, `ops/restore.sh`), smoke green after restore; WAL archiving every 300 s (RPO well under 1 h); MinIO bucket versioning on; graceful shutdown measured 0.7 s (`Graceful shutdown complete` in the log), stop grace 30 s | manual run | met; availability is a deployment figure and not measurable here |
| Q5 | stateless, horizontal scaling, one scheduler at a time | no in-memory session; outbox claims with `SKIP LOCKED` and a lease; both timeout jobs under a PostgreSQL advisory lock | code, JobsIT | met by design; not run with two replicas |
| Q6 | line coverage 80% per service | Contract Manager 87.5%, Contract UI backend 93.8% (own classes; JaCoCo check fails the build under 80%) | `./mvnw verify` | met |
| Q6 | PIT 60% on domain packages | Contract Manager domain 119 of 119 mutants killed (100%), UI domain 5 of 5 (100%) | `pitest-maven` | met |
| Q6 | static analysis, complexity at most 10, methods at most 50 lines, Spotless Palantir | Spotless check bound to `verify` and green; Trivy without open fixable library findings; complexity and method length were not measured with a tool | | partly measured |
| Q7 | correlation id everywhere, Prometheus metrics per operation, traceparent | `X-Correlation-Id` taken or generated, returned, in problems, logs, outgoing calls and Kafka headers; `http_server_requests_seconds` per route plus three business counters registered at 0; W3C trace context through Micrometer Tracing | GateIT, manual check of `/actuator/prometheus` and logs | met |

## Health

`GET /health` (and under the base path) without credentials: `{"status":"UP","groups":["liveness","readiness"],...}`. Readiness checks the database connection; with the store down the answer is 503 with `DOWN`. No details, no CORS headers (D52).

## Resilience behaviour

| Dependency | Timeout | Retries | When down |
|---|---|---|---|
| PostgreSQL | connection 3 s, socket 5 s | none | 500 "The data store is unavailable"; health 503 |
| Connector, counter-party, VC Issuer, Signer, wallet, consent, participants, UI backend, Contract Manager | connect 2 s, read 5 s (test 5 s) | background tasks 1 s, 2 s, 4 s until the deadline | request path: 500 with "<neighbour> unavailable"; breaker open after 50% of 10 failures, open 5 s in the test profile |
| Consent Management | as above | none | details answered without the consent assertion (graceful degradation) |
| Kafka | 30 s delivery | task retries | email counted as failed, logged |
| MinIO | SDK timeouts | none | 500 "Document storage unavailable" |

## Limits of this measurement

* One machine, stubs without latency, no gateway in front.
* No soak test, no two-replica run, no load test of the write paths.
