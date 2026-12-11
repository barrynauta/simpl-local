# Quality attributes

No quality decisions (Q decisions) exist for this build, so the defaults of the rules apply. Every
target below has a measurement or is marked "not measured" with the reason (NFR-13).

## Limits (NFR-04)

| Limit | Value | Beyond the limit |
|---|---|---|
| Upload size (multipart request and file) | 5 MB | 400 `badRequest` "The multipart request cannot be read or is too large." |
| Request header size | 16 KB | 400 problem (error page) |
| `pageSize` | 1 to 100; larger values are lowered to 100 | below 1: 400 |
| `page` | 1 or more; values beyond the long range count as the largest long | below 1: 400; beyond the last page: 200 empty (schemas), 404 (versions) |
| Name, resourceType | 3 to 64, `^[A-Z][a-zA-Z0-9]*$` | 400 |
| Title, description, changelog | 1 to 1000 characters | 400 |
| Webhook `targetUrl` | 2048 characters, http or https with a host | 400 |
| Webhook subscriptions | 10000 read per event | further ones are not served |
| Participants read for e-mails | 100 pages of 100 | rest not mailed, logged |
| Notification queue | 200 tasks, 2 to 4 threads | rejected task logged, API answer unchanged |
| Webhook delivery | 16 threads, queue 10000 | delivered on the request thread |
| Store calls | connect 2 s, query 10 s | 500 problem |
| Write lock wait | 30 s | 500 problem |
| Call rate | not limited in the component | Rate limiting belongs to the Tier 1 gateway (not run here), see DEVIATIONS.md |

## Resources (NFR-05)

Container limits (docker-compose.yml, measured use after the load test in brackets):

| Container | Memory | CPU | Measured |
|---|---|---|---|
| schema-manager-be | 768 MB (JVM heap 75%) | 1.5 | 256 MB |
| schema-manager-fe | 128 MB | 0.25 | 12 MB |
| fuseki | 768 MB | 1.0 | 201 MB |
| keycloak | 1 GB | 1.0 | 520 MB |
| apprise | 256 MB | 0.5 | 127 MB |
| mailpit, stubs | 128 MB each | 0.25 each | 14 MB, 20 MB |

All queries have LIMIT or are bounded by a key; all executors have bounded pools and queues.
The backend container runs read-only with a 64 MB `/tmp`.

## Performance (NFR-02, NFR-03)

Target (default, no decision): p95 below 500 ms for reads and below 2 s for writes at 8 concurrent
clients on a developer laptop, with no 5xx. Measured with `/tmp` load script (8 threads, local stack,
empty webhook list, Apple silicon, Docker Desktop):

| Operation | Requests | p50 ms | p95 ms | p99 ms | 5xx |
|---|---|---|---|---|---|
| POST /schemas | 40 | 249 | 314 | 348 | 0 |
| POST /schemas/{n}/versions | 40 | 222 | 274 | 275 | 0 |
| GET /schemas | 400 | 76 | 102 | 176 | 0 |
| GET /schemas/{n} | 400 | 22 | 82 | 89 | 0 |
| GET /schemas/{n}/versions | 400 | 12 | 68 | 78 | 0 |

Writes include the semantic validation and the synchronous webhook delivery. Each dead webhook
subscription can add up to about 6.5 s (3 attempts, 2 s connect timeout, backoff) or about 95 s
when a receiver accepts and never answers (30 s read timeout); deliveries run in parallel, so the
slowest receiver sets the delay, not their sum (D24).

## Design load and scaling (NFR-12)

Designed for one Governance Authority: tens of users, a few writes per minute, thousands of schemas
and versions. Reads scale with Fuseki. Writes are serialised by an in-process lock, so the backend
runs as one replica (DEVIATIONS.md, ARCH-07). The UI is stateless and can run with more replicas.

## Availability, recovery, backup (NFR-06)

| Item | Statement |
|---|---|
| Availability target | 99.5% per month during working hours (default for an administrative tool, not measured here). |
| RTO | 15 minutes: restart the containers, restore the last backup if the volume is lost. |
| RPO | 24 hours with a daily backup; the Fuseki TDB2 volume is durable between restarts. |
| Backup | `bash stack.sh backup [file]`: all quads of the dataset as N-Quads. |
| Restore | `bash stack.sh restore <file>`: drops all data and loads the file. |
| Tested | 10 Dec 2026 (06:3x CET): backup of 3 schemas (483 quads), one schema added (4), restore, 3 schemas again, the added schema 404, version content of a restored schema 200 (BUILD-LOG.md). |

## Health and shutdown (MACH-08, NFR-07)

- `GET /v1/actuator/health/liveness` (process) and `/readiness` (includes Fuseki): no token, used by
  the compose health check and the Helm probes. With the store down, readiness is 503 and liveness 200.
- Every container has a health check; the stack starts with `--wait`.
- Graceful shutdown: Tomcat stops accepting and finishes in-flight requests (20 s), executors wait
  for queued e-mails and deliveries (20 s), compose `stop_grace_period` 30 s. A write is one SPARQL
  update request, so a stop never leaves a half change.

## Observability (MSV-09, MSV-10, NFR-08)

- Logs: ECS JSON on stdout with fields (`correlationId`, `schemaName`, `status`, `webhookId`,
  `eventId`, ...), not escaped strings. Stack traces only in logs, never in responses.
- Correlation id: `X-Correlation-ID` is taken from the request when valid or generated, returned in
  the response, put on every log line and sent with webhook calls.
- Metrics: `GET /v1/actuator/prometheus` (admin role): `http_server_requests_seconds` per operation
  and status, JVM, executors. Trace context: Micrometer observation is on; no tracing backend in this stack.
- Security events: 401 and 403 are logged with method, path and reason, without token content.

## Maintainability (NFR-09)

| Measure | Result |
|---|---|
| Backend line coverage (JaCoCo, unit and integration) | 97.5% (1661 of 1703 lines), branch 87.7%; gate 80% in `mvn verify` (report `schema-manager-be/target/site/jacoco/`) |
| Backend tests | 113 (domain, validation, events, notification, store, API over HTTP with real Fuseki, faults, concurrency) |
| Backend mutation score (PIT, domain and validation) | 83% killed (125 of 150), test strength 94% |
| UI line coverage (Vitest v8) | 98.6% (485 of 492 lines), 77 tests |
| Formatters | Spotless Palantir checked in `verify`; Prettier check clean |
| Static analysis | Not run (no SonarQube server here); `sonar-project.properties` prepared |

## Accessibility (NFR-10)

PrimeVue components with labels, keyboard focus and ARIA roles. Not measured with an audit tool in
this build.
