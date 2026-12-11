# Onboarding run 6: final report

## 1. In short

- **What was built:** the Simpl-Open Onboarding component, run 6 of the spec-driven factory.
  - Backend: Java 21, Spring Boot 4.1.3, PostgreSQL 16 with Flyway, 42 onboarding v1 operations.
  - UI: Angular on EUI.
  - Stack: the IAA slice (Keycloak 26.4.7 and tier-1-gateway 3.0.5, unchanged), WireMock stubs, Apprise and Mailpit, three backend variants (normal, eIDAS off, store down) and two UIs.
- **How it scored:** after one fix round, 727 passed, 11 failed, 9 not run, of 747 scenarios.
  - Not blocked by regressions: 32 regression scenarios passed, 0 failed, 0 not run, of 32. They cover all 21 REG ids.
  - Fuzzing found 0 server errors and 12 findings that no decision explains.
  - Backend line coverage is 92.2 % against a target of 80 %.
- **What it means:** none of the 11 failures is a confirmed build bug.
  - 6 are test bugs: 4 API scenarios and 2 UI scenarios.
  - 5 are UI criteria that a decision contradicts but has not retired (spec gaps).
  - 4 of the 6 test bugs came from changes made to answer the step 45 review: the SR-10 change to the stub journal mark and the SR-24 change that added an IN_PROGRESS row.
  - So the run is close to run4-fix on merit, but not at zero failures. A person must fix the suite and settle 4 decision conflicts before the rest of the score means anything.
- **Main risk outside the scenarios:** the 70c design review rates the backend as failing open if anything gets past the gateway.
  - It checks no role on approve or on template operations, and it trusts unsigned tokens (E2).
  - Port 8394 publishes the full API on all interfaces, and port 8397 on loopback.

## 2. Results

### Scenarios, overall and per group

| Group | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| API features (01 to 19) | 420 | 4 | 3 | 427 |
| UI features (step 60) | 270 | 7 | 6 | 283 |
| Store down (20) | 5 | 0 | 0 | 5 |
| Regression (REG-001 to REG-021) | 32 | 0 | 0 | 32 |
| **All** | **727** | **11** | **9** | **747** |

The 9 scenarios that did not run:
- 3 are `@wip`. Two need a test-only override for the stuck-evaluation timeout and the retention period, which no input names. The third cannot be forced through the API (SIMPL-20623/AC5).
- 6 are `@manual`. Three are the external-provider parts of D66, two check documentation, and one is SIMPL-8500/AC10, whose maximum D8 drops.

### Per tag kind

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion tag (`@AC_...`) | 543 | 8 | 9 | 560 |
| Decision tag (`@Dnn`) | 438 | 5 | 6 | 449 |
| Rule tag (OWA, NFR, MSV, BLG) | 93 | 1 | 0 | 94 |
| `@regression` | 32 | 0 | 0 | 32 |
| `@negative` | 256 | 0 | 0 | 256 |
| `@a11y` | 6 | 0 | 0 | 6 |
| `@manual` | 0 | 0 | 6 | 6 |
| `@wip` | 0 | 0 | 3 | 3 |

A scenario can carry several kinds, so the rows overlap.

### Per feature: features with a failure or a scenario not run

Every other feature passed all its scenarios. That covers API features 01 to 07, 09, 10, 13, 16, 18 and 19, store down, all 21 regression features, and 54 of the 64 UI features.

| Feature | Passed | Failed | Not run |
|---|---|---|---|
| 08 Documents of an onboarding request | 41 | 1 | 0 |
| 11 Rule evaluation and the outcome | 24 | 2 | 0 |
| 12 Approval and participant | 9 | 1 | 0 |
| 14 Deletion | 12 | 0 | 1 |
| 15 eIDAS (main backend) | 22 | 0 | 1 |
| 17 Expiry and jobs | 3 | 0 | 1 |
| ui SIMPL-17750 | 1 | 1 | 0 |
| ui SIMPL-21608 | 1 | 2 | 0 |
| ui SIMPL-23304 | 3 | 1 | 0 |
| ui SIMPL-8228 | 6 | 1 | 0 |
| ui SIMPL-8500 | 9 | 2 | 1 |
| ui SIMPL-20250 | 8 | 0 | 1 |
| ui SIMPL-20516 | 4 | 0 | 1 |
| ui SIMPL-22684 | 9 | 0 | 1 |
| ui SIMPL-246 | 3 | 0 | 1 |
| ui SIMPL-255 | 3 | 0 | 1 |

