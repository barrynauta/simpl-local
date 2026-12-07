# Offboarding run 1 (Simpl-Open): final report

## 1. In short

- **What was built:**
  - The Offboarding backend `offboarding-be`: Java 21, Spring Boot 4.1.3, PostgreSQL 16, Kafka, Keycloak 26.8.2, and WireMock stubs for the neighbours and agents.
  - The off-boarding UI for OFFB-18, 19, 20 and 27: Vue 3, PrimeVue unstyled, Tailwind and nginx (decisions E109 and D111). The UI was built in a second budget pass.
  - The scope follows D102: stories OFFB-1 to 12, 18 to 20 and 25 to 27.
- **How it scored:**
  - 275 of 306 scenarios passed (90%). 21 failed and 10 were not run (7 `@wip`, 3 `@store-down`).
  - 179 of the 199 live criteria have every scenario passing (90%).
  - 14 of the 33 decisions have every scenario passing. 13 decisions have no scenario.
- **What it means:**
  - The backend is in good shape. Only 3 of the 225 API scenarios failed. Every API feature passes in full except one scenario each in OFFB-2, OFFB-9 and OFFB-11, and none of those three is a wrong refusal or a wrong order of changes.
  - 18 of the 21 failures are in the UI. 9 of them come from one UI defect: the UI cannot read the problem type out of the URN, so every 409 shows the "unexpected answer" text.
  - 5 failures point at spec gaps rather than the build:
    - OFFB-9/AC6: "already revoked" is not defined.
    - 3 accessibility scenarios: the decided aria texts fail WCAG 2.5.3.
    - OFFB-19/AC14: a 400 with an unknown problem type.
  - One failure (the expired-token case of OFFB-2/AC4) did not run its check. The token lifespan of the realm is too long for the test.
- **What was not measured:**
  - No load test (`load.json`), fuzz run (`fuzz-summary.md`) or design review of step 70c (`design-review.md`) exists for this run. So Q101 and Q102 are not measured, and there are no fuzz findings and no 70c verdicts.
  - Own line coverage is 75.6% against the 80% target of Q106. No mutation score was measured.
- **Scans:** the component's own images and dependencies are clean. All open HIGH and CRITICAL findings are in third-party images (Kafka, PostgreSQL, WireMock, Keycloak), and the build accepted each with a reason.

## 2. Results

### Per feature

| Feature | Passed | Failed | Not run |
|---|---|---|---|
| OFFB-1 off-board, all checks pass | 7 | 0 | 0 |
| OFFB-2 role IATTR_M | 14 | 1 | 1 (wip) |
| OFFB-3 refusals | 20 | 0 | 3 (2 store-down, 1 wip) |
| OFFB-4 lock | 10 | 0 | 2 (wip) |
| OFFB-5 contract check | 16 | 0 | 0 |
| OFFB-6 resource descriptions | 8 | 0 | 0 |
| OFFB-7 check not possible | 26 | 0 | 0 |
| OFFB-8 stopped | 12 | 0 | 0 |
| OFFB-9 interrupted, repeat | 14 | 1 | 0 |
| OFFB-10 Tier 1 accounts | 11 | 0 | 0 |
| OFFB-11 record | 24 | 1 | 2 (1 store-down, 1 wip) |
| OFFB-12 e-mail | 11 | 0 | 2 (wip) |
| OFFB-25 forced request | 26 | 0 | 0 |
| OFFB-26 forced confirm | 13 | 0 | 0 |
| OFFB-18 start from the list (UI) | 16 | 1 | 0 |
| OFFB-19 result (UI) | 24 | 6 | 0 |
| OFFB-20 and OFFB-27 status and forced dialogs (UI) | 21 | 8 | 0 |
| Accessibility WCAG 2.1 AA (UI) | 2 | 3 | 0 |
| **Total** | **275** | **21** | **10** |

API scenarios: 212 passed, 3 failed and 10 not run, out of 225. UI scenarios: 63 passed and 18 failed, out of 81.

### Per tag kind

