## UI scenarios (step 60)

`./run.sh ui` runs every `@ui` scenario in Chromium (Playwright for Python), one new browser context without stored
state per scenario, login through the Keycloak form (E101). Last run against the build (5 Dec 2026): 81 scenarios
(76 criterion scenarios and 5 `@a11y` checks), 64 passed, 17 failed. No scenario is tagged `@manual`: every one
could be automated with the texts of texts.json, the column names of D111 and the routes and proxy paths of E109.

How the scenarios see the system:
- The reads of the Identity Provider and the answers of the Offboarding service are served by a fake inside the
  browser context (`lib/ui.py`), at the paths E109 decides (`/tier1/v2/`, `/v1/`) with the bodies of the published
  Identity Provider API and offboarding-v1.yaml. The feature header of OFFB-19 allows a stubbed answer.
- OFFB-18/AC4 and OFFB-19/AC6 set no answer: their off-boarding call goes to the running backend, with the
  participant's neighbours set in WireMock (a consumer without credentials).
- "No call to the Offboarding service" counts state-changing calls (POST). In OFFB-27/AC2 and AC4 it counts the
  calls made after the request or review dialog opened, since reaching the dialog needs an earlier call.
- OFFB-20/AC11: the name of the address parameter of the filter is not decided (U9 says only that the filter is
  kept in the page address). The step takes it from the address the UI writes after filtering, as a user editing a
  saved link would, and puts SUSPENDED in its place.
- OFFB-20/AC8 and AC9: the list has one padlock control per row, Suspend or Re-activate by the credential's state
  (U20); the step checks whichever of the two is shown, and on the detail page also Renew.
- OFFB-18/AC10: the in-app leave question may be a browser confirm or text in the page; both are accepted. The
  reload question is the browser's own (beforeunload).

### Failures: differences between the build and the specs (scenarios kept as written)

| Scenarios | Class | What the build does | What the specs say |
|---|---|---|---|
| OFFB-19/AC8, AC9, AC16 (3 rows); OFFB-27/AC7 (4) | build differs from specs | Every 409 answer (invalidState, resourceInUse, sameOperator) shows `offb.error.unknown`. Checked with the exact 409 body the running backend returns. | SCREENS.md D1.7 and D2 errors: a text per problem type, invalidState chosen from the participant as read again. |
| OFFB-19/AC14, row "400 unknownType" | build differs from specs | A 400 with an unknown problem type shows `offb.error.invalidInput`. | D1.7: any other answer or type gives `offb.error.unknown`. |
| OFFB-20/AC10 (3 rows) | build differs from specs | The list reads `listParticipants` without `page` or `pageSize`, shows the first 10 rows and has no control to reach page 2 (the count then reads "10 participants"). | U9, OFFB-20/AC10: filter and page kept in the address; page 1 when the filter changes. |
| OFFB-27/AC4 "second operator reviews" | specs disagree | The review dialog shows requester, time, reason and expiry, not the checks. | The criterion asks for the checks that could not be performed; SCREENS.md D2.3 lists no checks element, and the UI does not read the attempt (getOffboarding is not called). Owner question: should D2.3 show the checks, and from where? |
| `@a11y` participant list, participant detail, review dialog | specs (texts.json) vs WCAG 2.1 AA | axe rule label-content-name-mismatch (WCAG 2.5.3, serious): the accessible names "Repeat the off-boarding of {organization}" and "Review the forced off-boarding of {organization}" do not contain the visible texts "Repeat off-boarding" and "Review forced off-boarding". The build uses the texts as given. | texts.json keys `participants.action.repeatOffboard.aria` and `participants.action.reviewForced.aria`; P8 and NFR-10 ask for WCAG 2.1 AA. Fix in the texts, for example "Repeat off-boarding of {organization}". |

### Accessibility (axe, WCAG 2.1 A and AA rules)

Reports in `reports/a11y/`: participant list, participant detail, off-boarding confirmation dialog, off-boarding
result dialog, forced off-boarding review dialog. The two D1 dialogs have no violation; the other three have one
rule each (label-content-name-mismatch, see above).

### Test-writer bugs found and fixed in step 60

- The repeat step used a list loaded before the participant existed; it now opens the list again.
- The no-answer scenario waited for an answer that never comes; the re-read is now measured from the call.
- The keyboard step accepted a button outside the dialog with the same text; it now requires focus in the dialog.
- The 401 check looked for the login page; with the Keycloak session cookie the login answers at once, so it now
  looks for the navigation to the authorization endpoint.
- D2 errors were expected under the D1 result title; SCREENS.md does not fix the title of a D2 error.
- A participant removed by a 404 lost its name in the harness; names are now kept.

### Questions for the owners

1. U9: the name of the page-address parameter of the status filter and of the page, and the accessible name of
   the page control (no decision names them; the suite finds a control named "2", "Page 2" or "Next").
2. OFFB-27/AC4 against SCREENS.md D2.3: the checks in the review dialog (see above).
