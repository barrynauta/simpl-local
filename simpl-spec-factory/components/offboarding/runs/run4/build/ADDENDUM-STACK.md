# Run 4 addendum: stub fix before the rerun (6 December 2026)

First pass: 161 passed, 97 failed, 50 not run, of 308. Not a valid measure of the build.

Cause: the IdP stub (`stack/stubs/src/main/java/StateTransformer.java`, written by the code writer for E116)
kept each credential status by credential id for the whole stack, and REVOKED never changed back.
The test harness reuses a pool of 60 agent hosts, each with a fixed credential id (its certificate).
After the first completed off-boarding revoked a host's credential, every later participant on that host
was read with an agent credential REVOKED. No VALID agent credential, so ACTIVE_CONTRACTS was NOT_POSSIBLE
without a call (350 of 368 STOPPED attempts). A scenario run alone on a fresh participant shows it:
the test set VALID, the stub answered REVOKED.

Fix (stack only, the service is not changed): a new participant that shows a credential id used before
gets it as a fresh credential; an older participant never takes it back (`claim()` in StateTransformer).
Stubs image rebuilt, stubs and backends restarted for clean state.

Rerun: `./factory run offboarding run4 --only suite,store_down,load,verify,report,export` (no writer agents).
The UI results are from the first pass (the UI does not call agents).

Known test bug left as it is: `harness/wiremock.py` `find()` reads `/__admin/requests/find`, whose items
have no `request` wrapper, so `Req(raw)` raises KeyError 'request'. In the first pass no scenario reached
those steps. It belongs to the test writer and is counted, not fixed.

Kept apart: `runs/run4-before-stub-fix`, `report/REPORT-before-stub-fix.md`,
`report/verification-before-stub-fix.md`, `report/api-before-stub-fix.json`. Original stub source in the session scratchpad.

## Second pass (after the stub fix) and the harness fix

Second pass: 202 passed, 16 failed, 90 not run, of 308; 127 of 210 live criteria with all scenarios passing.
88 of the 90 not-run scenarios errored on the harness bug above (KeyError 'request').
The report agent of that pass returned a note instead of the report, so its REPORT.md is not usable
(engine gap: step 70b does not check that the answer is a report).

Harness fix, as in the run 1 harness addendum: `tests/work/harness/wiremock.py` line 12,
`r = raw["request"]` became `r = raw.get("request", raw)`. Nothing else changed in the tests.
Stubs and backends restarted, then the same `--only suite,store_down,load,verify,report,export`.

Kept apart: `runs/run4-before-harness-fix`, `report/verification-before-harness-fix.md`,
`report/api-before-harness-fix.json`.