| Tag kind | Passed | Failed | Not run |
|---|---|---|---|
| positive (no `@negative`) | 154 | 10 | 4 |
| `@negative` | 121 | 11 | 6 |
| `@slow` | 31 | 1 | 0 |
| `@fault` | 7 | 0 | 0 |
| `@ui` | 63 | 18 | 0 |
| `@a11y` | 2 | 3 | 0 |
| `@wip` | 0 | 0 | 7 |
| `@store-down` | 0 | 0 | 3 |

The 3 `@store-down` scenarios were not run because the suite's `store-down` mode was not run in this run. There is no `reports/store-down.json`.

### Criteria and decisions

- **Live criteria:** 199, plus 123 retired by D102.
  - 199 have a scenario (100%).
  - 179 have every scenario passing (90%).
  - 11 have a failing scenario.
  - 9 have only scenarios that were not run.
- **Decisions:** 33.
  - 20 have a scenario (61%).
  - 14 have every scenario passing (42%): D104, D105, D106, D108, D112, D113, E102, E103, E105, E107, E110, Q103, Q105 and Q107.
  - Decisions with a failing scenario: D103 (1 of 70), D111 (2 of 8), E101 (1 of 33), E109 (18 of 81) and Q108 (1 of 7).
  - E108 has none failing, but 3 of its 10 scenarios (`@store-down`) did not run.
  - Decisions without a scenario: D101, D102, D107, D109, D110, D114, D115, E104, E106, Q101, Q102, Q104 and Q106.
- **Rules:** 28 rule ids are tagged.
  - Failing: NFR-10 (4 of 6 failed), BLG-err-problem (1 of 60), NFR-08 (1 of 7) and OWASP-08 (1 of 10).
  - Every other tagged rule passes in full.

## 3. Failures

### Build bugs

1. **The UI does not recognise any problem type** (9 scenarios):
   - Scenarios:
     - OFFB-19 "409 invalidState shows that the off-boarding is not allowed" (OFFB-19/AC8).
     - OFFB-19 "409 resourceInUse shows that another off-boarding runs and does not resend" (OFFB-19/AC9).
     - OFFB-19 "The text for 409 invalidState follows the participant as read again", rows @1.1, @1.2 and @1.3 (OFFB-19/AC16).
     - OFFB-27 "409 answers to a confirmation or cancellation show their text and are not resent", rows @1.1 to @1.3, and "A 409 answer to a cancellation shows its text and is not resent" (OFFB-27/AC7).
   - Cause:
     - `ApiError.kind` in `ui/src/api.ts` takes the last part of the problem type after `/` or `#`.
     - The contract (D101) and the backend use URNs of the form `urn:problem-type:simpl:offboarding:invalidState`, so the parts are separated by colons.
     - As a result, `kind` is never `invalidState`, `resourceInUse` or `sameOperator`, and every 409 falls through to `offb.error.unexpected`.
   - Fix: split on `:` as well. One fix should clear all 9 scenarios.
2. **The review dialog does not show the checks:**
   - Scenario: OFFB-27 "The second operator reviews and confirms" (OFFB-27/AC4).
   - Cause:
     - In the `review` state, the dialog shows the requester, the time, the reason and the expiry from the forced request.
     - It never reads the attempt named by `basedOnOffboardingId`, so it cannot list the checks that could not be performed, which AC4 asks for.
3. **No paging in the participant list** (3 scenarios):
   - Scenario: OFFB-20 "The filter and page survive a visit to the detail page, a dialog and a reload", rows @1.1 to @1.3 (OFFB-20/AC10). All 3 fail with "no control to go to page 2".
   - Cause: the build lists this as a deviation ("SC1 paging" in `DEVIATIONS.md`): the paging parameters of listParticipants were not in the input.
   - This is a build gap that rests on a spec gap (R-006).
4. **The attempt record is not structured in the log line:**
   - Scenario: OFFB-11 "The structured log line of an attempt holds every member of the record" (OFFB-11/AC15, Q108, NFR-08). It fails on "revokedCredentials not in the log line".
   - Cause:
     - `OffboardingService.logRecord` writes the whole record as one escaped JSON string in the field `offboarding`.
     - The values are in the line, but the members are not fields of the structured line.
     - Q108 asks for structured JSON logs with the full record, so this is most likely a build bug.
   - The exact shape the owners want is asked in R-003.
