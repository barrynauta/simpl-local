# Off-boarding run 6: final report (Simpl-Open offboarding, engine 2340e56)

## 1. In short

- **What was built.** The Off-boarding service `offboarding-be`, its Angular micro-frontend `offboarding-fe` and a test stack. Stories OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27 are in scope. It is the first run on the participant management stack (D160).
- **How it scored.** Scenarios: 309 passed, 0 failed, 0 not run, of 309. Live criteria: 208 passed, 0 failed, 2 not run (no scenario), of 210. Fuzzing: no findings. The stack check matches. All six load-tested operations are within the Q101 times, but not under all Q101 conditions. Regressions do not block acceptance.
- **What it means.** The behaviour the suite checks works. Three limits apply:
  1. This result was reached after several passes. Two service bugs were fixed in the build after generation (REG-004, REG-005). Many faults in the suite and the stack were also fixed, with the build in view.
  2. The build's own quality is well short of target. Backend line coverage is 33.3 % against 80 % (Q106). The design review finds five MUST rules not met.
  3. The suite covers fewer decisions and rules than in run 5.

## 2. Results

Sources: `verification.md` and the result files `api.json`, `ui.json` and `store-down.json`.

| Suite | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API | 255 | 0 | 0 | 255 |
| UI (browser) | 52 | 0 | 0 | 52 |
| Store down | 2 | 0 | 0 | 2 |
| **All** | **309** | **0** | **0** | **309** |

One UI scenario ("409 invalidState is explained from the status read again", `x_ui.feature:187`) appears twice in `ui.json`. So there are 308 distinct results, and the UI rerun has 51.

### Per feature

| Feature file | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| x_ui | 48 | 0 | 0 | 48 |
| offb25_forced_request | 35 | 0 | 0 | 35 |
| offb03_refusals | 28 | 0 | 0 | 28 |
| offb07_08_not_possible_stopped | 28 | 0 | 0 | 28 |
| offb11_record | 26 | 0 | 0 | 26 |
| offb05_06_checks | 24 | 0 | 0 | 24 |
| x_cross_cutting | 22 | 0 | 0 | 22 |
| offb09_interrupted | 17 | 0 | 0 | 17 |
| offb26_forced_confirm | 15 | 0 | 0 | 15 |
| offb02_authorisation | 14 | 0 | 0 | 14 |
| offb12_email | 12 | 0 | 0 | 12 |
| offb10_accounts | 11 | 0 | 0 | 11 |
| offb04_lock | 10 | 0 | 0 | 10 |
| regression | 8 | 0 | 0 | 8 |
| offb01_complete | 7 | 0 | 0 | 7 |
| x_ui_a11y | 3 | 0 | 0 | 3 |
| z_restore | 1 | 0 | 0 | 1 |

### Per tag kind

A scenario can carry several tags.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion | 282 | 0 | 0 | 282 |
| Decision | 120 | 0 | 0 | 120 |
| Rule | 47 | 0 | 0 | 47 |
| `@regression` | 8 | 0 | 0 | 8 |
| `@negative` | 175 | 0 | 0 | 175 |
| `@ui` | 52 | 0 | 0 | 52 |
| `@slow` | 30 | 0 | 0 | 30 |
| `@docker` | 9 | 0 | 0 | 9 |
| `@a11y` | 4 | 0 | 0 | 4 |
| `@store-down` | 2 | 0 | 0 | 2 |

### Criteria, decisions, rules

- **Live criteria:** 208 passed, 0 failed, 2 not run, of 210. Another 148 criteria are retired by decisions.
- **Decisions:** 48 passed, 0 failed, 45 not run (no scenario), of 93.
- **Rules:** 11 have scenarios, all passing: ARCH-34, BLG-err-problem, BLG-err-sanit, NFR-04, NFR-08, NFR-10, OWA-API3, OWA-API8, OWA-API10, OWASP-04, OWASP-10.

## 3. Failures

### Failing scenarios

None in the results of record.

### Fuzz findings

None. Schemathesis ran 7 operations with 30 examples each and seed 1: 0 failed checks, 0 findings, 0 server errors.

### Failures in earlier passes of this run

They are not in the final count. They show how the result was reached. Causes are taken from the run journal.

| Pass | API (passed / failed or error / not run) | UI | Store down |
|---|---|---|---|
| As found, first API pass | 114 / 139 / 0, of 253 | 28 / 23 / 0, of 51 | 0 / 2 / 0, of 2 |
| First full run after repairs, on a fresh stack | 245 / 8 / 0, of 253 | 50 / 1 / 0, of 51 | 2 / 0 / 0, of 2 |
| Final | 255 / 0 / 0, of 255 | 52 / 0 / 0, of 52 | 2 / 0 / 0, of 2 |