### Criteria and decisions

**Criteria:**
- 530 criteria are live. Another 72 are retired by D74. The tag `SIMPL-24286/AC3` names a criterion the verifier counts as retired (see gap 4 in section 7).
- 502 of the 530 have a scenario (95 %).
- 481 of the 530 have all their scenarios passing (91 %).

**Decisions:**
- 78 decisions are listed.
- 44 have a scenario (56 %).
- 33 have all their scenarios passing (42 %).
- Decisions with a failing scenario: D8, D10, D14, D17, D22, D52 and D74.
- Of the 34 decisions without a scenario, 21 are dropped: D16, D23, D31, Q1 to Q8, D55, D59 to D61, D69 to D73 and D76.
- The other 13 are D1, D2, D19, D32, D35, D65 and E1 to E7. These are source-order, scope and environment decisions, plus D35, which the UI cases apply without a tag.

**Rules:** 9 rules are tested. One failed: `OWA-API10`, through the same journal test bug as the D22 scenario.

## 3. Failures

### Failing scenarios

| # | Scenario | Cause | Kind |
|---|---|---|---|
| 1 | `08_documents.feature:230` "Documents can be read in every status: IN_PROGRESS" (D10) | The setup helper `drive_to` uploads no document for IN_PROGRESS (`domain.py:518`), so `content` is correctly absent. The row was added in answer to SR-24. The code writer could not reproduce it, which fits. | Test bug |
| 2 | `11_evaluation.feature:164` "The validator is called with a bearer token of the onboarding service account" (D22, OWA-API10) | **Journal mark bug.** After the SR-10 change, `_since` excludes journal entries by `id`, but WireMock's `/__admin/requests/find` returns entries without an `id` field (checked on the running stub). So the mark holds `{None}` and every later positive check finds nothing. Other scenarios reach SUCCESS against a validator that answers 401 without a token, which shows the token is sent. | Test bug |
| 3 | `11_evaluation.feature:226` "A rule changed after the request was created is evaluated as it was when linked" (D8, D52) | Same journal mark bug. | Test bug |
| 4 | `12_approval_and_participant.feature:12` "Approval creates the participant and assigns the request's attributes" (D17, SIMPL-5504/AC1) | Same journal mark bug. The stub journal holds the create call for "Org R1 f84d379fab" at 17:03:08Z, with `participantType: CONSUMER`, 1 ms before the approval log line. The build did what D17 asks. | Test bug |
| 5 | ui SIMPL-17750 AC2 (download disabled once installed) | D78 decides that once a credential is linked, "the button stays enabled and downloads the same credential". COVERAGE.md checks the criterion as written anyway. The build follows D78. | Test bug (the suite misreads a decision). The criterion should also be retired: gap 2 |
| 6 | ui SIMPL-21608 AC3 (creation form after first login) | D67 says "after login go to the request list (upstream)". D67 and D74 also call this criterion live and say it lands on the form. Step 45 flagged it (SR-17, question 6). The test writer kept it "as written". | Spec gap (ambiguous decision): gap 1 |
| 7 | ui SIMPL-21608 AC4 (resume lands on the request) | Same D67 conflict. | Spec gap: gap 1 |
| 8 | ui SIMPL-23304 AC3 (legacy URL opens the existing request) | D67 says "legacy URL application/request redirects to the creation page". D67 also lists this criterion as live. | Spec gap: gap 1 |
| 9 | ui SIMPL-8228 AC7 ("no longer valid for this data space" warning) | D73 is dropped and D17 amended. REGRESSIONS.md lists this item as "Not taken: the warning has no source any more". The criterion is still live. | Spec gap: gap 3 |
| 10 | ui SIMPL-8500 AC7 (error in a child presence rule disables Save) | **Broken by the fix round** (passed before). To meet SIMPL-8500/AC4, the fix shows child rules as read-only rows with an edit icon. The helper `_invalid_child` still waits for the child as an open form named "Rule C-2 ..." and never clicks the edit icon, so it times out. | Test bug, likely. Not confirmed: someone should check by hand that the opened child form flags the error and disables Save |
| 11 | ui SIMPL-8500 AC8 (same for a content rule) | Same as 10. | Test bug, likely |