5. **Keyboard focus never reaches the dialog's button:**
   - Scenario: OFFB-18 "Keyboard focus stays in the dialog and returns to the organisation link after Close" (OFFB-18/AC11, NFR-10).
   - Symptom: Tab moved only between the status filter and the page body, so the Off-board button in the list was never reached.
   - Likely cause: the list's links and actions are not in the tab order when the step starts. The cause is not confirmed from the code, so treat this as a probable build bug for the UI owner to check.

### Spec gaps

6. **"Already revoked" is not defined:**
   - Scenario: OFFB-9 "A credential revoked by someone else meanwhile does not interrupt and is not counted" (OFFB-9/AC6, D103). It fails on "revokedCredentials: 2 != 1".
   - What the suite does: step 45 flagged this scenario (SR-09) and asked owner question 1. The test writer kept the scenario and made the stub answer the PATCH REVOKED with 200 and a credential already REVOKED, following ARCHITECTURE section 6 ("is accepted and changes nothing").
   - What the build does (BUILD-LOG gap 3): it reads the credential back only after a failed PATCH, so a 200 counts as a revocation.
   - Both readings follow the text. The question for the owner is R-001.
7. **The decided aria texts fail WCAG 2.5.3** (3 scenarios):
   - Scenarios: "The participant list has no WCAG 2.1 AA violation", "The participant detail page has no WCAG 2.1 AA violation" and "The forced off-boarding review dialog has no WCAG 2.1 AA violation" (NFR-10, D111, E109).
   - Every node that axe flags is `label-content-name-mismatch` on a button.
     - Visible label "Repeat off-boarding", aria-label "Repeat the off-boarding of {organization}".
     - Visible label "Review forced off-boarding", aria-label "Review the forced off-boarding of {organization}".
   - These texts come from `specs/ux/texts.json`, which the build was told to use as given (D111, U1). The accessible name does not contain the visible text, so the decided catalogue itself fails WCAG 2.5.3.
   - The question for the owner is R-004.
8. **A 400 with an unknown problem type:**
   - Scenario: OFFB-19 "400, 406 or an unknown answer shows the matching text and does not resend", row @1.4 "400 unknownType" (OFFB-19/AC14).
   - The suite expects the unexpected-answer text. The build shows the invalid-input text, because it picks the text by status code for 400.
   - AC14 lists both "400 invalidInput" and "another problem type" without saying which wins when the status is known and the type is not. The question for the owner is R-005.

### Environment and test

9. **The realm's token lifespan is too long to test expiry:**
   - Scenario: OFFB-2 "A token signed by the realm but used after its expiry gets 401" (OFFB-2/AC4, E101, OWASP-08, `@slow`).
   - The step stopped before it called the API: "token lifespan too long for this test: 904s to wait". So the build was not exercised.
   - Step 45 asked for this scenario (SR-04), and the test writer added it in 45b.
   - E101 does not fix the access-token lifespan, and the realm uses about 15 minutes. The question for the owner is R-002.
   - The other five OFFB-2/AC4 scenarios pass.

### Fuzz findings

There is no `fuzz-summary.md` in `report/`, and `RUN.json` has no fuzz step. The fuzz run of the build profile (`fuzz` block, max 30 examples, seed 1) was not run, so there are no fuzz findings to classify.

## 4. Traceability

| Measure | Share |
|---|---|
| Live criteria with a passing scenario (all scenarios passing) | 179 of 199 (90%) |
| Live criteria with at least one scenario | 199 of 199 (100%) |
| Live criteria with code according to `TRACEABILITY.md` | 198 of 199 |

- **Code mapping:**
  - `TRACEABILITY.md` maps every built story to code, but in ranges ("OFFB-3/AC1 to AC14") rather than criterion by criterion.
  - Only OFFB-12/AC8 (the AsyncAPI artefact, "input file unchanged") names no code.
  - OFFB-4/AC1 to AC10 have code but no own test ("not covered by an own concurrency test").
