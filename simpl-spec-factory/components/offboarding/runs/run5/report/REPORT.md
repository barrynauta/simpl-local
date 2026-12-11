# Off-boarding run 5: final report (Simpl-Open offboarding-be, engine 1b18f5b)

## 1. In short

- **What was built.** Run 5 built the Off-boarding service `offboarding-be`, its UI and the full test stack. That covers stories OFFB-1 to OFFB-12, OFFB-18 to OFFB-20 and OFFB-25 to OFFB-27. The stack is Spring Boot 4 on Java 21, PostgreSQL 16, Kafka, Keycloak, WireMock stubs, TLS participant agents, and a Vue 3 UI. The inputs are the same as in run 4, plus decisions D144 to D158 and E122 to E124.
- **How it scored.** 304 scenarios passed, 15 failed and 2 did not run, of 321.
  - Live criteria: 197 pass fully, 11 have a failing or unrun scenario, and 2 have no scenario, of 210.
  - Fuzzing found nothing: 0 findings and 0 server errors (run 4 had 6 findings and 1 server error).
  - Load: 5 of the 6 operations meet their p95 target. `confirmForcedOffboardingRequest` does not (4300 ms against 3000 ms).
- **What it means.** The build is clearly better than run 4. 20 of the 26 run 4 failures are gone, including D131, D142, D148 and the 150-credential paging.
  - **Build bugs: 3 causes behind 8 of the 15 failures.**
    - Timestamps in the answers carry nanoseconds, but the store keeps microseconds. This breaks "the answer equals the read" (D156) in 5 scenarios.
    - The recovery job does not log the attempt record (D134, OFFB-11/AC15). This breaks 2 scenarios.
    - One accessibility defect, which run 4 already named.
  - **Suite bugs: 6 failures.**
  - **Stub bug in the build's own stack: 1 failure.** This is the long-running "credential found REVOKED" case (OFFB-9/AC6). The service code now handles it correctly; the stub overrides the test's answer.

## 2. Results

**Scenarios overall:** 304 passed, 15 failed, 2 not run, of 321.

- API suite (main backend plus the lock-TTL backend): 250 passed, 14 failed, 2 not run, of 266.
- Store-down suite: 3 passed, 0 failed, 0 not run, of 3.
- UI suite (step 60): 51 passed, 1 failed, 0 not run, of 52.

The 2 not run are:
- OFFB-12/AC12 "line breaks in the organization do not reach the subject or the message": a step errored.
- D154 "IATTR_M as a client role of another client is refused with 403": tagged `@wip`.

Note on the record: `RUN.json` shows the suite step ending with an error ("api.json holds no passed or failed scenario"). The `api.json` that step 70a used was written later, at 17:15. These counts come from that file.

**Per feature**

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| OFFB-1 off-board with all checks passing | 7 | 0 | 0 | 7 |
| OFFB-2 only IATTR_M may off-board | 16 | 0 | 1 | 17 |
| OFFB-3 refusals | 24 | 1 | 0 | 25 |
| OFFB-4 one attempt at a time | 10 | 0 | 0 | 10 |
| OFFB-5 contract check | 17 | 0 | 0 | 17 |
| OFFB-6 resource description check | 8 | 0 | 0 | 8 |
| OFFB-7 NOT_POSSIBLE checks | 19 | 0 | 0 | 19 |
| OFFB-8 STOPPED attempts | 9 | 0 | 0 | 9 |
| OFFB-9 interrupted attempts and repeats | 14 | 3 | 0 | 17 |
| OFFB-10 Tier 1 accounts | 10 | 0 | 0 | 10 |
| OFFB-11 attempt record and read | 25 | 2 | 0 | 27 |
| OFFB-12 e-mail notice | 7 | 2 | 1 | 10 |
| OFFB-18 [UI] start from the list | 11 | 0 | 0 | 11 |
| OFFB-19 [UI] result of an attempt | 18 | 0 | 0 | 18 |
| OFFB-20 [UI] participant list | 11 | 0 | 0 | 11 |
| OFFB-25 forced request | 34 | 0 | 0 | 34 |
| OFFB-26 forced confirmation | 15 | 2 | 0 | 17 |
| OFFB-27 [UI] forced request in the list | 7 | 0 | 0 | 7 |
| HTTP contract (D120, D142, D143, D153) | 24 | 3 | 0 | 27 |
| Observability and operations | 14 | 1 | 0 | 15 |
| Accessibility (WCAG 2.1 AA, axe) | 4 | 1 | 0 | 5 |

