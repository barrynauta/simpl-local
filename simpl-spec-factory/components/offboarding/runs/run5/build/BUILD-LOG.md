# Build log

Short, in order. No clock times are recorded here.

1. The stack was written: docker-compose, `stack.sh`, `smoke.sh`, certgen, Keycloak realms, PostgreSQL init, WireMock stubs and agents, the backend and the UI.
2. First `./stack.sh up` failed. `TokenValidator` had two constructors and Spring could not choose one. Fixed by marking the constructor that takes `Settings` with `@Autowired`.
3. Second start: all containers healthy.
4. `./smoke.sh` passed (201 COMPLETED for operator1, 403 for other1, 401 without a token).
5. The agents container was recreated after the stack was up (E119), and `./smoke.sh` passed again.
6. An edge probe against port 8486 showed: 405 with an `Allow` header for DELETE, PUT, PATCH, TRACE and OPTIONS; 415 for a wrong Content-Type; 413 for a body above 16 KiB; 400 with `application/problem+json` for a bad body; and 200 for `GET /v1/openapi.yaml`.
7. The documents were written: `docs/`, TRACEABILITY.md, REUSE.md, QUALITY.md, DEVIATIONS.md and this log.

## Tests

`mvn -B verify` is green: 60 tests, 0 failures. JaCoCo line coverage is 80.6% (329 of 1694 lines missed); the check is set at 80%. The report is in backend/target/site/jacoco. Test classes: DomainRulesTest, WebUnitTest, SupportUnitTest, StoreTest (Testcontainers Postgres), ApiTest (full Spring Boot on a random port with WireMock). The tests found one bug: Tomcat's own error valve answered before ProblemErrorValve, so Tomcat-level 400 answers were HTML. Fixed by setting the host error report valve class. AgentClient has the lowest coverage (mTLS calls are only exercised by the stack). The UI has 64 tests (Vitest, axe-core), 82% line coverage. After the docs review, the recovery job was changed to close attempts once the lock TTL has passed when the TTL is shorter than the call deadline (second backend). The sbom files are in sbom/ (CycloneDX for the backend from Maven, for the UI from Trivy).

Other runtime checks: clean start from empty volumes with `docker compose up -d --build --wait` took 43 s. certgen became a one-shot dependency so the bare compose command works. A 600-request fuzz run gave no 5xx (405, 404, 401, 400, 406, 415 and 200 only). The store-down backend on 8489 answers 503 dependencyUnavailable. The notice reached Kafka topic `notifications` with eventId and correlationId headers.

## Security scan

See SECURITY-SCAN.md. Before: fs 3 HIGH, backend 12 HIGH, UI 1 CRITICAL and 70 HIGH, stubs 30 HIGH, agents TLS nginx 1 CRITICAL and 71 HIGH. After: 0 on all of these. Open: third-party test images (Kafka, Keycloak, Postgres, WireMock agents), with reasons.