- **Criteria with no scenario that ran** (9):
  - `@wip`, not reachable black box: OFFB-2/AC5, OFFB-3/AC10, OFFB-4/AC8, OFFB-4/AC9, OFFB-11/AC11, OFFB-12/AC8 and OFFB-12/AC11.
  - `@store-down`, mode not run: OFFB-3/AC7 (2 scenarios) and OFFB-11/AC10.
- **Criteria with a failing scenario** (11): OFFB-2/AC4, OFFB-9/AC6, OFFB-11/AC15, OFFB-18/AC11, OFFB-19/AC8, OFFB-19/AC9, OFFB-19/AC14, OFFB-19/AC16, OFFB-20/AC10, OFFB-27/AC4 and OFFB-27/AC7.
- **Partly covered:** COVERAGE.md marks some criteria as partly covered, so a pass there is weaker evidence:
  - OFFB-1/AC3, OFFB-2/AC4, OFFB-3/AC9, OFFB-6/AC5, OFFB-7/AC4, AC9, AC12 and AC14.
  - OFFB-10/AC1, OFFB-11/AC4, AC14 and AC15, OFFB-12/AC6 and AC10, and OFFB-25/AC6.
  - For OFFB-7/AC4, AC12 and AC14, a build without the security check would pass as well. Step 45 raised this (SR-07, SR-08 and SR-40), and the test writer rejected or marked it because E103 offers no observable host.

## 5. Quality of the build

### Quality targets

| Decision | Target | Measured | Verdict |
|---|---|---|---|
| Q101 response time | p95 3 s for offboard and confirm, 300 ms for reads, at the Q105 load | Not load tested. `load.json` is absent. One smoke off-boarding took about 0.5 s (`QUALITY.md`) | Not measured |
| Q102 throughput | 5 rps for 10 minutes, 1 off-boarding per second | No load run | Not measured |
| Q103 limits | 16 KiB body, reason 20 to 2000 characters, E107 times, breaker, pool 10, at most 20 agents | 15 scenarios pass (413, 406, reason bounds, 10, 30 and 60 s, breaker) | Met where tested |
| Q104 availability, backup | 99.5%, RTO 4 h, RPO 24 h, restore drill in step 70 | Backup and restore commands are written in `QUALITY.md`. The restore was not exercised and no step 70 drill output exists | Not measured |
| Q105 scaling | Stateless, two instances | Two backends share the store. 1 scenario passes | Met |
| Q106 maintainability | 80% line coverage, mutation score 60%, no HIGH static findings, complexity at most 10 | JaCoCo: 75.6% lines (915 of 1211), 55.2% branches, 79.0% instructions. No mutation test and no static analysis | Not met (coverage). Mutation score and static analysis not measured |
| Q107 shutdown, recovery | 20 s graceful shutdown, recovery within lock expiry plus one interval, outbox at least once | 3 scenarios pass, including the backend kill and the Kafka stop (`@fault`) | Met where tested |
| Q108 observability | Structured logs with the full record, metrics, D113 counter | 6 of 7 pass. The record is logged as one escaped string (failure 4) | Partly met |

NFR-13: the build profile names no measurement for it, and no report covers it. It was not measured.

### Reuse

- `REUSE.md` lists reuse for every capability, and the stack follows the catalogue:
  - Keycloak with RFC 8693 token exchange.
  - Spring Security resource server.
  - PostgreSQL with Flyway and JdbcClient.
  - Kafka with a transactional outbox.
  - Resilience4j.
  - Apache HttpClient 5.
  - Micrometer.
  - Spring structured logging.
  - WireMock.
  - Vue, PrimeVue, Tailwind and oidc-client-ts.
- The small own-built parts each carry a reason:
  - Problems class: the contract fixes the exact members.
  - CIDR check: no library in the stack offers it.
  - base58btc encoder: no multibase library in the stack.
  - Retry loop with the decided waits.
  - Advisory-lock wrapper.
- The UI did not reuse the Simpl participant-fe-components library ("upstream source, not read").
- There are no 70c verdicts on the `REUSE-` rules, because `design-review.md` does not exist for this run.

### 70c findings

None: the design review of step 70c did not produce output.

### Own tests