**Per tag kind.** Scenario and feature tags are counted, so one scenario can fall into several rows.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion (`AC_...`) | 257 | 9 | 1 | 267 |
| Decision (D, E, Q) | 179 | 11 | 2 | 192 |
| Rule (API, ARCH, NFR, OWASP, MACH, MSV) | 33 | 1 | 0 | 34 |
| `@negative` | 128 | 3 | 2 | 133 |
| `@slow` | 12 | 5 | 0 | 17 |
| `@ui` | 51 | 1 | 0 | 52 |
| `@a11y` | 4 | 1 | 0 | 5 |
| No criterion tag (decision or rule only) | 47 | 6 | 1 | 54 |

**Criteria.** 148 criteria are retired by a decision. Of the 210 live criteria:
- 197 have every scenario passing;
- 11 have a failing or unrun scenario;
- 2 have no scenario.

The 11 are OFFB-3/AC15, OFFB-9/AC2, AC6, AC7, AC11, OFFB-11/AC3, AC12, OFFB-12/AC4, AC6, AC12 (not run) and OFFB-26/AC6.

**Decisions.** Of 90 decisions:
- 51 have every scenario passing.
- 13 have a failing scenario: E108, E109, E115, E122, E123, E124, Q104, Q107, D125, D129, D134, D143, D156.
- 3 have only an unrun scenario: D138, D151, D154.
- 23 have no scenario. Most of these are stack, retirement or documentation decisions (D101, D102, D124, D141, D157, D158). Q101 and Q102 have no scenario but are measured by the load test (section 5).

**Rules tested.** 19 rules were tested. 18 pass in full. NFR-10 has 4 passed, 1 failed, 0 not run, of 5.

## 3. Failures

### Failing scenarios

| # | Scenario | Criterion and decision | What happened | Cause and class |
|---|---|---|---|---|
| 1 | "the mark fails and reading back fails, but P is OFFBOARDING: the recovery job closes the entry as recovered" | OFFB-3/AC15, D134, E123 | No attempt record of P with result INTERRUPTED and recovered true was logged. | **Build bug.** The recovery job does close attempts as INTERRUPTED (4 times in the log of the lock-TTL backend). But it writes only the plain line "attempt {id} closed by the recovery job with result INTERRUPTED" (`Jobs.java:118`), not the attempt record. No line on either backend carries `"recovered":true`. This breaks OFFB-11/AC15 (every attempt record goes in the log) and D134. |
| 2 | "the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail" | OFFB-9/AC11, Q107, E123 | Same message. | **Build bug**, same cause as #1. |
| 3 | "the repeat after an interruption skips the checks, revokes what is left and completes" | OFFB-9/AC2, AC7, E124 | `requestedAt` differs: `.607071777Z` in the answer, `.607072Z` in the read. | **Build bug.** The 201 answer is built from an in-memory `Instant` with nanoseconds. PostgreSQL stores microseconds, so the read differs. OFFB-11/AC3 and D156 require the answer to equal the read. |
| 4 | "an INTERRUPTED attempt reads back with the counts of its answer" | OFFB-11/AC3 | Same `requestedAt` precision difference. | **Build bug**, same cause as #3. |
| 5 | "a read gives the same values later, also after a later attempt" | OFFB-11/AC12 | Same. | **Build bug**, same cause as #3. |
| 6 | "the confirmation answer equals the attempt as read" | D156 | Same. | **Build bug**, same cause as #3. |
| 7 | "an attempt survives a dump, drop and restore of the database" | D125, Q104, E122, E115 | Same. The restore itself worked: the attempt read back after the restore. | **Build bug**, same cause as #3. This is not a restore defect. |
| 8 | "a credential found REVOKED just before its revocation is skipped and not counted" | OFFB-9/AC6 (E116, A25) | A PATCH REVOKED was sent for c2. | **Stack bug in the build's stub, plus a spec gap.** The service reads the credential and skips REVOKED correctly (`OffboardingService.java:288-306`). The stub journal shows the suite's mapping (priority 1) answering REVOKED. Yet the answer actually returned was SUSPENDED. The build's WireMock extension `IdpState` (`applyGlobally`, E116/E124) replaced it with the status it kept from the service's own suspension a moment earlier. The run 4 build note asked for this exact case to be tested against the stub. This is the fourth run in a row that fails it (runs 2 to 5). See gap 2 in section 6. |
| 9 | "Kafka is down: the attempt completes, notification stays QUEUED, and is SENT within 30 seconds after Kafka is back" | OFFB-12/AC4, E108 | `KafkaTimeoutError` in the step "I off-board P". | **Suite bug.** `ensure_published` marks the Kafka position (`notices.mark()`) after Kafka has already been stopped. The service was never called. Step 45 flagged this scenario (SR-08) and the test writer changed it. The changed scenario was not run for real before handover, contrary to the offboarding run 2 lesson. |
| 10 | "a restart before the relay published still gives the e-mail, every copy with the same attempt id" | OFFB-12/AC6, Q107 | Same `KafkaTimeoutError` in "I off-board P". | **Suite bug, probable.** #9 aborted before its "Kafka is started again" step, so Kafka was most likely still down. The service was never called. |
| 11 | "a failed revocation interrupts the forced attempt; an ordinary repeat completes without checks" | OFFB-26/AC6 | The result was FORCED with revokedCredentials 1, not INTERRUPTED. | **Suite bug.** The step "the Identity Provider answers 503 to every revocation of P" changes only the suite's local model. P was already published by "P can be forced", and `publish_p` returns early for a published participant. So the 503 mapping never reached WireMock and the revocation succeeded. The build was not tested on this criterion. Run 4 also failed OFFB-26/AC6. |
| 12 to 14 | "a malformed query string or a wrong value of a declared parameter gives 400, never 500", examples @1.1 (`states=%zz`), @1.3 (`=PENDING`), @1.4 (`states=SOMETHING`) | D143 | 404 resourceNotFound "The path does not exist". | **Suite or harness bug, probable.** The build gives that answer only when the path matches no route (`ApiGate.java:124`). I sent the same four queries to the running build after the run, on a well-formed path. All four answered 400 invalidInput. So the build meets D143. The raw-query step (`when_steps.py:263`) sent a path the router did not match; the exact cause is not pinned. |
| 15 | "the participant list SC1 has no WCAG 2.1 AA violation" | NFR-10, D129, E109 | axe `label-content-name-mismatch` (serious) on `#status-filter-toggle`. | **Build bug and reading gap.** The visible text is not part of the accessible name (WCAG 2.5.3). The run 4 build note named this exact element and rule. The dialogs D1.1, D1.5 and D2.3 and the detail page now pass. |

