# Operator patch, 13 Dec 2026 (after the fix round)

Run 3 ended NOT GOOD ENOUGH (148 of 183 criteria). Barry asked to patch by hand and rerun; no further agent ran.
The verdict after this patch is therefore factory plus operator, not factory alone.

| Where | What | Source | Kind | Taken over by |
|---|---|---|---|---|
| frontend/src/views/SchemaListView.vue | the schema-name link no longer has `aria-label="Open the versions of schema {name}"`, added by fix round 55; it gave the name cell another accessible name, so the suite's row lookup (cell by exact name) failed in 26 UI scenarios. The link text is the schema name, which is an accessible name already | report/REPORT.md, fix round 55 | code | none |
| frontend/src/views/NewVersionView.vue | the submit button of the new version form is now disabled while the form is invalid, and once the user has worked on the form every missing field shows its inline message, also the file the user never opened (SIMPL-32808 AC4: "the form submission button shall be disabled until all validation errors are corrected"; upstream UploadSchemaVersionOverlay.vue line 22 disables it the same way, on isFormValid). Fixes "Front-end validation of the new version form" @1.1 and @1.2 | report/REPORT.md known issues, second patch 13 Dec 2026 | code | none |
| tests/work/features/steps/schema_steps.py (multipart) | a request with fields but no file was sent form-encoded (requests does that without files), so the API answered 415 by D15; it is now multipart without the file part, which the API answers with 400. Fixes "A missing required field ... @1.4" and "A new version without a file is rejected" | report/REPORT.md: test bug | test | none |
| tests/work/features/schema_list.feature, steps/schema_steps.py (list order) | the two names now share one prefix, so only the alias decides their order (they had different counters, so "Zeta" rightly sorted first), and the check reads every page, because the store is never reset (D40) and the names were not on page 1. Fixes "The list is ordered by name ascending" | report/REPORT.md: test bug, SR-17 | test | none |
| tests/work/run.sh (environment) | INTERNAL_VOCABULARY_BASE set to the build's internal namespace (`https://authority.example/vocabulary-manager/content/`); the build profile gave no value, so the 5 `@needs_internal_vocabulary` scenarios (3 API, 2 UI) were skipped | COVERAGE.md A2, Q3 | test | build.yaml tests.environment INTERNAL_VOCABULARY_BASE and the seed data in specs/reference/seed (13 Dec 2026) |

First patch: the suite was not changed (seal intact). Second patch: two test bugs fixed in the suite, new seal taken with --reseal (RUN.json keeps the history).

## Result after the patch

Run 3 ended NOT GOOD ENOUGH (148 of 183 criteria, 80.9 %). The cause was fix round 55: it gave the schema-name link `aria-label="Open the versions of schema {name}"`, so the suite's row lookup (cell by exact accessible name) failed in 26 UI scenarios. Barry asked to patch by hand; the aria-label was removed (report/OPERATOR-PATCH.md), no agent ran, the suite was not changed.
- **After the patch:** UI 42 of 44 in the rerun (18 of 44 before), API 233 of 236, frontend unit tests 84 of 84.
- **Acceptance:** GOOD ENOUGH. Criteria 175 of 183 (95.6 %; run 2: 171 of 188), 0 server errors, 0 unstable, stack 43 of 43, interfaces 0 errors. Cost unchanged at 105.98 USD.
- **Known issues left:** a multipart request without its file part answers 415, not 400 (2 API scenarios); list order test reads only page 1 of 919 schemas (test bug); the new version form allows submitting without a file and shows no inline message (2 UI scenarios).
- **Lesson:** a fix round lowered the criteria from 161 to 148; the engine should flag or roll back such a round.
- The export in components/schema-manager/runs/run3 is from before this patch.

## Second patch, 13 Dec 2026 (evening)

Barry asked to fix the five remaining failures. No agent ran. One build bug in the new version form, two test bugs in the suite (three API scenarios), both named as such in report/REPORT.md.
- **Checks before the rerun:** frontend unit tests 84 of 84, vue-tsc and prettier clean; UI image rebuilt.
- **Rerun:** API 236 of 236, UI 44 of 44.

## Third patch, 13 Dec 2026 (evening)

The internal vocabulary namespace was given to the suite (one setting in run.sh, new seal). The next runs get it from the build profile, so this fix is taken over. No agent ran.
