# Build log

Run 7, 19 Dec 2026. Code writer step. Inputs read: `input/build.yaml`, `INTERFACES.md`, decisions (D1 to D63, E1 to E9, Q1 to Q7), glossary, both OpenAPI files, the 25 stories, the reuse catalogue. Nothing outside `build/` was read; no upstream source code was used.

## Sequence

1. Maven multi-module skeleton (`common`, `contract-manager`, `contract-ui`), Spring Boot 4.0.9, Java 21, versions pinned.
2. `common`: gate filter, problem details, correlation, outbound client with circuit breaker, JWT verification, JSON and HTML rules. 39 unit tests.
3. Contract Manager: domain, store, services, neighbours, jobs, web; Flyway schema.
4. Contract UI backend: store, client, service, timeout job, web.
5. Stack: Dockerfile (images pinned by digest), stubs, Keycloak realm, compose with health checks and limits, `stack.sh`, `smoke.sh`.
6. Integration tests with Testcontainers, domain unit tests, coverage, PIT.
7. Decided OpenAPI and AsyncAPI files (`api/build_openapi.py`), served by both services.
8. Fuzzing, Trivy scans and fixes, SBOM, backup and restore check, Q6 static checks.
9. Documentation.

## Fix iterations (14)

| # | Found by | Problem | Fix |
|---|---|---|---|
| 1 | build | Module build failed offline without the parent installed | build with `-am` |
| 2 | stack start | Contract Manager `application.yaml` written to the wrong folder | moved |
| 3 | image pull | `minio/minio` images not available | Chainguard MinIO, pinned digest (DEVIATIONS V8) |
| 4 | smoke.sh | 400 on the first call: DIDs with dots fail the D36 id pattern | participant id pattern (DEVIATIONS G1) |
| 5 | edge probes | Tomcat answered HTML 400 for `%2F` and `%00` in paths | JSON error valve, problem JSON everywhere |
| 6 | common tests | content type assertions ignored `;charset=UTF-8` | assertions use the media type prefix |
| 7 | integration tests | stub server matched routes in hash order, so per-test overrides were ignored | newest route wins |
| 8 | integration tests | **Bug**: establishment timeout job skipped every page after the first (cursor read after the update) | cursor captured before terminating |
| 9 | integration tests | a paused database made requests hang for 30 s or more | JDBC socket timeout 5 s, connect 2 s, in both services |
| 10 | integration tests | three test expectations contradicted decisions (txt upload allowed by D25, D41 leaves validation unchanged, FINALIZING after a FAILED validation) | tests corrected to the decisions |
| 11 | PIT | `{argLine}` placeholder broke the PIT run | explicit PIT argLine |
| 12 | fuzzing | decided spec less precise than the code (minLength, unknown fields, page maximum, reason rule, id and text patterns, UUID agreement ids) | generator updated, served files rebuilt |
| 13 | Trivy | 18 fs findings and 16 or 7 or 9 in our images | dependency overrides (MinIO 8.6.0 needs `okhttp-jvm`), gpg removed, pip removed, newer Kafka and Keycloak digests |
| 14 | Checkstyle | 11 methods over complexity 10 or 50 lines | extract-method refactors, Checkstyle bound to `verify` |

Also: MinIO had no health check; added one with bash (the image has no curl or grep).

## Finish line (last run)

* `./stack.sh up`: all 7 containers healthy (stubs, postgres, kafka, minio, keycloak, contract-ui, contract-manager). Store-down profile on 8599 checked: liveness 200, health 503, operations answer 500 problem JSON within about 2 s.
* `./smoke.sh`: SMOKE OK.
* `mvn verify`: BUILD SUCCESS; 39 + 76 + 6 tests; coverage 93.1 %, 93.7 %, 94.5 %; 0 Checkstyle violations.
* PIT domain: 99 %.
* Trivy fs: 18 before, 0 after. Images: see SECURITY-SCAN.md.
* The stack is left running.

## Black-box round 1 (19 Dec 2026, 14 failed scenarios)

* 11 scenarios: a credential of the wrong kind answered 403. D26 makes it a missing credential: 401. Fixed in the gate; 403 now also comes after the 406, 415, 413 and query checks (D28).
* Connector notification retries: a try stopped by an open circuit breaker used up an attempt, so a notification could give up without reaching the connector (D32). Now such a try is deferred and not counted, and notifications have their own breaker, separate from the request-path calls.
* Trace context: outbox tasks lost the request's trace id, so the connector notification started a new trace (E7, Q7). The task table stores the trace id (migration V2) and the worker restores it.
* Revocation on a non-active contract: not a build bug. The refused request sent nothing; the message in the journal came from the scenario's earlier accepted request (different correlation id).
* Own tests: 39 + 79 + 6 green, coverage 93.1 %, 93.8 %, 94.5 %.