### Not run

- **OFFB-12/AC12 "line breaks in the organization do not reach the subject or the message"** (D138, D151). **Suite bug.**
  - Earlier steps passed: one EmailNotification was published.
  - In `then_steps.py:1067-1077`, the regex loop variable `m` overwrites the notice. `m["headers"]` then fails on a regex match object.
  - The defect came in with the fix for SR-04, which was not run against the stack.
- **D154 `@wip`.** No realm user holds IATTR_M as a client role of another client; E114 provides only `operator-clientrole`.
  - Step 45 raised this as SR-17. The test writer kept it `@wip`.
  - **Spec gap**, still open (gap 6 in section 6).

### Fuzz findings

There are none. Schemathesis ran 7 operations, 30 examples each, seed 1: 0 failed checks, 0 findings, 0 server errors.

## 4. Traceability

| Measure | Value |
|---|---|
| Live criteria with all scenarios passing | 197 of 210 (94%) |
| Live criteria with at least one scenario | 208 of 210 (99%) |
| Live criteria with a code location in `TRACEABILITY.md` | 210 of 210 (100%). Every non-retired row names a file under `work/backend` or `work/ui`. |

**Criteria with no scenario:**
- **OFFB-2/AC5.** It is replaced by D154. The replacing scenario is `@wip` (no test user).
- **OFFB-12/AC8.** This is an AsyncAPI check in the build gate (D155), not behaviour. 70c confirms the build's AsyncAPI is identical to the decided spec (MACH-03 met).

No live criterion lacks code. One mismatch: the build's row for OFFB-2/AC5 still carries the old wording ("IATTR_M only as a client role" refused), although D154 replaced it. The D154 scenario with `operator-clientrole` (E114) passes.

## 5. Quality of the build

### Quality targets

