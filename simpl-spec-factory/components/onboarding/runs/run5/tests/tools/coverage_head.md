# Coverage

The tables below are generated from the scenario tags by `tools/coverage.py` (run
`.venv/bin/python tools/coverage.py ../input`). Per-area notes with more detail are in `coverage/`
(`a1.md` requests, `a2.md` lifecycle, `b.md` templates, `ui.md` UI, `regressions.md`).

## Summary

- Live criteria: 531. That is ids.json minus struck criteria and the 72 criteria D74 retires, plus
  SIMPL-24286/AC3, which D74 as settled un-retires.
- 511 have at least one scenario. 226 of those have a runnable API scenario; the rest are UI (`@ui`,
  Gherkin only until step 60) or `@wip`.
- 20 are not covered. The reasons are in the table, in short:
  - Identity Provider operations that Onboarding does not serve (SIMPL-5488, D18, D78);
  - features D78 says are superseded (SIMPL-268/AC3, SIMPL-5594/AC2);
  - D73 dropped (SIMPL-7928/AC3);
  - criteria that contradict a decision (SIMPL-5193/AC4 and AC6 against D11; SIMPL-19832/AC2 against D20; SIMPL-5190/AC8 folded into AC6 by D5);
  - states that HTTP cannot cause (a forced 500, an internal eIDAS evaluation error, a pending role request);
  - deployment documentation.
- Regressions: REG-001 to REG-016 are all in `regression.feature` and `regression_ui.feature`, with
  their tags. None is `@wip`. See `coverage/regressions.md`.
- Load: there is no load test. Q1 to Q8 are dropped (O42), so no quality target is live (NFR-13).

## @wip scenarios and the open questions

| Scenario | Criteria | Why it cannot run, the question |
|---|---|---|
| Expiry job: one instance at a time, a failed run logs ERROR | SIMPL-6248/AC4, AC5 | One backend instance only, and a failed job run cannot be caused through HTTP. |
| Retention job deletes a REJECTED request with its documents and comments | SIMPL-10115/AC1, AC2 | The profile has no short retention period. Question: which variable sets the retention period for tests? |
| Retention job keeps or deletes the applicant account | SIMPL-24269/AC1, AC2 | Same: no short retention period. |
| Retention job: one instance at a time, ERROR on failure | SIMPL-10115/AC3, AC4 | One instance only; a failing run cannot be caused. |
| Stuck evaluation goes to IN_REVIEW with FAULT executions | SIMPL-12206/AC1, AC2 | The profile has no short evaluation timeout. Question: which variable sets it for tests? |
| Failing stuck-evaluation run is rolled back and retried | SIMPL-12206/AC3 | A failing job run cannot be caused through HTTP. |
| Onboarding data follows the eIDAS person type and consent | SIMPL-20636/AC2 to AC6 | The person type and consent flags come from the build's eIDAS stub; the suite cannot choose them, and the specs do not fix the stub's path. |
| Deployment guide names the eIDAS switch (UI file) | SIMPL-20516/AC5, SIMPL-20250/AC9 | Documentation, not behaviour. |

## Assumptions

- The backend reaches WireMock at `STUBS_INTERNAL_URL` (default `http://stubs:8080`); the suite puts that
  host in every validation URI it stores on a rule.
- Health is read at `/actuator/health` on MANAGEMENT_URL (and on the store-down backend), with `/health` as
  the fallback (D30: "the actuator paths of the image you replicate"). UP needs 200, DOWN needs 503.
- Status labels (D28): the settled text says "IN PROGRESS", the decision table says "In progress". The
  suite compares labels without case, and checks the setLabel round trip exactly.
- Log operation names (D29 against SIMPL-32181): `status_change` and `status_changed` both pass; the
  check matches the common part, case-insensitive.
- Expiry (D12): the rejection cause is checked for "inactivity", ignoring case. The upstream literal
  "Request expired" would fail that check; D12 as decided asks for an inactivity cause.
- DELETE /user is tested with `newuser2`; a cleanup restores the account through the Keycloak admin API and
  checks that it can log in again.
- SIMPL-20636/AC1 assumes the build's eIDAS stub (EIDAS_DEMO) answers for a natural person.
- The eIDAS user-info stub is the build's own. A probe step learns the attribute values it gives `eidas1`
  before a scenario relies on them.
- 401 and 403 from the gateway: only the status is checked, not the body.
- Nothing has run against a live stack yet (the component is not started in this step). The setup steps
  have only been dry-run. The profile asks to run every setup step once for real before handing over;
  that has to happen at step 50.

## Contradictions found, and what the suite does

| Topic | Sources | Suite |
|---|---|---|
| Wrong-status code for comments, uploads, document windows | D10 (confirmed): 409; D7 as amended: 400 for illegal status moves | 409 for the D10 windows, 400 "Operation not permitted" for status moves (submit, approve, reject, revision). |
| Status code for another applicant's request | D6: 404; SIMPL-5236/AC8, 5152/AC7, 5193/AC10, 31515/AC4, 22405/AC10, AC11: 403 or 400 | 404 (D6). |
| eIDAS attributes before any fetch | D53: empty 200; SIMPL-20596/AC3, AC4: 400 | D53. |
| Submit answer | D9: 200 with the body; older criteria: 204 | D9. |
| Roles on templates and MIME types | Route table 3.0.5 (D26 as amended) lets the applicant list templates and the NOTARY create MIME types; SIMPL-5114/AC6, SIMPL-5115/AC6, D26 text: T2IAA_M only | Route table. Those negative rows are left out. |
| Deleting a MIME type in use | D5 (409, never amended) | 409. |
| Timeframe 0 | D12 first sentence refuses 0, settled text accepts it (expires at the next run) | Accepted. |
| SIMPL-20519/AC5 | Says "enabled" but expects the eIDAS-off 403 | Read as the disabled case, as D68 lists it. |
| MIME type PUT body | Published contract requires a `label` property that does not exist on the resource | The suite sends `id`, `value`, `description` (CORRECTIONS: full replace). |
| D17 identity attributes on a final request | D17 allows PUT in any non-final status but names no code for a final one | Not tested. |
| D67 landing route | Decision text routes by request count; build line sends to the request list | Build line (UI). Contradicts SIMPL-23304/AC3. |
| D34 email filter | Text: substring; build line: exact, case-insensitive | Build line. |
| D78 download button | SIMPL-17750/AC2, SIMPL-17945/AC3: "disabled"; D78: hidden until a CSR is uploaded | D78 (UI). |
| D74 | Lists SIMPL-24286/AC3 as retired, then un-retires it | Live, covered in the UI features. |
| Message texts | SIMPL-24176 message and gateway 403 bodies not decided | Only status and a non-empty detail. |

