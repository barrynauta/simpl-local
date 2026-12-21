# Build log (run 9, 20 Dec 2026)

## Steps

1. Read the build profile, decisions (D1 to D67, E1 to E9, Q1 to Q7; D28 and D58 replaced), stories, functional
   specs, published OpenAPI files, interfaces and the reuse catalogue.
2. Maven multi-module build: `common`, `contract-manager`, `contract-ui` on Spring Boot 4.0.9, Java 21; versions
   pinned in the parent POM; Spotless, JaCoCo, PIT and CycloneDX configured.
3. Wrote the shared gate (check order D60/D63), problem answers (D27), keys (D50, D65) and JWT validation, the
   neighbour client with two breakers per neighbour (D62/D64), then the Contract Manager (domain, store with
   JdbcClient and Flyway, services, outbox and task worker, timeout job, controllers) and the UI backend.
4. Stack: compose project `cm-factory-run4`, images pinned by digest, health checks, CPU and memory limits,
   neighbour stubs in Python, realm import, store-down instance. `./stack.sh up` then `./smoke.sh`: passed.
5. Tests per layer: common (Spring Boot with a test controller, unit tests), contract-manager (full flows with
   Testcontainers Postgres and Kafka and the real stubs), contract-ui; domain unit tests for PIT.
6. Served OpenAPI 2.0.0 and AsyncAPI generated from the published files plus the decisions (`tools/openapi_v2.py`).
7. SBOM, Trivy filesystem and image scans, fixes, rescans. Fuzzing with Schemathesis, fixes, rerun.
8. Docs, TRACEABILITY.md (drafted by a helper agent from the inputs and the code, then checked), stack left running.

## Fix iterations (19)

| # | Problem | Fix |
|---|---|---|
| 1 | `common` did not compile (DataAccessException) | jdbc starter added to common |
| 2 | Offline Maven missed okio | ran online |
| 3 | MinIO SDK: `okhttp3.HttpUrl` not found (okhttp 5 multiplatform jar) | `okhttp-jvm` 5.2.1 added |
| 4 | `minio/minio` not pullable | Chainguard MinIO image |
| 5 | Postgres "directory not empty": a volume of another run had the same name | own volume names `*_run9`; the other volume was not touched |
| 6 | MinIO health check needed grep | bash test |
| 7 | Both services failed at start on an empty OTLP endpoint | endpoint block removed |
| 8 | Consumer validation retried forever (duplicate contractAgreementId on a one-instance two-sided flow) | adopt only a free id (G1); task worker gives up after 10 unexpected errors with back-off |
| 9 | Participant lookup never found the email: the client percent-encodes `:` in DIDs, the stub compared the raw path | stub decodes the path segment |
| 10 | Log lines with a problem were dropped: `correlationId` both in the MDC and as a key-value broke the ECS encoder | key-value removed (MDC already has it) |
| 11 | OTLP metrics push logged connection errors every minute | `management.otlp.metrics.export.enabled` false by default |
| 12 | Trivy fs: 9 distinct HIGH/CRITICAL in dependencies | versions raised (SECURITY-SCAN.md) |
| 13 | Own images kept old Alpine packages (cached `apk upgrade` layer); stubs image carried pip | rebuilt without cache; pip removed |
| 14 | Postgres: gosu still reported after replacing it (lower layer) | image flattened (`infra/postgres`) |
| 15 | After the Postgres container was replaced, the services used its old IP for about 30 s | JVM DNS cache 5 s |
| 16 | No `traceparent` on outgoing calls (Q7): `management.tracing.export.enabled=false` turned the tracer off | flag removed (no exporter exists without an endpoint); ObservationRegistry set on the client builder; test added |
| 17 | Fuzzing: `?=false` gave 500 (Tomcat InvalidParameterException) | 400 problem; test added |
| 18 | Fuzzing: NUL in the `resourceName` filter gave 500 (Postgres) | 400 for control characters in filters and NUL in JSON text; tests added |
| 19 | Keycloak 26.4 image: 105 findings | Keycloak 26.7.2 (40 findings); smoke passed |

Test-only corrections while writing the tests (wrong expectations, not product changes): consumer CREATED offers
time out in the UI backend, not in the Contract Manager (D15); a user action the role may not take is 409 (D7),
an inbound message from such a sender is 403 (D44); a VC must be generated before a stub is switched to failure;
ShedLock holds a job lock for at least one second.

## Final state

* `./mvnw verify`: green (Spotless, 60 tests, JaCoCo gates met); PIT 99 % and 100 % on the domain packages.
* `./stack.sh up`: all containers healthy; `./smoke.sh`: SMOKE PASSED; store-down check: 500; fuzzing: 0 failures.
* Trivy: 300 HIGH/CRITICAL before, 56 after, all 56 in Kafka and Keycloak product images (SECURITY-SCAN.md).
* Stack left running.

## Fix round 1 (20 Dec 2026)

- A credential of the wrong type (a user token on an API-key operation, an API key on a user operation) now gives 401 instead of 403 (D26, D24). A valid credential of the right type without scope or role stays 403 (D50). Fixed in GateFilter.authorise; CommonWebTest updated.
- Circuit breakers now move from OPEN to HALF_OPEN by themselves after the open time. Before, the signing task only read the breaker state and never made a call, so an open background breaker stayed open forever and automatic Provider signing (D18, D41) never ran again. Fixed in NeighbourClientFactory; new recovery test in NeighbourClientTest.
- mvnw clean verify: BUILD SUCCESS, 27 + 27 + 7 tests, line coverage 94.8 / 88.1 / 96.7 %. stack.sh up and smoke.sh pass.
