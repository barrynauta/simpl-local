# Quality

Measured on 6 Dec 2026 against the stack of this build.

## Quality targets

| Id | Target | How it is met | Evidence |
|---|---|---|---|
| Q101 | p95 3 s for offboardParticipant and confirm, 300 ms reads, 500 ms create and cancel | Parallel checks, bounded deadlines, token cache, indexed reads | Not measured by a load test in this build. smoke.sh and probe.py runs finish well under the targets, but that is no p95. |
| Q102 | 5 requests per second for 10 minutes | Stateless service, pool of 10 | Not measured (no load test run). |
| Q103 | Body 16 KiB, reason 20 to 2000, one pending forced request, pool 10, at most 20 agents, 1 CPU and 1 GiB | `RequestGate`, `TextRules`, partial unique index, Hikari 10, `Checks` max 20 agents, compose limits | probe.py (413, 400), DomainTest atMostTwentyAgentsAreAsked, IT |
| Q104 | 99.5 percent, RTO 4 h, RPO 24 h, daily dump | `docs/operations.md`; recovery job | Restore is tested by the suite (D125), not by own tests. |
| Q105 | Design load, stateless, two instances | State in PostgreSQL, job lock | Two backends run on one store in the stack. |
| Q106 | Line coverage 80 percent, mutation 60 percent on domain logic, static analysis without HIGH, complexity at most 10, methods at most 50 lines | Tests and gates in `backend/pom.xml` | Backend line coverage 85.7 percent over 38 tests (JaCoCo, `backend/target/site/jacoco/`). PIT on `domain`: 130 of 142 mutants killed, 91.5 percent (`backend/target/pit-reports/`). UI: 91.9 percent lines, 106 vitest tests. Static analysis and complexity were not measured. |
| Q107 | Graceful shutdown 20 s, recovery job, outbox at least once | `server.shutdown: graceful`, 20 s; recovery and relay jobs | IT recoveryClosesAnOpenAttemptFromTheStatusReadBack; Kafka restart during the stack run left the mail QUEUED, then SENT. Shutdown test is for the suite (D125). |
| Q108 | JSON logs with trace id, record under `offboarding`, metrics per operation, refused counter, job metrics | `logback-spring.xml`, `RecordLog`, `Problems`, `Jobs` | Checked in container logs; IT managementPortServesHealthMetricsAndTestClock. |

## NFRs

| NFR | Covered by |
|---|---|
| NFR-03 load test | Q101. Not run in this build. |
| NFR-04, NFR-05 limits | Q103 |
| NFR-06 availability and backup | Q104, `docs/operations.md` |
| NFR-07 recoverability | Q107 |
| NFR-08 observability | Q108 |
| NFR-09 maintainability | Q106 |
| NFR-12 scaling | Q105, `docs/operations.md` |

## Security

Trivy HIGH and CRITICAL after fixes: 0 in `trivy fs` on work/ and 0 in each own image (backend, ui, stubs, certgen). Third-party images keep upstream findings. Details and reasons in `SECURITY-SCAN.md`.

## Rules not applicable (D124)

SEC-12 and SEC-13 (Tier 1 gateway), CODE-45, ARCH-22, ARCH-23, OPS-17 and OPS-29 need the platform. They are not applicable to this stack-only build.
