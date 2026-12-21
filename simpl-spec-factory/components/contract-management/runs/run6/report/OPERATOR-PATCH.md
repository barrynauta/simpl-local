# Operator changes before patch round 2 (19 Dec 2026)

By Barry Nauta's decisions of 19 Dec 2026, applied by Claude Code on his instruction ("start round 2").

## Input
- `build/input/decisions` and `tests/input/decisions` refreshed from the project: D59 (breaker counts every 5xx), D60 (order of checks per API-X01, replaces the D28 order), D61 (no Content-Type gives 415, invalid JSON with application/json gives 400; replaces D58).

## Suite (resealed with --reseal)
Copied from `operator-drafts/cm-round2/new/` (diff: `round2-tests.diff`):

| File | Scenario | Change | Kind |
|---|---|---|---|
| 03_existence_check | A body that is not JSON is refused and no record is created | sends application/json | test bug (D61) |
| 07_validation_provider | Text that is not JSON is refused with 400 | sends application/json | test bug (D61) |
| 02_security_and_errors | 403 comes before 400 for a user without the write role | was 400 before 403 | decision change (D60) |
| 02_security_and_errors | 403 comes before 415 for a user without the write role | new | decision change (D60) |
| 02_security_and_errors | 403 comes before 406 for a key outside its scope | new | decision change (D60) |
| 02_security_and_errors | A body without a Content-Type answers 415 and no record is created | new | decision change (D61) |
| z1_dependency_failures | A wallet failure during accept (outline) | waits 31 s before the recovery accept | test bug (D59) |