**Two build bugs, both fixed in the build and now in the register:**

| Bug | Found by | Cause and class | Fix |
|---|---|---|---|
| REG-004: a GET with `Content-Type: multipart/form-data`, no boundary and a query string answered 500 | Fuzzing (ST102) | **Build bug**, and a case the decisions did not cover: D120 speaks of the POSTs with a body. D161 (provisional) now covers it. Step 45 did not flag it. | `ApiExceptionHandler` answers 400 invalidInput |
| REG-005: the recovery job read only the 20 oldest open attempts, so 20 attempts that could not be closed blocked all newer ones | REG-002, OFFB-9/AC11 and OFFB-11/AC18 failed after the store had been reused over four passes | **Build bug** against Q107 and OFFB-9/AC11 | `Jobs.recovery` and `Store.openAttempts` now page through all open attempts |

**Suite and stack faults (test bugs, not build bugs):**

- Two contract files copied under one name, so answer checks crashed on a missing schema.
- An unpinned Kafka client, and `localhost` resolving to IPv6 while Kafka listened on IPv4.
- A restore step that dropped the database and left the backend crash-looping.
- The stub server running out of memory under load.
- 23 steps calling `/v1/v1/...`.
- Agent calls counted across scenarios that shared a pooled host, and stub mappings not cleaned up.
- Wrong setups for OFFB-9/AC2, AC3, AC9 and AC10. For some, the setup now writes an earlier interrupted attempt straight into the store.
- OFFB-9/AC6: the stub overwrote the suite's REVOKED answer. The stub in the build's stack was changed.
- OFFB-10 read order, OFFB-11/AC16 and AC18 timing, and logs read from only one of two backends (REG-002).
- OFFB-18/AC10: the dialog was opened as the first page of the browser history, so Back left the application. See gap 4.
- A load script that reused expired tokens and participant ids.

### Suite review (step 45)

3 blockers, 4 major and 4 minor findings. The three blockers (SR-01 to SR-03) were fixed. Two findings led to no suite change:

- **SR-04** (D156 against OFFB-26/AC1 and AC6): rejected by the test writer. The scenarios pass with `forcedRequest` in the answer. The wording of D156 is still open (gap 1).
- **SR-07** (REG-003 is checked only in the browser run): kept as is and documented.

## 4. Traceability

Over the 210 live criteria:

| Measure | Criteria | Share |
|---|---|---|
| With a passing scenario | 208 | 99.0 % |
| With a scenario at all | 208 | 99.0 % |
| With code named in the build's traceability | 210 | 100 % |

- **No scenario:** OFFB-2/AC5 (retired in part by D154; no test user exists for the other half, gap 17) and OFFB-12/AC8 (a build gate check of the AsyncAPI file, D155). Both have code.
- **Nothing at all:** none.
- **The build's own tests** for these 210: 16 yes, 94 partial, 99 no, 1 not applicable.
- **A hole outside the live count.** D118 removes 12 criteria that cannot be tested from outside, and `COVERAGE.md` says the service tests cover them. The build's traceability shows no test for 9 of them: OFFB-3/AC10, OFFB-4/AC8, OFFB-4/AC9, OFFB-11/AC11, OFFB-12/AC11, OFFB-25/AC12, AC16, AC20 and OFFB-26/AC13. Nothing checks these today.
- `COVERAGE.md` is partly out of date: its regression list stops at REG-003, and its browser section still reports OFFB-18/AC10 as failing.

## 5. Quality of the build

### Quality targets

