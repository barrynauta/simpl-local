# Run 1 addendum: the four test bugs fixed, API suite rerun

3 December 2026. Run 1 itself is unchanged (`../run1/`, report in `../run1/report/REPORT.md`). This addendum fixes only the test bugs that step 70 classified in REPORT section 3.1, and reruns the API suite against the same, still running run 1 stack (build unchanged). Done by Claude (claude-opus-5-5) in the conversation, at Barry's request; no agent pipeline, no code or decision changed.

Why separate: run 1 measures what the method produced on its own. Fixing tests after seeing results is kept out of those numbers on purpose (the test writer and the judge stay apart), so the fixes are labelled here and shown in full in `testfix.diff`.

## The fixes (test code only)

| # | Bug (REPORT 3.1) | Fix | Scenarios |
|---|---|---|---|
| 1 | Setup step "the free participant type has a template with the document ..." sent `{RID}` unresolved | `resolve()` on the document name (`setup_steps.py`) | 19 in `01_templates.feature` |
| 2 | Step "the document ... has the file name ..." compared with an unresolved name | `resolve()` on the file name (`domain_steps.py`) | `06:11`, `06:19` |
| 3 | Document slot lookups used unresolved names | `resolve()` in `_doc_id` and the three `domain.document()` lookups | `06:174` |
| 4 | Harness turned a JSON `null` body into no body | `body_from` now sends the literal `null` with the JSON content type (`support/ctx.py`) | `06:195` null body |
| 5 | "Nothing stored" check used an over-long organisation as list filter, which the build rightly refuses | list unfiltered when the name is over 255 characters, filter client-side | `04:133` |

## Result

| Suite | Run 1 | After the fixes |
|---|---|---|
| API (without store-down) | 506 passed, 33 failed, 5 skipped | **530 passed, 9 failed**, 5 skipped |
| API and store-down | 513 of 552 (93%) | **537 of 552 (97%)** |
| All scenarios | 629 of 798 (79%) | **653 of 798 (82%)** (store-down and UI not rerun, unaffected) |

- All 24 test-bug scenarios now pass. None of the 19 template scenarios that never reached their own assertion revealed a hidden build bug.
- No scenario changed from passed to failed.
- The 9 remaining failures are exactly the 6 build bugs and 3 spec-gap scenarios of REPORT 3.1: `01:339`, `03:211`, `03:251`, `06:69`, `14:9`, `14:100` (build) and `12:55`, `12:56`, `12:59` (spec gap, eIDAS problem type).

## What this says about the method

- The step 70 classification was right on all 33 API failures.
- Step 45 could not see these bugs because a dry run does not execute step code. A cheap guard for the engine: a lint that flags step parameters containing `{` that never pass through `resolve()`, plus one smoke execution of each setup step before the build.
- Effort: about 15 minutes of conversation time, no agent calls, one 2.5-minute suite run.
