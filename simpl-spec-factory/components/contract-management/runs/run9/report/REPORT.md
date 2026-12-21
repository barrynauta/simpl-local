# Final report: Simpl-Open contract-management, run 9

**Sun 20 Dec 2026, 19:22:33 CET.**

Component `contract-management`, run `run9`, engine `849fd2a`. AI output, not yet checked by a person.

## 1. In short

**What was built.** Two Java 21 and Spring Boot 4 services, the Contract Manager and the Contract UI backend. They run on PostgreSQL, Keycloak, MinIO and Kafka, with one stub service for the neighbours. There is no front end (D1).

**How it scored.**

| Measure | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Scenarios | 457 | 0 | 1 | 458 |
| Live criteria | 130 | 0 | 11 | 141 |
| Decisions | 70 | 0 | 13 | 83 |

- Acceptance: **GOOD ENOUGH**, made by the factory alone.
- The first suite run had 17 failures. One fix round fixed all of them.
- Fuzzing gave 13 findings and no server error. It reached only authentication on most operations (section 3).
- All response time targets were met. **The throughput target (Q2) was not met:** the error rate was 1.79 %, and the limit is below 1 %.

**What it means.** The build can serve as a baseline for experiments. A green suite does not show everything. Three points need attention before any further use:

1. The Contract UI backend retries 943 offers for ever that the Contract Manager has already decided. At 19:22 the running stack still logged about 11,400 refused retries per minute.
2. The design review (70c, code reading only) found that a terminated usage contract can become active again. No scenario tests this.
3. The same model family wrote the code, the tests and the reviews (`RUN.json`, independence in warn mode).

**A note on the run itself.** The `write` step first failed with "engine seal broken". Engine scripts and skill files had changed between the start of the run and the check after the test writer. The run log says to treat such a run as untrusted unless a person made the change. The run was resumed and the seal was taken again. It held from then on. I could not establish who made the change. The owner of the run should confirm it.

Agent cost, estimated at API prices: 61.55 USD (run log).

## 2. Results

457 passed, 0 failed, 1 not run, of 458. The not-run scenario is `@wip`: "The broker refuses the notification" (SIMPL-21966/AC5, D20). The broker cannot be made to fail over HTTP. The 5 store-down scenarios ran separately and passed. There are no `@ui` scenarios (D1).

### Per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| consent | 5 | 0 | 0 | 5 |
| consumer_validation | 21 | 0 | 0 | 21 |
| decision | 36 | 0 | 0 | 36 |
| documents | 17 | 0 | 0 | 17 |
| establishment_timeout | 5 | 0 | 0 | 5 |
| existence_check | 19 | 0 | 0 | 19 |
| lifecycle | 101 | 0 | 0 | 101 |
| notification | 8 | 0 | 1 | 9 |
| offer_creation | 43 | 0 | 0 | 43 |
| offer_receipt | 16 | 0 | 0 | 16 |
| offer_timeout | 4 | 0 | 0 | 4 |
| overview | 45 | 0 | 0 | 45 |
| provider_signing | 31 | 0 | 0 | 31 |
| provider_validation | 37 | 0 | 0 | 37 |
| security_errors | 61 | 0 | 0 | 61 |
| statistics | 8 | 0 | 0 | 8 |
| **All** | **457** | **0** | **1** | **458** |

### Per tag kind

A scenario can carry several tags, so the rows overlap.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion (`AC_`) | 314 | 0 | 1 | 315 |
| Decision (`D`, `E`, `Q`) | 457 | 0 | 1 | 458 |
| Rule | 122 | 0 | 0 | 122 |
| `@negative` | 337 | 0 | 0 | 337 |
| `@serial` | 37 | 0 | 0 | 37 |
| `@slow` | 18 | 0 | 0 | 18 |
| `@store-down` | 5 | 0 | 0 | 5 |
| `@wip` | 0 | 0 | 1 | 1 |

### Criteria and decisions

- **Criteria:** 130 passed, 0 failed, 11 not run, of 141. The 11 are SIMPL-21966/AC5 (`@wip`) and 10 criteria with no scenario (section 4). None is retired.
- **Decisions:** 70 passed, 0 failed, 13 not run, of 83.
  - D20 has one scenario that did not run.
  - 12 have no scenario: D28, D34, D35, D45, D49, D58, E8, Q1, Q2, Q4, Q5 and Q6. D28 and D58 are replaced decisions.

## 3. Failures

### Final run

No scenario failed.

### First run and the fix round (step 55)