No failure is a reading gap.

### Fuzz findings

`fuzz-summary.md` reports 43 operations, 83 failed checks, 71 explained by a decision, 12 findings and 0 server errors.

| Findings | Count | Cause |
|---|---|---|
| POST validationRules answers 400 "validTo must be after validSince" | 1 | **A decision the fuzz list misses, plus a spec gap.** D24 requires `validTo` after `validSince` for eIDAS rules. The build applies it to every rule type and refuses equal values. The fuzzer sent the published example, which uses equal values. See gap 6. |
| Empty-body 400 without `Content-Type` (ST109 and ST104 pairs, and one ST202), on paths and queries with encoded `%25`, `%3B` or non-ASCII characters (DELETE, approve, submit, requestRevision, GET onboardingRequests) | 9 | **Most likely the gateway's request firewall, as for TRACE under D62. Not confirmed.** The build's own errors are always problem+json. The fuzz list should extend the D62 explanation. The OpenAPI does not describe the gateway. |
| GET answers 400 "Invalid sort property" | 1 | **A contract problem.** The published OpenAPI accepts any `sort` string, and the build refuses unknown property names. See gap 7. |
| 414 URI Too Long counted as "schema-violating request accepted" | 1 | **The gateway or server limit.** It rejects the request, but Schemathesis does not count 414 as a rejection. The fuzz list misses it. |

None of the fuzz findings is a build bug.

### Fix round (step 55)

- **Input:** the first suite run had 25 failures, 14 API and 11 UI.
- **What the code writer said:** 19 fixed, 5 "not build bugs" (SIMPL-17750 AC2, SIMPL-21608 AC3 and AC4, SIMPL-23304 AC3, SIMPL-8228 AC7), and 1 that could not be reproduced (08 IN_PROGRESS).
- **Outcome:** 16 of the 25 now pass, and 9 still fail:
  - the 5 that the code writer called not build bugs;
  - the one it could not reproduce;
  - 3 it reported as fixed: `11:164`, `11:226` and `12:12`. They fail on the journal mark bug, with the same messages as before. So the duplicate-rule diagnosis for `11:164` and `11:226` did not address the real cause. The participant-type field added for `12:12` is harmless and is recorded in DEVIATIONS.md.
- **What the fix broke:** two scenarios that passed before now fail, SIMPL-8500 AC7 and AC8 (rows 10 and 11).
- **Regressions inside the run:** REG-003 (comments newest first) and REG-006 (accessible name of the delete-file button) failed in the first run. These are bugs that came back in this build. The fix round fixed both.

## 4. Traceability

