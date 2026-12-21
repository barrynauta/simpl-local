# Quality

Measured on 20 Dec 2026 with `./mvnw verify` (all green) and PIT 1.20.6.

## Q6 Maintainability

| Target | Result | Status |
|---|---|---|
| Line coverage at least 80 % per service (JaCoCo gate in every module, `coverage.minimum` 0.80) | contract-manager 88.1 %, contract-ui 96.7 % (231 of 239), common 94.7 % (522 of 551) | Met |
| Branch coverage (for information) | contract-manager 75.7 %, contract-ui 85.3 %, common 89.6 % | |
| Mutation score at least 60 % on the domain packages (PIT, threshold in the POMs) | contract-manager `domain`: 142 of 143 killed (99 %); contract-ui `domain`: 4 of 4 (100 %) | Met |
| Formatting CODE-01 (Spotless, Palantir Java Format 2.80.0) | `spotless:check` runs in `verify` | Met |
| Static analysis without HIGH findings | Compiler with warnings, Trivy (no HIGH in own code or dependencies after fixes). No SpotBugs, PMD or Sonar run | Partly: no dedicated static analyser was run |
| Cyclomatic complexity at most 10, methods at most 50 lines | Not measured by a tool. Known longer methods: `LifecycleRules.act` and `receive` (switch tables), `ManagerRoutes.routes` (route table) | Not verified |

The surviving mutant (`AvailableActions.of`, empty list returned when the caller cannot write) is equivalent:
that branch already returns an empty list.

## Tests

| Module | Tests | Kind |
|---|---|---|
| common | 26 | `CommonWebTest` (Spring Boot with a test controller: check order, problem answers, sizes, multipart, correlation id), `TextTest`, `SecurityTest` (real JWKS server, signed and tampered tokens), `NeighbourClientTest` (local HTTP server: timeouts, 5xx, connection refused, breaker opening) |
| contract-manager | 27 | `CounterpartyKeyTest` (D65), `ManagerFlowTest` (14 flows: full app, Testcontainers Postgres and Kafka, `stubs/stubs.py` as neighbours, in-test UI backend and JWKS), `DomainTest` (12, D7 table, D17 checks with the 60 s skew, D21) |
| contract-ui | 7 | `ContractUiTest` (Testcontainers Postgres, in-test Contract Manager and JWKS), `ContractOfferTest` |
| stack | `smoke.sh` | finish-line flow on the running stack |

## Robustness checks run on the stack

* Fuzzing with Schemathesis 4.36.4 (`not_a_server_error`, `unsupported_method`): published spec
  `contract-manager-be/openapi3-v1.yaml` with the connector key: 1011 cases, 0 failures; served 2.0.0 spec of the
  Contract Manager with a cm-writer token: 10093 cases, 0 failures; served UI backend spec: 12227 cases, 0 failures.
  Two 500s found on the way were fixed (malformed query string, NUL in a text filter); see BUILD-LOG.md.
* Store down (`./stack.sh store-down-up`, port 8599): every operation that needs the store answers 500 with a
  problem body; 401 still comes first; `/health` answers DOWN.
* Undeclared methods: 405 with `Allow`. Tampered token: 401. User without role: 403.

## Q1, Q2 Performance, Q3 Capacity, Q4 Reliability, Q5 Scaling, Q7 Observability

| Item | Status |
|---|---|
| Q1, Q2 response time and throughput | Not measured in this run (no load test was written). Design: bounded pools, keyset paging, indexes on the filter columns |
| Q3 limits | Enforced: page size 100, reason 1000, humanReadable 1 MiB, JSON 2 MiB, upload 10 MiB (400 or 413); CPU and memory limits on every container; Hikari pool 10; task pool 8; Tomcat threads 50 |
| Q4 availability, backup, restore | Graceful shutdown 25 s (compose stop grace 30 s); outbox keeps work across restarts; MinIO versioning on. Backup and WAL archiving are not automated: manual procedure in `docs/README.md` |
| Q5 stateless, one scheduler replica | Yes: state in Postgres, MinIO, Kafka; ShedLock for both timeout jobs; task claims with `FOR UPDATE SKIP LOCKED` |
| Q7 correlation id, metrics, trace context | Yes: `X-Correlation-Id` everywhere (logs, problem bodies, outgoing calls, Kafka header); Prometheus `http_server_requests` per operation plus custom counters registered at 0; `traceparent` on outgoing calls (asserted in `ManagerFlowTest`) |