The first run had 435 passed, 17 failed and 6 not run, of 458. The not-run ones were the 5 store-down scenarios and the `@wip` one. The fix round fixed all 17 and left none. All 435 scenarios that passed before still passed, so the fix broke nothing. There were two causes, both build bugs.

**A. A credential of the wrong type got 403 instead of 401 (6 scenarios; D26, D24).** A user token on an API-key operation, or an API key on a user operation, was answered as "forbidden". The fix is in `GateFilter.authorise`.

- "The API key is missing or invalid -- @1.3"
- "Only the connector key delivers offers -- @1.2"
- "The UI backend accepts only the Contract Manager key on offer creation -- @1.3"
- "The UI backend reading operations need a role -- @1.5"
- "Service operations need an API key -- @1.8"
- "A missing or invalid key -- @1.3"

**B. An open background circuit breaker never closed (11 scenarios; D18, D19, D41, D64).** After a wallet failure, automatic Provider signing stopped for good. The signing task only read the breaker state and never made a call. Records stayed FINALIZING. The build's own tests did not catch this. A recovery test was added.

- "A wallet failure names the storage problem -- @1.2" and "-- @1.3"
- "The signing is retried 3 times and issue can sign later"
- "A valid issue body does not change what is signed"
- "Issue on a record that is not ready -- @1.2" and "-- @1.3"
- "A valid offer is accepted, signed and waits for the Consumer"
- "A second usage contract for the same Consumer and resource is refused -- @1.1" and "-- @1.2"
- "The same credential is submitted again after success"
- "The Provider signs only its own claims"

### Fuzz findings (13, no server error)

| Findings | Cause | Sort |
|---|---|---|
| 11 x "Response violates schema" on 401 answers (all the operations listed with 401 in `fuzz-summary.md`) | `instance` in the problem body is a relative path. The published `openapi3-v1.yaml` says `format: uri`, "an absolute URI". D27 does not say otherwise. The served 2.0.0 contract was changed to `uri-reference`, with no decision and no entry in `DEVIATIONS.md`. | **Build bug, minor.** A reading gap: the build had the published contract. |
| `GET /health`: "Schema-violating request accepted" | The published contract requires `X-Api-Key` on `/health`. D52 and D60 say health needs no credentials. | **A decision the fuzz list misses.** The component has no `fuzz-known.yaml`. |
| `GET /health`: "Missing required header accepted" | Same. | Same. |

**Limit of this check.** The engine fuzzed with a `cm-writer` user token. The connector operations need an API key, so they answered 401 before any input was read. "0 server errors" therefore says little about their input handling. The build's own fuzz used the connector key and reports 1,011 cases with 0 failures on the published contract. It also found and fixed two 500s.

## 4. Traceability

| Share of 141 live criteria | Count | Share |
|---|---|---|
| With a passing scenario | 130 | 92 % |
| With a scenario at all | 131 | 93 % |
| With code, according to the build | 134 (112 implemented, 22 partly) | 95 % |

The other 7 have no code by the build's account: 6 are "not implemented" and 1 is documentation only.

**Criteria with no scenario and no code (7):**
- SIMPL-21924/AC1, AC3, AC4: Catalogue UI and connector, out of scope (D1).
- SIMPL-35994/AC1, AC2, AC13: Catalogue UI, connector and Tier 2 gateway, out of scope (D1).
- SIMPL-21966/AC6: a design constraint, checked by review.

**Code but no scenario (3):** SIMPL-19933/AC9, SIMPL-21948/AC9 and SIMPL-35994/AC11. The suite calls them not testable from outside.

**Code partly, scenario not run (1):** SIMPL-21966/AC5.

**Not observable:** "the error is logged" clauses (D27, E7) are not checked by any scenario.

The build's `TRACEABILITY.md` also lists gaps in its own tests, for example no test for D42, D47 or the D43 convergence case. The design review did not check that file row by row.

## 5. Quality of the build

### Quality targets (NFR-13)

