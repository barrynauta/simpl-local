# Quality

Rules D124 and D158 do not apply to this build (as the brief says).

## Own tests
- Backend: 77 JUnit tests (`mvn verify`, green). Integration tests use Testcontainers PostgreSQL 16 with the real roles and Liquibase schema (E125), not H2. JaCoCo line coverage, checked per package at 80 % minimum in the verify phase:
  client 99.2 %, config 99.5 %, domain 99.2 %, jobs 100 %, observability 100 %, service 99.8 %, store 100 %, web 99.0 %; total 99.5 % of 2,030 lines.
- PIT 1.20.6 on `domain` and `service`: 407 mutants, 391 killed, 2 timed out, 14 survived. Score 96.6 % (domain 99.3 %, service 94.9 %). Q106 asks for 60 % or more on the domain logic.
- UI: 148 Jest tests, line coverage 98.44 %, axe checks in Jest.
- Regression tests: REG-001 (microseconds; ServiceStepsTest, ServiceFlowTest, ApiIntegrationTest), REG-002 (recovered=true in the logged record; ServiceStepsTest, ObservabilityTest), REG-004 (multipart without boundary on GET; ApiIntegrationTest), REG-005 (every open attempt gets its turn; ServiceStepsTest). REG-003 is covered by the UI axe test of the status filter toggle (its chevron is `aria-hidden`).

## NFR table
| Quality target (NFR) | How measured | Result |
|---|---|---|
| Q101 response time | 30 sequential off-boardings (one agent, one credential, one account) and 30 reads against the running stack; stubs answer at once, not in 100 ms, so these are lower bounds | POST median 38 ms, p95 56 ms, max 886 ms (first call); GET p95 8 ms. Target 3 s: met under these conditions. Not measured at the design load of Q105. |
| Q102 throughput (5 rps for 10 min) | Not measured | Not measured. |
| Q103 limits (NFR-04, NFR-05) | Tests and probes: 16 KiB body gives 413, reason 20 to 2000, one pending forced request (unique index), Hikari pool 10, at most 20 agents, response size limit, breaker 5 failures / 60 s | Met in tests. |
| Q104 availability, backup (NFR-06) | Procedure in docs/operations.md; store-down backend gives 503 in problem form | Backup and restore described, not rehearsed. 99.5 % availability not measured. |
| Q105 design load, stateless (NFR-12) | Two backends (8486, 8484) share store, lock and jobs (ShedLock) | Works in the stack; load not measured. |
| Q106 maintainability (NFR-09) | JaCoCo, PIT, method length script (none over 50 lines), Spotless | Coverage 99.5 %, PIT 96.6 %. Cyclomatic complexity not measured with a tool. |
| Q107 recoverability, shutdown (NFR-07) | Recovery tests with real PostgreSQL; graceful shutdown 20 s configured; outbox retried after restart | Met in tests; the crash case was not run on the live stack. |
| Q108 observability (NFR-08) | Live logs and /metrics checked | JSON lines with traceId, spanId, correlationId; full attempt record under `offboarding`; metrics per operation, refused-call counter, job counters. |
| NFR-10 accessibility | axe in Jest (UI) | No violations in the tested screens. |
| NFR-13 this table | | Present. |
| Security | Trivy, see SECURITY-SCAN.md | Own images: 0 HIGH, 0 CRITICAL. |