- Unit and integration tests run in `mvn verify` with JaCoCo: 75.6% line coverage.
- What the build log says is missing:
  - No own concurrency test of the lock across two instances.
  - No own test of the recovery job.
  - No own test of the circuit breaker against real TLS.
  - No mutation test.
- The UI has a 6-check Playwright smoke (`ui/e2e/ui-check.mjs`). It does not cover D1.5 to D1.8, the D1.7 errors, the 75 s limit or D2. Those are where most UI failures above sit.

### Deviations (`DEVIATIONS.md`)

| Rule or decision | Deviation |
|---|---|
| E109 | Native multi-select for the status filter instead of PrimeVue MultiSelect |
| D111, U1 | Two texts are not in `texts.json` ("Reason" in the existing credential flows, "Renew") |
| SCREENS.md SC1 | Every user without IATTR_M gets the read-only view, not only NOTARY |
| SC1 paging | No paging control (failure 3) |
| E102 | The stateless stubs show the old status after an off-boarding |
| API-65 | EmailNotification is plain JSON, not CloudEvents. AD-13 decides this |
| D26 | Service tokens and mTLS (AD-15) |
| Q106 | Coverage below target, no mutation test, no static analysis |
| Q101, Q102 | No load test |
| OWT-A03, OWT-A08 | The three locally built images are tagged by version, not pinned by digest |
| Contract Problem enum | 405 uses `methodNotAllowed`, which is not in the enum |
| E110 | Test secrets in `work/.env` |
| Third-party images | HIGH and CRITICAL findings left open (see the scan table below) |

The build states that it did not check the 405 rules one by one.

### Scans

| Target | Orchestrator scan (CRITICAL / HIGH) | Build's SECURITY-SCAN.md (after) | Build's handling |
|---|---|---|---|
| deps (Maven) | 0 / 0 | 0 / 0 | lz4-java and snappy-java pinned |
| offboarding-be:1.0.0 | 0 / 0 | 0 / 0 | Same, plus `apk upgrade` |
| certs:1.0.0 | 0 / 0 | 0 / 0 | pip and setuptools removed |
| ui:1.0.0 | not scanned by the orchestrator | 0 / 0 (was 2 / 25) | `apk upgrade`, curl removed |
| apache-kafka 4.1.1 | 6 / 99 | 6 / 99 | Accepted: test broker only. kafka-clients CVE-2026-33557 is fixed in 4.1.2, and the upgrade was not done (budget) |
| postgres 16-alpine | 1 / 39 | 1 / 39 | Accepted: newest digest. The gosu CRITICAL is not reachable |
| wiremock 3.13.2 | 0 / 30 | 0 / 30 | Accepted: test stub. Pebble is never started |
| keycloak 26.8.2 | 0 / 5 | 0 / 5 | Accepted: vendor image. A newer 26.x digest was not evaluated |

- The independent scan matches the build's own figures on every target it covers.
- The orchestrator scan did not include the UI image, so the build's 0 / 0 for it has not been checked independently.
- The Kafka image is the largest open item. A move to Kafka 4.1.2 or later would remove the CRITICAL in kafka-clients.

## 6. New spec gaps

These questions come from the build log and the failures. Steps 20 to 30 did not raise them. They go back into step 30 as findings.