| Target | What was asked | Measured | Verdict |
|---|---|---|---|
| Q1 response time (p95) | Reads below 300 ms, lists and writes below 500 ms, accept below 2 s | Reads 12 to 15 ms, lists 14 to 15 ms, writes 8 to 26 ms, accept 50 ms (`load.json`) | **Met**, with the caveats below |
| Q2 throughput | 20 requests per second, error rate below 1 %, 10 minutes, 1 CPU and 1 GiB | 19.35 requests per second, error rate 1.79 % (208 failed requests, 11,598 sent) | **Not met** |
| Q3 limits and capacity | Size limits | 19 scenarios passed. Review: result memory and `findActive` are not bounded | **Partly** |
| Q4 availability, backup, restore | Availability, recovery, backup | Not measured: it cannot be measured in this run. Backup is not automated (DV8) | **Not measured** |
| Q5 design load and scaling | 10,000 stored, 50 users, horizontal scaling | Load run with 50 users. The database holds 10,039 Provider records. One replica only | **Partly** |
| Q6 maintainability | Coverage, mutation, static analysis, complexity | Coverage 80 % or more; mutation 99 % and 100 %; Sonar gate OK. Complexity not measured | **Partly** |
| Q7 observability | Correlation id, metrics, trace context | Correlation id and `traceparent` checked on connector calls. Metrics not checked. Review: id missing in scheduled jobs and the Kafka callback | **Partly** |

**Caveats on the load figures.**
- **Errors:** the cause of the 1.79 % is not determined. The load report keeps no status codes. The failures are spread at about 2 % over most operations. PUT verifications and PATCH accept had none.
- **Background load:** the load script accepts offers directly at the Contract Manager, not through the UI backend. The UI copies stay CREATED. The timeout job then retries them, and the rate grew to about 11,000 refused calls per minute. That is far above the design load, so both Q1 and Q2 were measured under it. This may or may not explain the errors.
- **Seeding:** `seeded_offers` is 0, so the offer operations were measured only on offers made during the run.

The build itself did not measure Q1 and Q2 (DV9).

### Reuse

`REUSE.md` reuses Keycloak, PostgreSQL, Kafka and MinIO. It does not use `simpl-http-client` or the participant shared code, because the build cannot reach them.

| Rule | 70c verdict | Rule | 70c verdict |
|---|---|---|---|
| REUSE-01 | partly (own `GateFilter`, not Spring Security) | REUSE-05 | met |
| REUSE-02 | met | REUSE-06 | partly |
| REUSE-03 | partly (own task queue and retry) | REUSE-07 | partly (`REUSE.md` omits own-built parts) |
| REUSE-04 | partly | REUSE-09 | met |

The 401/403 bugs of section 3 were in the own-built gate (REUSE-01).

### Design review (70c)

155 rules. This is from reading code, not from running it.

| Level | Met | Partly | Not met | Not applicable | Total |
|---|---|---|---|---|---|
| MUST | 19 | 24 | 10 | 1 | 54 |
| SHOULD | 30 | 25 | 15 | 31 | 101 |

**Main findings:**
1. A terminated usage contract can come back to life. Validation and accept do not re-check the state when they commit (OWT-A10, ARCH-18).
2. Follow-up states can stick or be lost. A lost answer gives 409 for ever. An email task is deleted before Kafka acknowledges.
3. Memory is not bounded on list queries (NFR-05).
4. State changes and failure causes are not logged well enough (CODE-20).
5. The counter-party route uses the connector key (ARCH-17, SIMPL-S01). The D47 check can be raced.

**Disagreements with the build's documents:**
- `QUALITY.md` claims keyset paging and indexes on the filter columns. The lists use OFFSET, and several filter columns have no index.
- "Correlation id everywhere" does not hold.
- "Outbox keeps work across restarts" does not hold for email.
- "Saga" has no compensation.
- `DEVIATIONS.md` does not record the missing CDM, LDM, PDM, glossary, pipeline or threat model.

### Own tests

The build reports (after the fix round):
- **Line coverage:** common 94.8 %, contract-manager 88.1 %, contract-ui 96.7 %.
- **Tests:** 27, 27 and 7.
- **Mutation score (PIT):** 99 % and 100 % on the domain packages, measured before the fix round.

The engine did not check coverage, because no minimum is configured.

### Deviations (`DEVIATIONS.md`)

| Id | Rule or source | Short |
|---|---|---|
| DV1 | Reuse catalogue `http-client` | Spring `RestClient`; no Simpl TLS or revocation checks (see also SEC-15) |
| DV2 | Reuse catalogue `secrets-and-keys` | Test keys and passwords in the compose file |
| DV3 | Brief | 500 instead of 503 (D27) |
| DV4 | D17 and D66 | Both outcomes kept |
| DV5 | **D32** | UI backend to Contract Manager read timeout 30 s, not 5 s |
| DV6 | D36 | `issue` answers FINALIZING (D57) |
| DV7 | CloudEvents SDK | Headers set by hand |
| DV8 to DV10 | Q4, Q1, Q2, Q6 | Not automated or not measured |
| DV11 to DV13 | Images, Keycloak plugin, MinIO | Local derivatives and substitutes |

