# Addendum: regression scenarios, test bug fixes and spec answers

Run 4 suite, fix pass. Work done only in this copy of the suite.

## Regression scenarios (reg-001 to reg-016, 27 scenarios)

All rewritten in the step vocabulary of this suite. Same tags (@regression, @REG-nnn, criterion and decision tags, @ui).
Paths and users follow the gateway prefixes as in the other features. Where two scenarios of one REG came from
different Backgrounds, each scenario prepares its own template. REG-007 got @D27 @D21 from the register.

| REG | Scenarios | Steps added |
|---|---|---|
| 001 | 2 (scratch template bulk PUT; flow template, request keeps snapshot) | none |
| 002 | 1 | `... creates an onboarding request "R1" with the traceparent "..."` (create step extended); `that business log carries the trace id "..."` |
| 003 | 3 (API author; NOTARY UI; applicant UI) | UI `the comment "..." is shown with a timestamp and the username "..."` (reads the "author, date" line above the comment) |
| 004 | 1 | none |
| 005 | 1 | UI `the last "Document Name" field is required` |
| 006 | 3 (outline of 3 pages) | a11y pages `the validation rules page` |
| 007 | 1 outline of 3 pages | a11y page `the onboarding procedure update page with its Documents tab` |
| 008 | 2 | none |
| 009 | 1 | none (uses a slow-success validator so EVALUATING is observable) |
| 010 | 1 | none |
| 011 | 2 (one outline of 3 rows) | none (400 plus Simpl problem instead of the old "invalidInput" type name) |
| 012 | 1 | UI `the call that loads the onboarding procedure templates fails` (Playwright route, GET list answers 500); `the page shows the text` |
| 013 | 1 | UI `the page shows the text "..."` |
| 014 | 1 | none (the document staying is checked through the API) |
| 015 | 1 | UI `the new document form field "..." holds "..."`, `... toggle "..." is on/off`, `... field "..." is read-only and holds "..."` |
| 016 | 1 | UI `I select the identity attribute "..." in the popup, add it and click "Save"` (the popup is a free text field in this build), `the read-only identity attribute list shows "..."` |

tools/check_ui_steps.py now also checks the reg-*.feature files. `./run.sh dry-run` reports no undefined steps and
check_stubs passes; check_coverage.py cannot run in this copy because ../input/ids.json is missing (not caused by this pass).

## Test bugs

- T1: `"identityAttributes": []` added to all 9 template POST bodies in templates.feature (7 listed plus 2 negative ones that passed for the wrong reason). Rerun: pass.
- T2: AC_SIMPL-22676_AC1 now quotes "...fill in the required info." Rerun: pass.
- T3: new step `I see the detail page of request "R1"` (request id in the address or on the page, organisation shown, no path compared). Rerun: pass.
- T4: AC_SIMPL-8226_AC1 now: CC1 is FAULT before; after the click the 204 of evaluateFaultRules is checked, the page shows the "evaluated again" notice, EVALUATING or IN REVIEW, CC1 becomes SUCCESS and the request is IN_REVIEW. Rerun: pass.

## Spec answers (owner's rules, applied)

- D30: health scenarios assert overall health (new step `... overall health is UP/DOWN`, /actuator/health then /health), no readiness. The old readiness step stays defined but is unused.
- D12: timeframe 0 unchanged.
- D26: statuses are listed by the NOTARY in setup steps (manager1 gets 403); reference_data scenario now asserts manager1 GET /onboardingStatus is 403. PATCH by manager1 and 403 for other1 on DELETE request were already expected.
- D20: HTML-escaped mail scenario tagged @wip, comment "dropped: plain-text mail, D20 amended".
- PUT semantics and identityAttributes: unchanged / T1.
- D18: new scenario "The credential id may be set in any status" (PATCH in IN_PROGRESS, 200). Format check scenarios unchanged.
- evaluateFaultRules outside IN_REVIEW: 400 only (was 400 or 409).
- GET of a removed template: 204 only (was 204 or 404). Removing a document template used by a rule: 422 (was 409).
- Status term: no scenario used "temporarily rejected"; labels were already used.

## Results against the running (unfixed) stack

API regression run: 5 passed, 4 failed.
- REG-011 (all 4 scenarios): PATCH with no supported field answers 200. Real build bug, same as register.

UI regression run: 13 passed, 7 failed.
- REG-015: the form shows type "eIDAS", not "eIDAS document". Real build bug.
- REG-009: backend goes EVALUATING for the slow validator (checked by API polling), but the page shows only a notice and never the status Evaluating. Real UI bug.
- REG-006 ("update page") and REG-007 (update page, two examples): axe `label` critical on 9 nodes (the textboxes of the document fields have no accessible name). Real build bug (same as run 4 B6). The tablist/tab ARIA fault of REG-007 did not come back.
- REG-003 first failed because the step read only the comment text: test problem, fixed, now passes.
- REG-001, 002, 004, 005, 008, 010, 012, 013, 014, 016 and 003 pass (no regression).

Spec-answer scenarios against the unfixed build: templates:348 (409 where 422 is now expected) and "credential id in any status" (409) fail, as expected for the unfixed build. Other failures in the files I ran (B2, G4, B1) are unchanged.