1. **R-001 (OFFB-9/AC6, ARCHITECTURE section 6, D103):** How does the Identity Provider answer a PATCH REVOKED on a credential that is already revoked: 200 with no change, 409, or something else? With a 200, how must the service tell it apart from its own revocation so that it does not count it? For example, must it read the credential first?
2. **R-002 (OFFB-2/AC4, E101):** What access-token lifespan does the test realm use? Is there a client that issues correctly signed tokens with another audience or issuer? Without both, the expiry, audience and issuer checks cannot be proven black box.
3. **R-003 (Q108, OFFB-11/AC15):** In what shape must the attempt record appear in the log line: as top-level fields, as a nested JSON object, or is an embedded JSON string enough?
4. **R-004 (D111, NFR-10, texts.json):** The aria-labels `participants.action.repeatOffboard.aria` and `participants.action.reviewForced.aria` do not contain the visible label, so they fail WCAG 2.5.3. Which do the owners change: the aria text (for example "Repeat off-boarding of {organization}") or the visible label?
5. **R-005 (OFFB-19/AC14):** For an answer with a known status (400) but an unknown problem type, which text shows: the one for the status, or the unexpected-answer text?
6. **R-006 (OFFB-20/AC10, SC1):** What paging parameters and page size does listParticipants take ("as published" is not in the input), and how does the list show its pages?
7. **R-007 (OFFB-10/AC1, I13):** In what field or header is the operator's user id passed to Users and Roles? The build chose `X-Simpl-Operator-Id`.
8. **R-008 (Q103, Q105):** What happens to a participant with more than 20 VALID agents? The build asks the first 20 and gives NOT_POSSIBLE for the contract check.
9. **R-009 (listForcedOffboardingRequests):** For an unknown participant, is the answer 404 or an empty list? The build gives an empty list.
10. **R-010 (OFFB-26, confirm):** When a request is both not pending and confirmed by its own requester, which 409 comes first: `sameOperator` or `invalidState`?
11. **R-011 (contract, 405):** 405 has no problem type in the contract enum. Should the contract add `methodNotAllowed`?
12. **R-012 (D108, smoke and load):** Smoke and load need an agent that answers by default, but D108 says an agent without an answer set gives 404. Which host may carry a default answer?
13. **R-013 (E103, D104, OFFB-7/AC4, AC12, AC14):**
    - Does each agent host get its own certificate and credentialId?
    - Are agents and the per-agent breaker keyed by tier2Fqdn or by credentialId?
    - Will the stack add a reachable host outside `.example` and a journaled endpoint behind `agent-private.example`? If not, these criteria are recorded as not verifiable black box.
14. **R-014 (OFFB-4/AC8, AC9, OFFB-3/AC10, OFFB-11/AC11, OFFB-12/AC11, E108):**
    - May tests pause the backend container, or use a fault hook, to make an attempt outlive its lock?
    - May tests force an unexpected 500?
    - May tests restart the backend with a bad configuration?
    - If not, the owners should record these criteria as not verifiable black box.
15. **R-015 (OFFB-12):** May the 201 answer show SENT instead of QUEUED when the relay is quick? Is the e-mail body format fixed (paragraphs, wrapping)?
16. **R-016 (D112):** How is the expiry computed across a DST change in the GA time zone, and for a request made on a Saturday or Sunday?
17. **R-017 (Q102):** Does the setup off-boarding of a forced cycle count towards the 1 off-boarding per second?
18. **R-018 (OFFB-3, OFFB-11, AD-24):** Two cases have no decided answer:
    - If the read back after a failed OFFBOARDING mark also fails, is the answer 503 with the start entry left for recovery?
    - If the store is lost after changes, is the answer 201 with the record written later as recovered?
    The build chose both.
19. **R-019 (SCREENS.md SC1):** Who sees the read-only list: only NOTARY, or every logged-in user without IATTR_M?
20. **R-020 (E102, OFFB-19):** The stubs keep no state, so after an off-boarding the list and detail re-read show the stub's fixed status. Is that accepted for the criteria that check "status as read again", or should the stub change status after the PUT?

## 7. Compared with earlier runs

`RUN.json` names no earlier run of this component ("first run of this component"). It points to Onboarding runs 1 to 3 for the method and the harness only, so there are no figures to compare.

Within this run, an earlier API-only pass was taken before the harness fix and before the UI was built (`REPORT-api-before-harness-fix.md`):

| Measure | Before the harness fix, no UI | Final |
|---|---|---|
| Scenarios passed | 136 of 301 (45%) | 275 of 306 (90%) |
| Criteria with all scenarios passing | 90 of 199 | 179 of 199 |
| Decisions with all scenarios passing | 4 of 33 | 14 of 33 |

The gain came from two things, and the backend code did not change between the two passes:

- The harness fixes T1 to T5 (`ADDENDUM-HARNESS.md`): the journal window, the Kafka reader option and the stub reset. They changed no feature file or expected value.
- Building the UI.

The run cost about 43 USD in agent spend, with the UI pass as the largest single item (15.35 USD).