### Security scans

| Target | CRITICAL | HIGH | Build's `SECURITY-SCAN.md` |
|---|---|---|---|
| Dependencies | 0 | 0 | fixed |
| contract-manager, contract-ui, stubs images | 0 | 0 | fixed |
| postgres, minio images | 0 | 0 | fixed or none |
| Kafka image | 0 | 16 | accepted: vendor jars, test only |
| Keycloak image | 6 | 34 | accepted: vendor image, test only |

The totals match the build's account (16 and 40). One detail differs: the build's heading says 4 CRITICAL for Keycloak. The independent scan has 6 rows, which are 5 distinct package and CVE pairs, and the build's own table names those five.

**Other scans:**
- **Secrets:** 0.
- **Semgrep:** 2 ERROR, both a missing non-root `USER` in `infra/postgres/Dockerfile` (lines 22 and 23). `SECURITY-SCAN.md` does not mention them.
- **Sonar:** quality gate OK, 0 bugs, 6 vulnerabilities (security rating D), 0 hotspots, 1 code smell, 0.0 % duplication.

## 6. Technology stack, stability and acceptance

### Technology stack

**Not checked.** `report/stack.md` says there is no `technology_stack` in `build.yaml` or `project.yaml`. So there is neither a match nor a mismatch.

### Stability

No unstable scenario. The suite review called some timing scenarios fragile (SR-12, SR-13). They did not change result between runs.

### Acceptance

**Verdict: GOOD ENOUGH.** The table is quoted from `acceptance.md`.

| Check | Blocking | Result | Detail |
|---|---|---|---|
| regressions | yes | met | 0 of 0 regression scenarios passed |
| server_errors | yes | met | 0 server errors, 13 other fuzz findings |
| criteria | yes | met | 130 of 131 live criteria with a scenario pass all their scenarios (99.2 %, minimum 90 %); 10 live criteria have no scenario |
| stack | observed | not measured | technology stack: not checked (no technology_stack in project.yaml: not checked) |
| coverage | observed | not measured | own line coverage: not checked (no quality.line_coverage_min: not checked) |
| interfaces | observed | met | interfaces: 0 errors in the stub lint and the outbound addresses (report/checks/final) (stub mappings 0, journals read 8 of 8, neighbour operations 9) |
| unstable | observed | met | 0 unstable scenarios |
| security | observed | met | Semgrep 2 (ERROR 2); secrets 0; Opengrep 0 (observed); 0 new since the start of the cycle |

The one criterion in the third row that does not pass all its scenarios has a scenario that was not run. It did not fail.

### Known issues

`acceptance.md` lists none, because it counts only failed scenarios, unmet observed checks and lesser regressions. The issues below come from this report. They do not change the verdict.

| Issue | Sort | Severity |
|---|---|---|
| 401 problem `instance` is not an absolute URI | build bug | minor |
| Terminated usage contract can become active again (70c; not confirmed by a test) | build bug | major |
| D47 "one active contract" can be raced (70c; not confirmed) | build bug, and a spec gap on concurrency | major |
| Email task deleted before Kafka acknowledges (70c; not confirmed) | build bug | minor |
| List queries are not bounded in memory (70c; not confirmed) | build bug | minor |
| State changes and causes not logged (70c) | build bug | minor |
| UI copy stays CREATED and is retried for ever when the Contract Manager refuses the timeout reject (observed) | spec gap (D15 against D3) | |
| Load script accepts offers at the Contract Manager, bypassing the UI backend, and seeds no offers | test bug | |
| `/health` missing from the fuzz known list | test setup | |
| Fuzzing with a user token does not get past authentication on API-key operations | test setup | |
| Engine files changed during the first `write` attempt | environment | |

**On the retry issue.** The build follows D15 as written: "On failure the copy stays CREATED and the next run tries again." In the database, 939 of the stuck offers are ACCEPTED and TERMINATED in the Contract Manager, and 4 are REJECTED and TERMINATED. Another 4 are not found there, with cause unknown. `GET /contractOffers` still lists them as CREATED. The load script caused this case here. A lost answer after an accept would cause it in real use.

### Regressions

0 passed, 0 failed, 0 not run, of 0. The register is empty. No REG id failed, and none lacks a scenario.

**Candidate regressions** (build bugs of section 3, none in the register):