| Q | Target | Measured | Verdict |
|---|---|---|---|
| Q101 | p95: off-board and confirm 3 s; get and list 300 ms; create and cancel 500 ms; errors below 0.1 %; with 100 ms stubs and 1,000 stored attempts | off-board 620 ms, confirm 960 ms, get 9 ms, list 300 ms, create 320 ms, cancel 380 ms; 0 errors in 2,887 requests | **Times met** (list exactly at the limit). **Conditions not met:** the load script sets no 100 ms stub delay and does not seed 1,000 attempts. |
| Q102 | 5 requests per second for 10 minutes, 1 off-boarding per second | 4.8 requests and 0.90 off-boardings per second over the 600 s run. Load ran for about 9.5 minutes after setup, at about 5.1 and 0.94. | **Nearly met.** The full 10 minutes and 1 off-boarding per second are not shown. |
| Q103 | Body, reason, agent and resource limits | Its scenarios pass; the backend container has 1 CPU and 1 GB | Met as far as tested. 70c finds unbounded response bodies and lists (NFR-05). |
| Q104 | 99.5 % availability; RTO 4 h; RPO 24 h; daily backup; restore check | Dump and restore scenario passed | Restore met. Availability, RTO and RPO not measured. No backup job (70c, NFR-06). |
| Q105 | Design load and scaling | Not observable through HTTP | Not measured |
| Q106 | Line coverage 80 %; mutation 60 %; no HIGH static analysis finding; complexity 10, methods 50 lines | Backend 33.3 % of 1,857 lines; UI 89.4 % (build's figure); mutation not run; static analysis and complexity not measured | **Not met.** 70c also reports methods of about 100 lines (CODE-06). |
| Q107 | Shutdown within 20 s; recovery after a crash | Scenarios passed | Met, after the REG-005 fix |
| Q108 | Observability | Correlation id (D127) and refused-call counter (D144) tested; trace context not tested | **Partly.** The correlation id is lost on check threads; some metrics are missing (70c, NFR-08, MSV-09). |

**NFR-13** (MUST): step 70 did measure load. 70c rates the rule not met because the build's `QUALITY.md` has no NFR table and does not list what was not measured. 70c did not see the report folder.

Backend packages with 0 % own coverage: `service`, `store`, `config`, `jobs`, `offboardingmgmt` and the root package. Both REG-005 and the irreversible change steps are in this untested part.

### Reuse

`REUSE.md` has 15 catalogue lines: 4 used (identity provider, relational store, messaging, architectural patterns) and 11 not used. Of the Simpl libraries, `simpl-parent` is used, the starter "partly", `simpl-api-iaa` is declared and not used in code, and `simpl-test-lib` is declared.

70c verdicts: REUSE-03, 04 and 09 met. REUSE-01, 02, 05, 06 and 07 partly.

- `simpl-http-client` is "treated as not available" with no sign that the build tried to resolve it (REUSE-05).
- `REUSE.md` does not list what was built instead of reused: router, query parser, retry, circuit breaker, address guard, PEM loader and `remoteEntry.js` (REUSE-07).

### Design review (70c)

A reading review of 153 rules.

| Level | Met | Partly | Not met | n/a | Total |
|---|---|---|---|---|---|
| MUST | 21 | 22 | 5 | 4 | 52 |
| SHOULD | 46 | 37 | 4 | 14 | 101 |

**MUST rules not met:** MACH-07 (default database passwords in the jar), NFR-13, CODE-06 (methods doing too much), CODE-11 (dependencies on concrete classes), CODE-20 (failed changes not logged).

**Main findings:**

1. The stack is declared but largely not used. No Java file imports a Simpl library; MapStruct, Lombok and JPA are unused; no frontend source imports eUI.
2. Data from outside is not bounded. Response bodies have no size limit, including from participant agents. `disabledUserIds` can exceed the contract's `maxItems: 100`.
3. A failed suspension, revocation or account disable only raises a counter. No log says which one failed or why.
4. Some security defaults fail open: default passwords, a missing CA file silently gives default trust, and an unresolved host name is still called.
5. It runs in the test stack only: Helm charts without templates, host names fixed in the UI image, and a jar that must be built on a host holding the Simpl artifacts.

**Disagreements with the build's documents:**

- `REUSE.md` and `architecture.md` say the UI uses eUI. It is only a dependency.
- DEVIATIONS 4 says JPA comes through the Simpl starter. `pom.xml` declares it directly.
- `data-model.md` calls one entry type void; the code writes it as not void (DATA-28).
- `threat-model.md` says every resolved address is checked, and does not mention that response size is unlimited.
- `QUALITY.md` does not list the rules that do not apply, although D124 and D158 ask for it. This is a reading gap.

### Deviations from the rules

`DEVIATIONS.md` lists 14. It mostly names no rule ids, so the right column is this report's mapping.

| Deviations | Subject | Rules or decisions touched |
|---|---|---|
| 1, 2 | No mutation testing; low backend coverage | Q106 |
| 3 | Own circuit breaker | D160, REUSE-01 |
| 4 | JPA present, plain SQL used | D160 |
| 5, 6 | Jar built on the host; Maven flag for local artifacts | MACH-01, ARCH-24 |
| 7, 8 | Library exclusions; starter auto-configuration off | D160, E101 |
| 9 | Hand-written `remoteEntry.js` | D160 |
| 10, 11 | Small UI choices; Keycloak in dev mode | test stack and UI detail |
| 12, 13 | TRACE allowed, firewall relaxed, `Content-Type` hidden | D153 |
| 14 | CVEs kept in third-party images | security scan |

Not listed there: the build's own report says the LICENSE text was altered (dashes replaced), so it is not verbatim EUPL-1.2. D160 asks for an EUPL-1.2 LICENSE.

### Scans (Trivy, HIGH and CRITICAL)

| Target | CRITICAL | HIGH | What `SECURITY-SCAN.md` says |
|---|---|---|---|
| backend image | 0 | 0 | Fixed |
| UI image | 0 | 0 | Fixed |
| certs image | 0 | 0 | Fixed |
| stubs image | 0 | 0 | Fixed |
| deps | 2 | 3 | Reports 0 and 0 (it skips `node_modules`) |
| apache/kafka 4.0.0 | 8 | 97 | Accepted: third-party test image |
| keycloak 26.4 | 9 | 91 | Accepted: third-party test image |
| postgres 16-alpine | 1 | 25 | Accepted: third-party test image |
| wiremock 3.13.2 | 0 | 34 | Base image; fixes applied in the derived image |
| nginx 1.31-alpine | 0 | 13 | Base image; fixes applied in the derived image |
| maven 3.9 temurin 21 | 0 | 9 | Build stage only |
| alpine 3.22 | 0 | 7 | Base image; fixes applied in the derived image |

All five `deps` findings are in sample `pom.xml` files inside `node_modules/@eui/cli/lib/skeletons/` (spring-webmvc 6.0.10 and spring-security-web 6.4.4). They do not appear in the UI image. The build neither fixed nor listed them. The build also accepts two HIGH misconfigurations (DS-0002, root user) in test-only Dockerfiles.

## 6. Technology stack, stability and regressions

### Technology stack

`report/stack.md`: **Stack: matches.** All backend, frontend and repository layout checks pass, so no mismatch blocks acceptance.

The check shows that libraries are declared, not that they are used. 70c finds that several are not used, and that own code stands where D160 expects the stack or an approved decision. No such approved decision was found. An owner should rule on this (gap 15).

### Stability

`verification.md`: **0 unstable scenarios.**

- The rerun covers the API and UI suites. There is no rerun file for the 2 store-down scenarios.
- The final rerun was done on its own. An earlier rerun was cut off part way through the API suite (cause not proven), and had one UI failure at `x_ui.feature:321`. The cause was the **test**: a stub mapping left over from another participant. It was fixed before the rerun of record.
- In an earlier pass, `x_ui.feature:187` failed once: the **test** read the dialog before the UI had finished a second read. The test now waits. The UI behaviour behind it is a candidate regression below.
- In an earlier pass, the three recovery scenarios failed: the **build** (REG-005).

`RUN.json` still holds error texts from earlier attempts (usage limit in the UI step, Maven rate limit in the scan, a cut-off result file in verification). The result files are newer. Its last export step also failed, because the export folder already existed.

### Regressions

**Acceptance: not blocked by regressions.** Every live regression has a scenario and passed.

- Regression scenarios: 8 passed, 0 failed, 0 not run, of 8.
- The register has 5 entries. Scenarios per id: REG-001 three, REG-002 two, REG-003, REG-004 and REG-005 one each.
- **REG ids that failed:** none.
- **REG ids without a scenario:** none.
- REG-003 is checked only in the browser run. REG-004 rests on D161, which is provisional.

### Candidate regressions

REG-004 and REG-005 are already registered. One more behaviour is not:

| Failing scenario | What the build does | Right behaviour (a person to confirm) |
|---|---|---|
| `x_ui.feature:187`, "409 invalidState is explained from the status read again, never from the problem detail" (failed in an earlier pass) | While the second read of the participant is still running, the UI already says the current status could not be read | Show a waiting state until the read ends. Say it could not be read only when it failed. |

70c also found likely bugs that no scenario shows yet: `disabledUserIds` over its contract limit, and the void entry mismatch (DATA-28). Each needs a failing test before it can enter the register.

## 7. New spec gaps

For step 30 as findings `R-nnn`.

1. **D156 against OFFB-26/AC1 and AC6.** Does "no extra `forcedRequest` member" mean no member beyond the schema, or no `forcedRequest` at all?
2. **D136.** It names `failedCredentials`. The schema has only `failedRevocations`. Which member rises when reading a credential fails?
3. **D149 and D153.** If the last page of credentials is exactly full, is one more read required?
4. **OFFB-18/AC10.** When Back would leave the application, a browser cannot show custom text. Is the browser's own prompt enough there?
5. **OFFB-20/AC8 and AC9.** What are the accessible names of the padlock in the list and of Renew on the detail page? These two controls are not checked.
6. **OFFB-19.** What does the error dialog show while the participant is being read again?
7. **Onboarding path.** How do the base `/onboarding/v1` and `/participants/{id}/tier1Users` join?
8. **D120.** It speaks of three POSTs with a body. Only two operations take one. Which is right?
9. **D132.** Does OFFBOARDING count as "a status other than ACTIVE"? The build allows a repeat on OFFBOARDING and refuses OFFBOARDED.
10. **Credential read before revocation.** Does the published Identity Provider contract require `GET /credentials/{credentialId}`?
11. **D153 and TRACE.** Containers answer TRACE before the application. Are the relaxed settings (DEVIATIONS 12) accepted?
12. **D141 and D160.** D141 names Flyway; the stack uses Liquibase. Should D141 be updated?
13. **D124.** The threat model is asked for interfaces I1 to I13, but the architecture also defines I14 and I15. Are they in scope?
14. **D158 and D160.** D158 says a stack-only build has no Helm chart. The technology stack requires `charts/`. Which holds, and if charts are required, must they render?
15. **D160, "exactly".** Must a declared library also be used? What should the build do when a part cannot work (module federation with the eUI tool chain) or cannot be reached (Simpl libraries)?
16. **D161.** Confirm or change it. REG-004 depends on it.
17. **OFFB-2/AC5 and D154.** Add a test user with IATTR_M only as a client role of another client, or accept the gap.
18. **D118.** It relies on service tests for 12 criteria. Should the build be gated on those tests existing?
19. **Attempts that can never be closed.** When the participant is unknown to the Identity Provider, how long should recovery retry, and who is told?
20. **Retention of forced requests.** They hold reasons and user ids and are never purged (70c, ARCH-20). What is the retention rule?

## 8. Compared with run 5

| Measure | Run 5 | Run 6 |
|---|---|---|
| Scenarios | 304 passed, 15 failed, 2 not run, of 321 | 309 passed, 0 failed, 0 not run, of 309 |
| Live criteria | 197 passed, 11 failed or not run, 2 without a scenario, of 210 | 208 passed, 0 failed, 2 without a scenario, of 210 |
| Decisions with a scenario | 67 (of 90) | 48 (of 93) |
| Rules tested | 19 | 11 |
| Fuzz findings | 0 | 0 (1 in an earlier pass, fixed) |
| Load, operations within p95 | 5 (of 6); confirm 4,300 ms | 6 (of 6); confirm 960 ms |
| MUST rules (met / partly / not met / n/a) | 29 / 20 / 1 / 2 | 21 / 22 / 5 / 4 |
| HIGH or CRITICAL in own images | 8 HIGH (certgen) | 0 |
| HIGH and CRITICAL in deps | 0 | 5 (eUI sample files) |

**Per criterion.** All 11 criteria that did not pass in run 5 now pass: OFFB-3/AC15, OFFB-9/AC2, AC6, AC7, AC11, OFFB-11/AC3, AC12, OFFB-12/AC4, AC6, AC12 and OFFB-26/AC6. The same two criteria have no scenario in both runs.

**Run 5 failures that are gone.** All 15.

- The build bugs did not come back: nanosecond timestamps (REG-001), the missing recovery record (REG-002) and the accessibility fault (REG-003).
- The REVOKED credential case (OFFB-9/AC6), failing since run 2, passes.
- The failures that run 5 traced to the suite (Kafka outage, forced revocation, query string cases) pass too.
- The scenario not run in run 5 for OFFB-12/AC12 now passes.

**Coverage lost.** 21 decisions had a scenario in run 5 and have none now: D105, D106, D108, D109, D111, D119, D123, D140, D151, E102, E104, E105, E106, E107, E108, E112, E113, E115, E116, E121 and Q108. Some may still be exercised without carrying the tag. Q101 and D159 are new.

**Load is not like for like.** Run 5 used a 100 ms stub delay and 1,000 seeded attempts, at 1.8 requests per second. Run 6 used neither, at about 5.

**What the new stack gained.** The build now matches the participant management stack and repository layout. The delivered images scan clean. No functional failure remains.

**What it cost.** The Simpl artifacts resolve only from a local Maven cache. Module federation had to be written by hand. The eUI tool chain brings the five `deps` findings and some yarn findings that cannot be fixed without new major versions. Several required libraries are carried but unused. The design review is weaker on MUST rules, though two reviews by an agent are only roughly comparable.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).
