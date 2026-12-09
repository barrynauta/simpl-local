# Run 4 addendum: build bugs fixed, spec answers applied, all suites green

9 December 2026. Run 4 itself is unchanged (`../run4/`, report in `../run4/report/REPORT.md`). This addendum fixes run 4 in a copy (`~/src/spec-factory-runs/simpl-open-onboarding-run4-fix`, local git, base commit f289015 "run 4 as built") and reruns the API, store-down and UI suites on the rebuilt stack. Done at Barry's request ("make run 4 work"), like `../run1-testfix/`. The numbers below are not run 4's own numbers: run 4 measures what the method produced; this shows what it takes to close the gap.

Who did what:

- A build agent fixed the build bugs B1 to B10 (except B5) and the owner answers Q1, Q2 and Q6b (`ADDENDUM-BUILD.md`).
- A test agent rewrote the REG-001 to REG-016 scenarios in the run 4 step vocabulary, fixed four test bugs and applied the spec answers to the suite (`ADDENDUM-TESTS.md`).
- Claude (claude-opus-5-5, in the conversation) applied the spec answers the build agent never got, fixed the remaining UI bugs and two test races, and ran the suites.

The spec answers are journal O52 (questions in `decisions/review-run4-questions.md`), O53 (eIDAS link scenario manual).

## Result

| Suite | Run 4 | After the fixes |
|---|---|---|
| API | 292 passed, 28 failed | **325 passed, 0 failed** |
| Store down | (in the API count) | **4 passed, 0 failed** |
| UI | 128 passed, 15 failed | **162 passed, 0 failed** |

Not like for like: the suite grew. It now has the 16 regression scenarios (REG-001 to REG-016) and the O52 spec answers, and the eIDAS link scenario is manual (O53). Skipped scenarios are the other suites' tags, `@manual` and `@wip`.

## What was fixed in the build (`build.diff`, without `backend/target`)

| Item | Fix | By |
|---|---|---|
| B1 | PATCH without a supported field answers 400 (SIMPL-22405) | build agent |
| B2 | identity attribute codes exact JSON strings; unknown codes refused by the catalogue check (Q3) | build agent, Claude |
| B3 | duplicate organisation name counts requests in any status (D15) | build agent |
| B4 | NOTARY mail carries the status label, REJECTED mail the cause (D20) | build agent |
| B6 | every form control of the procedure page has a label | build agent |
| B7 | administration root: NOTARY only; a login started there lands each role on its own page; an existing session is checked silently (SIMPL-246 AC2, SIMPL-271 AC3) | build agent, reworked by Claude |
| B8 | applicant request page shows the applicant snapshot | build agent |
| B9 | NOTARY-requested slots recognised; badge "Additional documents requested" in the NOTARY page header on every tab (D75) | build agent, Claude |
| B10 | template description optional | build agent |
| Q1 | expiration timeframe 0 expires at the next job run | build agent |
| Q2 | DELETE by a user with neither role answers 403 | build agent |
| Q3 | identity attribute codes checked against the Security Attributes Provider catalogue (GET /tier1/v2/identityAttributes) on templates and requests, as upstream `checkIdentityAttributes`; both UI popups list the data space attributes through the gateway route /sapApi | Claude |
| Q4 | PUT replaces the whole resource: MIME type value required, absent description and application instructions cleared | Claude |
| Q6b | idp claim mapper on the UI client frontend-cli | build agent |
| Q10 | credentialId may be set in any status (D18 amended) | Claude |
| Q12 | removing a document template a rule uses answers 422 (D21 amended) | Claude |
| REG-015 | template form shows "eIDAS document" again | Claude |

B5 (readiness group) was dropped: upstream has none.

## What was fixed in the tests (`tests.diff`)

- REG scenarios in the run 4 vocabulary, four test bugs, spec answers applied (test agent, `ADDENDUM-TESTS.md`).
- REG-009: race free, as T4. The stub evaluation can end before the page is read, so the "evaluated again" notice plus a 204 on evaluateFaultRules plus the request out of FAULT also count.
- Dialog confirmation waits up to 3 s for a button that the selection just enabled (it clicked before Angular rendered).
- eIDAS link scenario tagged `@manual` (O53): the test realm has no eIDAS identity provider, as upstream's realm.

## Escalations (not built, Barry escalates)

- Q2: tier-1-gateway 3.0.5 has no DELETE route for /onboardingRequests/{id}; T2IAA_M gets 403 on GET /onboardingStatus.
- Q14: backend ports 8397 and 8394 are published on the host while the backend accepts unsigned tokens.
- Q15b: no business log for template and rule changes; depends on upstream.

## What this says about the method

- Four of the six API failures after the first rerun came from a hand-off slip: the build agent got the scope before the O52 answers, so Q3, Q4, Q10 and Q12 never reached it. Spec answers must reach the code writer before a fix round starts.
- The build agent's B7 fix made one scenario pass and broke another (T2IAA_M reaching the request list). A fix round needs the full suite, not only the scenarios it targets.
- Two UI failures were timing in the tests, not bugs. The screenshots on failure (`reports/ui-artifacts`) settled both in one look.

## Files

- `build.diff`, `tests.diff`: changes from f289015 to the final commit 24ba6b9.
- `ADDENDUM-BUILD.md`, `ADDENDUM-TESTS.md`: the agents' own notes.
- `reports/`: api.json, ui.json, store-down.json and rerun.log of the final rerun.