| Candidate | Failing scenario | Right behaviour | Suggested severity |
|---|---|---|---|
| Background breaker stays open | "The Provider signs only its own claims"; "A valid offer is accepted, signed and waits for the Consumer" | After the open time the breaker lets a call through, and signing runs again (D64, D41) | blocker |
| Wrong credential type gives 403 | "Service operations need an API key -- @1.8"; "The UI backend reading operations need a role -- @1.5" | 401 (D26, D24). A valid credential without the role or scope stays 403 (D50) | minor |
| Relative `instance` in problem bodies | none yet (fuzz only) | An absolute URI as the published contract says, or a decision that allows a relative one | minor |

## 7. New spec gaps

These are for step 30 as findings `R-nnn`. I took them from the build log, the suite review, the design review and the failures. I did not check each one against every finding of steps 20 to 30.

1. **D15 against D3:** when the Contract Manager answers 409 or 404 to a timeout reject, what does the UI backend do with its copy? The same applies after a lost answer to accept or reject.
2. **D66 against D16, D17, D38 and SIMPL-19933/AC3:** when a claim differs from the Provider's record, is the result REJECTED with PAYLOAD_INTEGRITY_MISMATCH, or FAILED with TECHNICAL_VALIDATION_ERROR? The suite accepts both, and the build keeps both (SR-01, DV4).
3. **D27 and the published contract:** must `instance` in a problem body be an absolute URI?
4. **D60 against D63:** does an unknown path answer 404 or 405? The suite expects 404 and passes.
5. **D64:** does the first automatic Provider signing try use the request breaker or the background one? How many calls are needed before a breaker opens?
6. **D18, D41:** what does `POST .../issue` answer while automatic retries are still running?
7. **D6, D12:** the Consumer record has no `contractDefinitionId`. What does `PATCH .../status` answer there, and is the empty field right (G2)?
8. **D2:** when one instance holds both sides of an agreement, how is the unique `contractAgreementId` handled (G1)?
9. **D53:** which rules apply to a body sent to `issue` (G3)?
10. **D14, offer receipt:** is a 409 from the UI backend a success? The UI could then keep other terms than the record (G4).
11. **D17:** what is the result of the trust check for a credential without `id` (G5)?
12. **D47:** how must "one active contract" hold when two negotiations run at the same time?
13. **D50, D65, ARCH-17:** should the counter-party have its own inbound key, scope and URL for each participant?
14. **D32:** what timeout applies to the UI backend call that wraps five calls of 5 s each (DV5)?
15. **E2:** is a clock skew allowed on token expiry? The suite waits 125 s on an assumption of 60 s.
16. **D52, Q7:** how is `/actuator/prometheus` secured, and which metrics must it expose?

## 8. Compared with earlier runs

`RUN.json` names two runs with an earlier pipeline and other inputs, so the figures do not compare directly:

| Run | Own suite | PSO tests |
|---|---|---|
| Run 1.1 (29 Oct 2026, old digest D1 to D83) | 383 passed, total 383 | none |
| Run 3 (16 Nov 2026, PSO tests as specification) | 399 passed, total 399 | visible: 8 passed, total 8; hidden: 2 passed, total 6 |
| Run 9 | 457 passed, 0 failed, 1 not run, of 458 | not part of this run |

**Against run 8** (the previous run of this component, figures from the top of its report):

| Measure | Run 8 | Run 9 |
|---|---|---|
| Scenarios (passed, failed, not run, total) | 572, 4, 0, 576 | 457, 0, 1, 458 |
| Criteria | 126, 3, 12, 141 | 130, 0, 11, 141 |
| Decisions | 69, 2, 12, 83 | 70, 0, 13, 83 |
| Fuzz findings, server errors | 13, 0 | 13, 0 |
| Throughput target | met | not met |
| Verdict | GOOD ENOUGH, with 2 hand fixes recorded | GOOD ENOUGH, factory alone |

The suites differ, so a higher pass share does not by itself mean a better build. A later search inside the run 8 report was blocked by a permission rule, and I did not read further. So I have not checked which run 8 findings come back here.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: Barry Nauta, 9 Dec 2026
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).

## Effort

Added by the engine (pipeline/effort.py), not by an agent. People log their own hours (`./factory effort`); the machine's time and cost come from RUN.json.

- People, specifications (shared by every run of the component): 0 h in 0 entries
- People, this run: 0 h in 0 entries
- Machine, this run: 1.8 h of step time, agent cost 58.65 USD
- Baseline without the factory: none in build.yaml (effort_baseline), so no ratio
- Note: nobody logged hours for this component; the people lines read 0 for that reason, not because nobody worked
