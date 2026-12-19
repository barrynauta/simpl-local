# Quality

Measured on 19 Dec 2026 with `mvn verify` (all tests, JaCoCo check fails the build below 80 % line coverage per module, Checkstyle fails it on any Q6 violation).

## Tests

| Module | Tests | Line coverage | Kinds |
|---|---|---|---|
| common | 39 | 93.1 % | unit: gate filter order (401, 403, 404, 405 with Allow, 406, 413, 415, unknown query), body size limit, JSON rules, HTML allow list, problem details, correlation and traceparent, outbound breaker and timeouts against a stub server |
| contract-manager | 76 | 93.7 % | 47 domain unit tests (state machine, check order, available actions); 29 integration tests with PostgreSQL, Kafka and MinIO in Testcontainers and an in-process stub for every neighbour: both sides of BP07, wallet failures, validation reasons, e-mail on Kafka with CloudEvents headers, lifecycle actions and messages, queries with live consent, documents, statistics, outbox worker, timeout job, store paused mid-run |
| contract-ui | 6 | 94.5 % | integration with PostgreSQL in Testcontainers and a stubbed Contract Manager: create, read, list, decisions, timeouts, store paused mid-run |

Every layer is covered: web (gate, controllers), services, store (real PostgreSQL), jobs (worker, timeout jobs, e-mail publisher), configuration (Spring context with real properties).

Backlog jobs give every item a turn, tested with more failing items than one page:

* `JobsAndStoreTest.everyTaskGetsATurnWhenMoreThanOneBatchKeepsFailing`: 40 failing tasks ahead of one good task, claim batches of 8; the good task is delivered and all 40 are tried.
* `JobsAndStoreTest.establishmentTimeoutPagesThroughMoreThanOnePage`: 130 records, page 100; all 130 terminated. This test found a real bug (the keyset cursor was read after `terminate()` changed it, so the second page was skipped); fixed.
* `ContractUiIntegrationTest.offerTimeoutGivesEveryOfferATurn`: 60 offers that the Contract Manager refuses ahead of 10 good ones, page 50; the 10 are terminated.

Scheduler locks: ShedLock `lockAtMostFor` 30 s, `lockAtLeastFor` 1 s. Outbox lease 60 s per claimed task.

## Mutation testing (PIT 1.31.0)

`eu.simpl.contract.manager.domain`: 140 mutations, 139 killed, **99 %** (threshold 60 %, configured in `contract-manager/pom.xml`). One survivor: an empty-list return mutation in `AvailableActions.of`.

## Static analysis

* Checkstyle (`config/checkstyle.xml`, bound to `verify`): cyclomatic complexity at most 10 and methods at most 50 lines (Q6). **0 violations.** Eleven methods were split to get there, without behaviour change (all tests unchanged and green).
* SpotBugs 4.9.8 (effort max, threshold low): **0 high-priority findings**; 73 medium or low, mostly `EI_EXPOSE_REP2` (Spring beans passed in constructors) and `PA_PUBLIC_PRIMITIVE_ATTRIBUTE` (the mutable `UsageContract` aggregate). Accepted.
* Spotless with Palantir Java Format (CODE-01) applied to all sources.
* Trivy: see `SECURITY-SCAN.md`.

## Contract checks (fuzzing with Schemathesis 4.36)

Outputs in `reports/fuzz/`. No 5xx in any run.

| Run | Cases | Result |
|---|---|---|
| Published Contract Manager spec, cm-writer token | 1340 | all passed (no server error) |
| Published Contract Manager spec, connector key | 1273 | all passed |
| Decided Contract Manager spec, connector key, all checks | 1158 | 9 notes, all explained below |
| Decided Contract Manager spec, `/usageContracts*`, cm-writer token, all checks | 622 | all passed |
| Decided Contract UI spec, cm-writer token, all checks | 433 | all passed |

Explained notes: an API key on a bearer operation answers 403, not 401 (D50 says a valid key outside its operations is 403); `hash` must equal SHA-256 of `humanReadable` (cross-field rule, D38, not expressible in OpenAPI 3.0); explicit `null` for an optional field is treated as absent; a date with an offset beyond plus or minus 18 hours is refused (Java limit); `Allow` on `/agreements/search` also lists GET because `GET /agreements/{contractAgreementId}` matches the same path.

Edge probes on the running stack: `%2F`, `%00`, `%`, `;` in paths, undeclared methods, wrong Accept, missing Content-Type, invalid JSON, arrays, unknown query parameters, size 0 and 101, bodies over 2 MiB: all answer problem JSON with 400, 405, 406, 413 or 415.

## Non-functional decisions (Q1 to Q7)

| Q | Status |
|---|---|
| Q1, Q2 performance | Not load tested (see DEVIATIONS.md). Pools are bounded (Hikari 10, Tomcat 50 threads, worker 8). |
| Q3 limits | Enforced and tested: page size 100, reason 1000, humanReadable 1 MiB, JSON 2 MiB, upload 10 MiB; CPU and memory limits on every container. |
| Q4 recovery | WAL archiving on; `ops/backup.sh` and `ops/restore-check.sh` run: a usage contract and a document's metadata read back from empty databases. Graceful shutdown 30 s. |
| Q5 scaling | Stateless services, ShedLock for the jobs, outbox claim with `SKIP LOCKED`. |
| Q6 maintainability | Met: coverage, PIT, Checkstyle, SpotBugs, Spotless (above). |
| Q7 observability | JSON logs with fields, correlation id on every request, call and Kafka message, traceparent on every outgoing call, Prometheus metrics per operation plus business counters registered at 0. |