| Measure | Value |
|---|---|
| Live criteria with all scenarios passing | 481 of 530 (91 %) |
| Live criteria with a scenario | 502 of 530 (95 %) |
| Live criteria with code (build's TRACEABILITY.md) | All 141 stories have a "Built in" entry. The build traces by story, not by criterion, so code per criterion is not shown. It also lists SIMPL-268 as built in `ui/`, although D78 says it is not built. |

**The 28 criteria with no scenario:**
- Not built, superseded: SIMPL-268/AC1 to AC3 and SIMPL-5594/AC2 (D78), SIMPL-5190/AC8 and SIMPL-5193/AC4 and AC6 (D11), SIMPL-7928/AC3 (D73 dropped), SIMPL-20596/AC3 and AC4 (D53).
- The operation belongs to another component: SIMPL-5488/AC1 to AC5 (Identity Provider, D18 and D78).
- Cannot be provoked or observed through the API: SIMPL-5190/AC9, SIMPL-6248/AC4 and AC5, SIMPL-10115/AC3 and AC4, SIMPL-12206/AC3, SIMPL-23296/AC3.
- No stub for Users and Roles: SIMPL-21602/AC8, SIMPL-22686/AC6.
- No decision behind them: SIMPL-19832/AC2 (no notary mail on automatic approval in D20).
- Documentation criteria: SIMPL-20251/AC7, SIMPL-20519/AC6, SIMPL-20637/AC5.

**Criteria whose scenarios exist but never ran:** SIMPL-10115/AC1 and AC2, SIMPL-24269/AC1 and AC2, SIMPL-12206/AC1 and AC2, SIMPL-20623/AC5, SIMPL-8500/AC10, SIMPL-20250/AC9 and SIMPL-20516/AC5.

## 5. Quality of the build

### Quality targets (Q decisions, NFR-13)

| Q | Topic | Target | Measured | Verdict |
|---|---|---|---|---|
| Q1 | Response time | none | not measured | Dropped decision, no target. `load.json`: not applicable |
| Q2 | Throughput | none | not measured | Dropped |
| Q3 | Limits and bounded resources | none | not measured | Dropped. 70c: paging capped at 100, but no container limits except the gateway |
| Q4 | Availability, RTO, RPO, backup | none | not measured | Dropped. 70c: NFR-06 and ARCH-19 not met |
| Q5 | Design load | none | not measured | Dropped |
| Q6 | Maintainability | none | not measured | Dropped |
| Q7 | Recoverability of jobs | none | not measured | Dropped |
| Q8 | Observability | none | not measured | Dropped. No metrics endpoint (D56) |
| build.yaml | Line coverage | 80 % | 92.2 % (branch 74.1 %) | Met |

70c rates NFR-13 "partly": QUALITY.md has no table of target, measured value and verdict. The step 70c brief asks the owners to settle this conflict between MUST rules and the dropped decisions.

### Reuse

- REUSE.md covers every catalogue capability. It reuses Keycloak, the tier-1 gateway, PostgreSQL, ShedLock, Apprise and WireMock.
- It does not use OpenBao, Kafka, simpl-http-client or the participant libraries. Each has a reason under E3, E4 and E7.
- 70c verdicts: 6 REUSE rules met and 2 partly met:
  - REUSE-02: a hand-written base58 codec, and the validator URL built by string concatenation.
  - REUSE-06: patterns are used but not named, and retry is hand-written twice.
- 70c finds REUSE.md inaccurate where it claims "retries, circuit breaking ... reused". There is no circuit breaker.

### 70c design review

- **Totals:** of 153 rules, 60 met, 50 partly, 18 not met and 25 N/A. Of the 52 MUST rules, 6 are not met.
- **Main findings:**
  1. The backend fails open past the gateway: no role check on approve or templates, unsigned tokens accepted, and ports 8394 (on `0.0.0.0`) and 8397 skip the gateway. Rules ARCH-31, OWT-A10 and OWT-A07.
  2. The docs describe port 8397 as "actuator only, checked by smoke". Since the fix round it serves the full API, and smoke.sh has no such check. BUILD-LOG's "final verification" list still claims it. Threat S1 is marked done and should be gap.
  3. No security events are logged (401, 403, 400, admin changes). Rules OWT-A09 and OWASP-10.
  4. Resilience rules are bound to fail because D23 and Q1 to Q5 are dropped. Rules MSV-06, NFR-06, ARCH-19 and CODE-46.
  5. Resource limits are missing on all services except the gateway. The Identity Provider call runs inside the database transaction (D17 as amended allows this, but it holds a pool connection).
- **Disagreements with the build's self-assessment:**

  | Rule | Build says | 70c says |
  |---|---|---|
  | OWT-A10, OWT-A09, OWASP-10, ARCH-19 | partial | not met |
  | OWT-A02, ARCH-07, ARCH-18, API-01, MSV-06, CODE-16, CODE-17, CODE-20 | met | partly |
  | MACH-08 | "a management port" | that port no longer exists |

  QUALITY.md counts MUST rules as 70 met, 27 partial, 6 not met and 29 n/a, of 132.

### Own tests

- Backend: 42 tests, 92.2 % line coverage.
- UI: 150 unit tests at 95.9 % (the fix round reports 152). End-to-end: 22 passed out of 22 on each UI.
- Mutation score: not measured.

### Deviations from the rules

- No CI pipeline: OPS-06, OPS-33, OPS-35 and OPS-37.
- No ESLint for the UI: CODE-03, CODE-04, CODE-54 and CODE-55 partly met.
- No token check in the backend: OWT-A07, met only at the gateway under E2.
- No compensation in the approval: MSV-08 partial. D17 as amended allows this.
- Logback instead of LogWrapper: CODE-21.
- Own exception classes: CODE-33.
- No metrics endpoint: D56 and MSV-10.
- The gateway answers 400 to TRACE (D62).
- Extras the build added: a validation-URI allow list (OWA-API7) and Apprise 2.4.0 instead of 1.5.0.

**Reading gap:** DEVIATIONS.md says "no rule for the validation URI target". D22 already decides one: https, the `ONBOARDING_VALIDATION_ALLOWED_HOSTS` allow list, no redirects. The build profile asks for plain http to the stub.

### Scans (Trivy, HIGH and CRITICAL)

| Target | CRITICAL | HIGH | Build's SECURITY-SCAN.md |
|---|---|---|---|
| tier-1 gateway (security access control) | 0 | 12 | Accepted: the image may not be changed |
| Keycloak 26.4.7 | 9 | 91 | Accepted: version pinned by the profile. 26.8.2 is an owner decision |
| postgres 16 alpine | 1 | 25 | Accepted: Go stdlib in a helper binary, newest digest in use |
| Apprise (derived) | 0 | 52 | Reduced from 25 CRITICAL and 278 HIGH. The rest have no Debian fix yet |
| WireMock (derived) | 0 | 22 | Reduced from 34 HIGH. The rest are in the bundled pebble binary, test only |
| Mailpit, backend, UI, dependencies | 0 | 0 | Fixed (Mailpit 7, UI 71) or clean |

The independent scan matches the build's "after" figures exactly: 10 CRITICAL and 202 HIGH. Every finding left open has a reason.

## 6. Technology stack, stability and regressions

### Technology stack

`report/stack.md`: "No `technology_stack` in build.yaml or project.yaml: not checked." So there is no formal match or mismatch to report.

By the build log, the stack is the one the build profile names: Java 21, Spring Boot 4.1.3, PostgreSQL 16, Flyway, Spring RestClient, Keycloak 26.4.7, gateway 3.0.5, EUI, Apprise to Mailpit, and WireMock. The project should add a `technology_stack` so that step 70 can check it.

### Stability

The rerun ran. There are 0 unstable scenarios.

### Regressions

**Acceptance: not blocked by regressions.** Every live regression has a scenario and passed.

- Regression scenarios: 32 passed, 0 failed, 0 not run, of 32.
- No REG id failed, and every REG id from REG-001 to REG-021 has a scenario.
- REG-003 and REG-006 did fail in the first suite run. The fix round fixed both (section 3).

**Candidate regressions.** No final failure is a build bug. The fix round did fix these build bugs, which are not in the register. Run 5 showed that fix-round fixes come back (REG-017 and REG-018), so the register should hold them.

1. **SIMPL-32181/AC2 and AC3 (D29):** a status change logs the operation `onboarding_request_status_change`, with both statuses and with the actor (USER or SYSTEM). Scenario `19_business_logs.feature:20` and `:28`.
2. **SIMPL-31516/AC1:** the `onboarding_request_deleted` log line carries the participant id. Scenario `19_business_logs.feature:41`.
3. **SIMPL-7928/AC4 (D5):** a number or boolean where a string is expected answers 400, not 204. Scenario `03_identity_attributes.feature:48`.
4. **CORRECTIONS.md:** PUT of a MIME type without `value` answers 400. Scenario `04_mime_types.feature:77`.
5. **SIMPL-7924/AC4:** a second presence rule on the same document template is accepted. Scenario `05_validation_rules.feature:269`.
6. **D62:** a method that the path lacks answers 405 on the backend port. Scenario `01_access_and_errors.feature:302`.
7. **SIMPL-24286/AC3:** the creation body is only organization, contactEmail and the template id. Scenario `ui_SIMPL-24286.feature:40`.
8. **SIMPL-4746/AC5 and SIMPL-4747/AC7:** each participant type tab lists its documents with description and MIME type.
9. **SIMPL-8500/AC4:** child rules show with an edit icon.

## 7. New spec gaps

Questions for the owners, for step 30 as findings R-nnn:

1. **D67 contradicts itself.** Its decision text keeps SIMPL-21608/AC4 and SIMPL-23304/AC3 live, and lands applicants by request count. D74 keeps SIMPL-21608/AC3 live "in agreement with D67". But D67's "Build becomes" lands every applicant on the request list, and sends the legacy URL to the creation page. Which wins? If upstream wins, retire the three criteria. Step 45 asked this as question 6, and it is still open.
2. **SIMPL-17750/AC2 is live, but D78 keeps the button enabled.** Add it to the D74 retire list under D78?
3. **SIMPL-8228/AC7 is live with no source.** D73 is dropped and D17 amended. Retire the criterion, or name where "no longer valid for this data space" comes from?
4. **Superseded criteria still count as live.** These are SIMPL-5190/AC8, SIMPL-5193/AC4 and AC6 (D11), SIMPL-7928/AC3 (D73), SIMPL-268/AC1 to AC3 and SIMPL-5594/AC2 (D78), SIMPL-20596/AC3 and AC4 (D53), SIMPL-5488/AC1 to AC5 (D18) and SIMPL-8500/AC10 (D8). Add them to the D74 retire list? Also, D74's list retires SIMPL-24286/AC3 while its "Build becomes" un-retires it. The verifier and COVERAGE.md read it differently.
5. **Test-only knobs (E6).** Which variables shorten the stuck-evaluation timeout (SIMPL-12206) and the retention period (SIMPL-10115, SIMPL-24269)? Should E6 require them? Three scenarios stay `@wip` without them. COVERAGE.md asks this as Q-T1 and Q-T2, and step 45 as question 8.
6. **validTo against validSince.** D24 requires `validTo` after `validSince` for eIDAS rules. Does that apply to presence, content and composite rules too? Is an equal value refused, given that the published OpenAPI example uses equal values?
7. **Sort parameter.** Which `sort` properties are allowed per list operation? Is 400 the answer for an unknown one? The contract leaves it open.
8. **Gateway firewall answers.** Encoded `%`, `;` or non-ASCII characters in the path give an empty 400, and long URIs give 414, with no problem+json. Should D62 cover all gateway firewall refusals, not only TRACE?
9. **MUST rules against dropped decisions.** MSV-06, NFR-06, NFR-13 and ARCH-19 are MUST, but D23 and Q1 to Q5 are dropped. Mark the rules not applicable by decision, or restore a minimal retry, backup and design-load decision?
10. **Fail closed behind E2.** Should the backend check the role per operation (NOTARY for approve, reject and revision; T2IAA_M for templates, rules and MIME types) even without signature checks? Should the build profile bind the variant ports (8394, 8399) to 127.0.0.1?
11. **Security events.** D29 names four business events. Should 401, 403, validation failures and changes to templates, rules and MIME types also be logged, without personal data (threat T4, OWT-A09)?
12. **A MIME type changed while in use.** The fuzzer renamed `application/pdf` to `image/png`, and every slot that used it changed type. D63 covers only uniqueness. Should the answer be 409 when the value of a MIME type in use changes? The build raised this.
13. **Template description.** The API requires it, but no UI story has an input for it. What should the UI send? The build raised this.
14. **Keycloak permissions for the notary mail.** Which client role may list NOTARY members (for example `view-users`)? The build raised this.

## 8. Compared with earlier runs

| Run | Scenarios | Regressions |
|---|---|---|
| Run 3 (4 Dec) | 1,009 passed of 1,080 (contract differs by design) | not in force |
| Run 4 (9 Dec) | 420 passed of 492 | not in force |
| Run4-fix (hand-assisted) | API 325 passed, 0 failed. UI 162 passed, 0 failed. Store down 4 passed, 0 failed | n/a |
| Run 5 (10 Dec) | 773 passed, 23 failed, 10 not run, of 806 | blocked by REG-002 |
| **Run 6 (10 Dec)** | **727 passed, 11 failed, 9 not run, of 747** | **not blocked: 32 passed, 0 failed, 0 not run, of 32** |

- **Better than run 5:**
  - Failures fell from 23 to 11.
  - REG-002 holds. The build log records the cause: trace export was disabled, which dropped the incoming traceparent.
  - For the first time without hand fixes, every REG id passes.
- **Why the total is lower:** the scenario count fell from 806 to 747. Scenarios for superseded criteria were dropped (SR-06, D78), and the suite review removed others.
- **Against run4-fix:** run 6 meets the brief's aim of getting close through its own fix round, but it does not reach zero failures. The gap is now test bugs and decision conflicts, not build bugs.
- **Pipeline notes:**
  - The UI agent (step 60) recorded a 5-hour usage-limit error, but its results are complete.
  - Agent cost was about 169 USD. The fix round was the largest share at 61 USD, and part of that went on three scenarios that could not pass because of the journal mark bug.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default
- Confirmed by: Barry Nauta, 9 Dec 2026
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic).
