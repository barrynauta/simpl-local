# QUALITY

## Quality decisions

| Id | Target | How this build meets it | Status |
|---|---|---|---|
| Q101 | p95: offboard and confirm 3 s, reads 300 ms, create and cancel 500 ms | Checks in parallel, one token exchange, bounded pools. Not load-tested in this run. | Not measured |
| Q102 | 5 req/s for 10 minutes | Stateless, pool 10, Tomcat 64 threads. Not load-tested in this run. | Not measured |
| Q103 | Limits | 16 KiB body (413), reason 20 to 2000, one pending request (unique index), E107 time limits, breaker per agent, pool 10, at most 20 agents in parallel, container 1 vCPU and 1 GiB | Met (config and tests) |
| Q104 | 99.5 %, RTO 4 h, RPO 24 h, daily dump | docs/operations.md (dump and restore as owner) | Documented, provisional (D157) |
| Q105 | Design load, stateless, two instances | backend and backend-short share the store; ShedLock | Met |
| Q106 | Line coverage at least 80 %; mutation score at least 60 % on the domain | JaCoCo 84.5 % lines (gate at verify); PIT on domain: 82 % mutation score (138 of 168 killed), 79 % line coverage of mutated classes | Met |
| Q107 | Shutdown 20 s; recovery; relay after restart | graceful shutdown, stop_grace_period 25 s; RecoveryJob; outbox relay | Met (own tests and smoke) |
| Q108 | JSON logs with trace id, record in the log, metrics, job metrics | log4j2-offboarding-template.json; AttemptLogger; OffboardingMetrics; MetricsConfig | Met |

## NFR table

| NFR | Measure in this build |
|---|---|
| NFR-03 performance | Q101 and Q102: not load-tested in this run (see DEVIATIONS.md) |
| NFR-04, NFR-05 limits | Q103 |
| NFR-06 availability | Q104 |
| NFR-07 recoverability | Q107 |
| NFR-08 observability | Q108 |
| NFR-09 maintainability | Q106; Spotless (Palantir format) at compile; methods kept short |
| NFR-12 load | Q105, docs/operations.md |

## Rules not applicable to this build (D124, D158)

SEC-12, SEC-13 (gateway), CODE-45, ARCH-22, ARCH-23, OPS-17, OPS-29 (D124); API-79, API-80, ARCH-14, OPS-37 (D158):
they need the platform (gateway, Helm chart, pipeline), which a stack-only build does not have.

## Static analysis and complexity

Spotless runs at compile. No separate static analyser ran in this build (see DEVIATIONS.md). Trivy results are in
SECURITY-SCAN.md.