| Decision | Target | Measured | Verdict |
|---|---|---|---|
| Q101 response time | p95 at most 3 s for offboard and confirm; at most 300 ms for reads; at most 500 ms for create and cancel; error rate below 0.1% | Measured with every stub delayed 100 ms and 1,000 attempts seeded (both in `load.json`).<br>p95: `offboardParticipant` 250 ms; `getOffboarding` 5 ms; `listForcedOffboardingRequests` 120 ms; `createForcedOffboardingRequest` 120 ms; `cancelForcedOffboardingRequest` 120 ms; `confirmForcedOffboardingRequest` 4300 ms (p50 also 4300 ms).<br>Error rate 0 over 1060 requests. | **Met** for 5 operations and the error rate. **Not met** for confirm. Confirm runs the checks again (`OffboardingService.java:157`). In the load data the Catalogue answers 503 for forceable participants, so the decided retries after PT1S and PT2S add about 3 s. This is a spec gap more than a build bug (gap 3). |
| Q102 throughput | 5 requests per second for 10 minutes on one instance | 1.77 requests per second over 598 s, 0 failures | **Not shown.** The load profile did not drive 5 requests per second (run 4 reached 4.24). The slow confirm holds users back. |
| Q103 limits | 16 KiB, reason 20 to 2000, one pending request, 20 agents, time limits, pool 10, 1 vCPU and 1 GiB | All limit scenarios pass (OFFB-3/AC12, AC14, OFFB-5/AC13, OFFB-25/AC5, OFFB-7/AC10). | **Partly met.** 70c: the check executor queue has no bound (`CheckRunner.java:39`), so D124 "agent executor bounded" holds only for the thread count. The `ui`, `stubs`, `agents` and `agents-tls` containers have no limits. |
| Q104 availability and recovery | 99.5%, RTO 4 h, RPO 24 h, daily dump | The restore scenario (D125, E122) fails only on the timestamp precision of failure #3. The health endpoints pass. | **Partly shown.** The figures are not measurable in a suite run (NFR-13: documented as provisional, D157). |
| Q105 design load and scaling | 1,000 participants, 5 concurrent operators | Not measured. | **Not measured:** it needs a scaled deployment (NFR-13). |
| Q106 maintainability | 80% line coverage, 60% mutation score, static analysis without HIGH, complexity at most 10 | JaCoCo line coverage 80.6% (60 backend tests). UI 82% (64 Vitest tests). PIT is configured but no score is reported. No static analyser is configured. | **Coverage met. Mutation score, static analysis and complexity not measured.** `QUALITY.md` says "TBD" instead of naming them as not measured; 70c rates NFR-13 partly met. |
| Q107 recoverability and shutdown | Stop within 20 s; recovery after a crash; outbox after restart | 2 passed, 2 failed, 0 not run, of 4. The failures are #2 (build bug) and #10 (suite). | **Partly met.** 70c: graceful shutdown is 20 s but calls run up to 60 s, so `operations.md` overstates. |
| Q108 observability | JSON logs with trace id, metrics, counters | 8 passed, 0 failed, 0 not run, of 8. | **Met by the suite.** 70c: the correlation id is missing on the check-pool threads (MSV-09, a MUST, partly met). The recovery job does not log the attempt record (#1). |

### Reuse

`REUSE.md` has one line per catalogue entry (REUSE-05 met). Three catalogue libraries are marked not available, with own code named for each: `simpl-http-client`, `participant-common` and `participant-fe-components`.

70c rates REUSE-01, REUSE-02, REUSE-03, REUSE-06 and REUSE-07 partly met, and REUSE-04, REUSE-05 and REUSE-09 met. `REUSE.md` leaves out four own-built pieces:
- the OAuth2 client-credentials and token-exchange client (`ServiceTokens.java:67-95`);
- the PEM key parsing (`AgentClient.java:255-264`);
- the percent-decoder and query parser (`Inputs.java:36-87`);
- the router (`Routes.java`).

### Main 70c findings

70c reviewed 153 rules:
- MUST: 29 met, 20 partly, 1 not met, 2 not applicable.
- SHOULD: 62 met, 24 partly, 3 not met, 12 not applicable.

| Finding | Rules |
|---|---|
| No class depends on an interface; the only unmet MUST. | CODE-11 |
| Secure defaults are incomplete: `/metrics` has no authentication on host port 8487; no security headers; Tomcat parsing relaxed (`rejectIllegalHeader=false`); repeated 401s are counted but not limited. | OWT-A02, OWT-A07, OWA-API8 |
| The correlation id is lost on worker threads; agent failure causes are not logged. | MSV-09, CODE-20 |
| No lint or static-analysis tooling. | CODE-55 |
| Logback instead of the Log4J wrapper, and an own exception base; neither is recorded. | CODE-21, CODE-52, CODE-33 |

**Disagreements with the build's documents:**
- `REUSE.md` completeness (REUSE-07).
- Q103 executor bound.
- Q106 "TBD".
- `operations.md` shutdown claim.
- `threat-model.md` I1 counts Tomcat threads as a DoS control.
- `QUALITY.md` marks ARCH-23 not applicable; 70c finds it met.

### Deviations

`DEVIATIONS.md` lists 17:
1. `PARTICIPANTS_SUBNET` 198.18.5.0/24 (E112, E118).
2. Correlation id sent to agents (A41 and AD-18 against D127).
3. 405 on GET of the offboardings collection (D142).
4. A front-controller filter instead of the Spring Security chain and MVC controllers (D153).
5. A JDK `HttpServer` instead of Actuator (E106).
6. 406 placed after 413 (D153 does not place 406).
7. `GET /v1/openapi.yaml` served without a token (D153).
8. No `GET /health` on the API (BLG-hlth-res).
9. OpenAPI path (BLG-doc-refdata).
10. No messaging gateway class (CODE-51).
11. No adapter named after a library (D124).
12. No OCSP check (SEC-18).
13. Plain transport in the stack.
14. Recovery timing (Q107).
15. Test secrets in compose.
16. A hidden VOID result outside the OpenAPI enum.
17. The test clock (E117).

70c finds these departures unrecorded: CODE-11, CODE-21, CODE-33, CODE-52, CODE-55, the unauthenticated `/metrics`, the missing security headers, the relaxed Tomcat settings and the `ui` container without limits.

### Scans (Trivy, HIGH and CRITICAL, step 70)

| Target | CRITICAL | HIGH | What `SECURITY-SCAN.md` says |
|---|---|---|---|
| deps | 0 | 0 | Fixed: lz4-java and snappy-java pinned (3 HIGH before). |
| backend | 0 | 0 | Fixed (12 HIGH before). |
| ui | 0 | 0 | Fixed (1 CRITICAL, 70 HIGH before). |
| stubs | 0 | 0 | Fixed (30 HIGH before). |
| agents-tls | 0 | 0 | Fixed (1 CRITICAL, 71 HIGH before). |
| certgen | 0 | 8 | "Not scanned separately"; one-shot container. **Not accounted for.** |
| apache-kafka-4.1.1 | 6 | 99 | Accepted: third-party test image. |
| quay.io keycloak 26.5 | 9 | 78 | Accepted: third-party test image. |
| postgres-16-alpine | 1 | 39 | Accepted: third-party test image. |
| wiremock 3.13.2 (agents) | 0 | 30 | Accepted: third-party test image. |

The scan confirms every fix the build claims for its own images. The reason given for accepting the third-party images ("the build profile fixes these images and their versions") is not accurate:
- The profile asks for "Keycloak 26.2 or later" and names no Kafka version.
- Run 4 used Keycloak 26.8.2 (0 CRITICAL, 5 HIGH) and its own Kafka image (16 HIGH).

This is a reading gap. A newer pinned image would have removed most of the 9 CRITICAL and 78 HIGH on Keycloak.

## 6. New spec gaps

These are questions for the owners that steps 20 to 30 did not raise. They go back to step 30 as findings R-nnn.

1. **Timestamp precision in the contract.** `offboarding-v1.yaml` does not fix the precision of `requestedAt` and `finishedAt`. Should the contract fix it (for example milliseconds, or at most microseconds) so that an answer and a later read stay equal (D156, OFFB-11/AC3, AC12)? The build defect is clear either way, but a fixed precision would stop it coming back.
2. **Stub state against a scenario's own answer (E116, E124).** When a scenario sets an explicit answer for a credential read (for example REVOKED), must it win over the status the Identity Provider stub keeps from the service's earlier PATCH? OFFB-9/AC6 cannot pass until this precedence is decided.
3. **Q101 for confirmation with a neighbour that does not answer.** `confirmForcedOffboardingRequest` runs the checks again. A forced off-boarding is the case where a check is NOT_POSSIBLE, and the decided retries (PT1S, PT2S) alone cost 3 s. Questions:
   - Does the 3 s p95 hold in that case?
   - Should confirmation run the checks again at all?
   - Should Q101 state the neighbour's behaviour as a load condition?
4. **VOID attempts (deviation 16).** A start entry closed without any change has no API result. Must it be readable through `getOffboarding`, and must the result enum list it?
5. **Place of 406 in the D153 order (deviation 6).** D153 lists 401, 403, 404, 405, 415, 413, 400 and does not name 406.
6. **A test user for D154.** E101 and E114 need a user with IATTR_M as a client role of another client (for example `operator-otherclientrole`). Raised in step 45 (SR-17), still open.
7. **Correlation id and traceparent on the notice (D127, D139).** Should the relay job carry the request's ids (stored with the outbox entry) or its own run id? Raised in step 45, not decided.
8. **Lock expiry across instances (E123, OFFB-4/AC4).** Is the expiry stored when the lock is taken, or judged with each instance's own TTL?
9. **The token for the single credential read before a revocation (D150).** Is it the exchanged operator token or the service token?
10. **Order of the two 409 invalidState rules for a forced request (OFFB-25/AC3, AC4).** Which comes first: the status and authority check, or "no forceable attempt"?
11. **Graceful shutdown against the call deadline (Q107, E107).** A 20 s stop cuts off calls that may run 60 s. Is the recovery job the accepted path, or must the shutdown timeout follow the call deadline?
12. **Bounded executor (D124, NFR-05).** Does "agent executor bounded" include a bounded queue, with a rejected check ending as NOT_POSSIBLE?
13. **Security defaults for a stack-only build (OWT-A02, OWT-A07).** Decide:
    - security headers on nginx and the API;
    - whether the management port may be published to the host without authentication;
    - whether limiting repeated 401s belongs to the gateway.
14. **Code rules in a stack-only build.** Decide how CODE-11 applies (for example, client and store ports as interfaces). Decide whether CODE-21, CODE-33 and CODE-52 apply when the Simpl libraries are not available.
15. **Third-party image versions.** Should the build profile pin the newest patch of Keycloak, Kafka and PostgreSQL, or should open CRITICAL findings in test images block the finish line?

## 7. Compared with earlier runs

Run 4 used the same input set, without D144 to D158 and E122 to E124.

| Measure | Run 4 | Run 5 |
|---|---|---|
| Scenarios | 282 passed, 26 failed, 0 not run, of 308 | 304 passed, 15 failed, 2 not run, of 321 |
| Live criteria with all scenarios passing | 186 of 210 | 197 of 210 |
| Decisions with all scenarios passing | 26 of 72 | 51 of 90 |
| Fuzz | 6 findings, 1 server error | 0 findings, 0 server errors |
| Load | All p95 met, but confirm had 6 requests, no stub delay and no seeded data; 4.24 requests per second | Q101 conditions applied (100 ms stubs, 1,000 attempts); confirm misses at 4300 ms; 1.77 requests per second |
| Keycloak image scan | 26.8.2: 0 CRITICAL, 5 HIGH | 26.5: 9 CRITICAL, 78 HIGH |

**Run 4 failures that are gone (20 of 26):**
- OFFB-3/AC2 (D148)
- the 2000-character reason (OFFB-3/AC12)
- 405 with Allow @1.9 and @1.10 (OFFB-3/AC16, D142)
- OFFB-5/AC6 @1.1 and @1.2
- 150 credentials in pages (OFFB-9/AC10)
- OFFB-9/AC12
- OFFB-4/AC1
- OFFB-11/AC2
- OFFB-12/AC5
- OFFB-12/AC7
- OFFB-25/AC13 (D131)
- OFFB-25/AC21
- OFFB-26/AC10
- OFFB-26/AC11
- OFFB-26/AC12
- the correlation id on neighbour calls (D127, NFR-08)
- the two dialog accessibility scenarios (D129)

The store-down case of OFFB-11/AC18 now passes too.

**Still failing or not run (6 of the 26):**
- **OFFB-9/AC6.** Now caused by the build's stub, not the service. Failed in runs 2, 3, 4 and 5.
- **OFFB-3/AC15.** Now the missing recovery log record.
- **OFFB-12/AC12.** The 255-character half is retired by D151. The line-break half did not run because of a suite error.
- **OFFB-26/AC6.** A suite bug in run 5.
- **D125 restore.** Now only timestamp precision.
- **The participant list accessibility check.** Same element as in run 4.

**New in run 5.**
- The timestamp precision defect is new. It shows in 5 scenarios, partly because D156 adds new "answer equals read" checks.
- The recovery-record defect is new (2 scenarios).
- Three suite defects came in with changes made after the step 45 review: OFFB-12/AC4, the OFFB-12/AC12 error and probably OFFB-12/AC6. None of these changes was run against the stack before handover.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default, sonnet
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic, models sonnet).
