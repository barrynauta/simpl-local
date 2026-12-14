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

## Acceptance criteria

Live criteria: 531 (ids.json minus struck and D74 retired). With a scenario: 511. With a runnable API scenario: 226. Not covered: 20.

| Criterion | Scenarios |
|---|---|
| SIMPL-246/AC1 | ui_access_and_entry.feature: The portal button leads to the Keycloak login page with registration and external providers (ui) |
| SIMPL-246/AC2 | ui_access_and_entry.feature: Wrong credentials on the Keycloak login page do not authenticate (ui)<br>ui_access_and_entry.feature: An applicant with an account logs in and lands on the request list (ui) |
| SIMPL-246/AC3 | ui_access_and_entry.feature: A template manager (T2IAA_M) logs in and reaches the onboarding procedure template pages (ui) |
| SIMPL-255/AC1 | ui_access_and_entry.feature: The portal button leads to the Keycloak login page with registration and external providers (ui) |
| SIMPL-255/AC2 | ui_access_and_entry.feature: Wrong credentials on the Keycloak login page do not authenticate (ui) |
| SIMPL-255/AC3 | ui_access_and_entry.feature: <user>, without the T2IAA_M role, is refused the template pages (ui) |
| SIMPL-256/AC1 | ui_access_and_entry.feature: A visitor sees a short text on onboarding on the public start page (ui) |
| SIMPL-259/AC1 | ui_access_and_entry.feature: A visitor without a session who opens <page> is sent to the Keycloak login page (ui) |
| SIMPL-259/AC2 | ui_access_and_entry.feature: Wrong credentials on the Keycloak login page do not authenticate (ui) |
| SIMPL-260/AC1 | ui_access_and_entry.feature: A visitor without a session who opens <page> is sent to the Keycloak login page (ui) |
| SIMPL-260/AC2 | ui_access_and_entry.feature: An applicant with an account logs in and lands on the request list (ui) |
| SIMPL-260/AC3 | ui_access_and_entry.feature: An applicant with an account logs in and lands on the request list (ui) |
| SIMPL-261/AC1 | ui_applicant_requests.feature: The creation form has labelled fields for organisation, contact e-mail and participant type only (ui) |
| SIMPL-261/AC2 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-261/AC3 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-261/AC4 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-263/AC1 | ui_applicant_requests.feature: The detail page of a request in progress shows type, status, dates, documents and contact e-mail (ui) |
| SIMPL-263/AC2 | ui_applicant_requests.feature: The detail page of a request in progress shows type, status, dates, documents and contact e-mail (ui) |
| SIMPL-263/AC3 | ui_applicant_requests.feature: The detail page of a request in progress shows type, status, dates, documents and contact e-mail (ui) |
| SIMPL-264/AC1 | ui_applicant_requests.feature: An approved request shows "Approved" and the decision time, not the approver (ui) |
| SIMPL-264/AC2 | ui_applicant_requests.feature: An approved request shows "Approved" and the decision time, not the approver (ui) |
| SIMPL-264/AC3 | ui_applicant_requests.feature: An approved request shows "Approved" and the decision time, not the approver (ui) |
| SIMPL-266/AC1 | ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| SIMPL-266/AC2 | ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| SIMPL-266/AC3 | ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| SIMPL-268/AC1 | ui_credentials.feature: After a CSR upload an approved request shows an enabled "Download Credentials" button (ui) |
| SIMPL-268/AC2 | ui_credentials.feature: The first click issues a credential, stores its id and downloads certificate.pem (ui) |
| SIMPL-268/AC3 | not covered: D78: the credentials archive is superseded and not built. |
| SIMPL-271/AC1 | ui_access_and_entry.feature: A visitor without a session who opens <page> is sent to the Keycloak login page (ui) |
| SIMPL-271/AC2 | ui_access_and_entry.feature: <user>, without the NOTARY role, is refused the request administration pages (ui) |
| SIMPL-271/AC3 | regression_ui.feature: REG-010 SIMPL-271 AC3 A user without an administration role is denied access (ui)<br>ui_access_and_entry.feature: <user>, without the NOTARY role, is refused the request administration pages (ui) |
| SIMPL-272/AC1 | ui_access_and_entry.feature: A visitor without a session who opens <page> is sent to the Keycloak login page (ui) |
| SIMPL-272/AC2 | ui_access_and_entry.feature: A NOTARY logs in and reaches the request administration dashboard (ui) |
| SIMPL-272/AC3 | ui_access_and_entry.feature: A NOTARY logs in and reaches the request administration dashboard (ui) |
| SIMPL-273/AC1 | ui_notary_requests.feature: The request table has the columns Status, Requester Email, Participant Type, Request Date and Organisation name (ui) |
| SIMPL-273/AC2 | ui_notary_requests.feature: A filter that matches nothing shows the no-requests message (ui) |
| SIMPL-274/AC1 | ui_notary_requests.feature: The request table has the columns Status, Requester Email, Participant Type, Request Date and Organisation name (ui) |
| SIMPL-274/AC2 | ui_notary_requests.feature: Each row shows the status, requester e-mail, participant type and request date of its request (ui) |
| SIMPL-274/AC3 | ui_notary_requests.feature: Paging through the list keeps the chosen sort order (ui) |
| SIMPL-275/AC1 | ui_notary_requests.feature: The list sorts by <column> <direction> (ui) |
| SIMPL-275/AC2 | ui_notary_requests.feature: The list sorts by <column> <direction> (ui) |
| SIMPL-275/AC3 | ui_notary_requests.feature: The list sorts by <column> <direction> (ui) |
| SIMPL-275/AC4 | ui_notary_requests.feature: Paging through the list keeps the chosen sort order (ui) |
| SIMPL-276/AC1 | ui_notary_requests.feature: The filter section filters by status (ui) |
| SIMPL-276/AC2 | ui_notary_requests.feature: The filter section filters by status (ui) |
| SIMPL-276/AC3 | ui_notary_requests.feature: The e-mail filter matches the applicant e-mail exactly, ignoring case (ui) |
| SIMPL-276/AC4 | ui_notary_requests.feature: Status and e-mail filters together show only requests that match both (ui) |
| SIMPL-277/AC1 | ui_notary_requests.feature: Clicking a row opens the detail page with e-mails, type, date, status and organisation (ui) |
| SIMPL-277/AC2 | ui_notary_requests.feature: Clicking a row opens the detail page with e-mails, type, date, status and organisation (ui) |
| SIMPL-277/AC3 | ui_notary_requests.feature: Clicking a row opens the detail page with e-mails, type, date, status and organisation (ui) |
| SIMPL-278/AC1 | ui_notary_requests.feature: A request in review shows the buttons "Approve" and "Reject" (ui) |
| SIMPL-278/AC2 | ui_notary_requests.feature: Approving asks for confirmation, then shows feedback and the status "Approved" (ui) |
| SIMPL-278/AC3 | ui_notary_requests.feature: Rejecting asks for a cause and confirmation, then shows the status "Rejected", the cause and the time (ui)<br>ui_notary_requests.feature: Rejecting with an empty cause is not possible (ui) |
| SIMPL-278/AC4 | ui_notary_requests.feature: Approving asks for confirmation, then shows feedback and the status "Approved" (ui)<br>ui_notary_requests.feature: Rejecting asks for a cause and confirmation, then shows the status "Rejected", the cause and the time (ui) |
| SIMPL-4636/AC1 | ui_credentials.feature: An approved request without a credential shows an enabled CSR upload (ui) |
| SIMPL-4636/AC2 | ui_credentials.feature: A valid CSR is sent to the Identity Provider and a success message is shown (ui) |
| SIMPL-4636/AC3 | ui_credentials.feature: A valid CSR is sent to the Identity Provider and a success message is shown (ui) |
| SIMPL-4636/AC4 | ui_credentials.feature: A CSR that the Identity Provider refuses shows an error and no credential is issued (ui) |
| SIMPL-4636/AC5 | ui_credentials.feature: A valid CSR is sent to the Identity Provider and a success message is shown (ui) |
| SIMPL-4637/AC1 | ui_applicant_requests.feature: The detail page of a request in progress shows type, status, dates, documents and contact e-mail (ui) |
| SIMPL-4637/AC3 | ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| SIMPL-4637/AC4 | ui_applicant_requests.feature: The applicant writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4637/AC5 | ui_applicant_requests.feature: The applicant writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4649/AC1 | ui_notary_requests.feature: The form to request documents asks for the MIME type and a description of each document (ui) |
| SIMPL-4649/AC2 | ui_notary_requests.feature: The form to request documents asks for the MIME type and a description of each document (ui) |
| SIMPL-4649/AC3 | ui_notary_requests.feature: The document request cannot be sent while a field is empty (ui) |
| SIMPL-4649/AC4 | ui_notary_requests.feature: After the request the page shows the new document slot and the status stays "In review" (ui) |
| SIMPL-4650/AC1 | ui_applicant_requests.feature: After a revision the applicant sees the requested document with its MIME type and can upload it (ui) |
| SIMPL-4650/AC2 | ui_applicant_requests.feature: After a revision the applicant sees the requested document with its MIME type and can upload it (ui) |
| SIMPL-4650/AC3 | ui_applicant_requests.feature: The file chooser accepts only the expected MIME type of the document (ui) |
| SIMPL-4650/AC4 | ui_applicant_requests.feature: After an upload the document shows the upload date and file name, and the request can be submitted (ui) |
| SIMPL-4650/AC5 | ui_applicant_requests.feature: After an upload the document shows the upload date and file name, and the request can be submitted (ui) |
| SIMPL-4650/AC6 | ui_applicant_requests.feature: A failed upload shows "Error uploading file, try again" (ui) |
| SIMPL-4652/AC1 | ui_notary_requests.feature: The NOTARY sees every attached document and downloads it in its original form (ui) |
| SIMPL-4652/AC2 | ui_notary_requests.feature: The NOTARY sees every attached document and downloads it in its original form (ui) |
| SIMPL-4652/AC3 | ui_notary_requests.feature: The NOTARY sees every attached document and downloads it in its original form (ui) |
| SIMPL-4652/AC4 | ui_notary_requests.feature: After reviewing a document the NOTARY can change the status, comment or ask for more documents (ui) |
| SIMPL-4653/AC1 | ui_applicant_requests.feature: The applicant downloads an attached document with its original name and content (ui) |
| SIMPL-4653/AC2 | ui_applicant_requests.feature: The applicant downloads an attached document with its original name and content (ui) |
| SIMPL-4653/AC3 | ui_applicant_requests.feature: The applicant downloads an attached document with its original name and content (ui) |
| SIMPL-4655/AC1 | ui_notary_requests.feature: The NOTARY writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4655/AC2 | ui_notary_requests.feature: The NOTARY writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4655/AC3 | ui_notary_requests.feature: The NOTARY writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4655/AC4 | regression_ui.feature: REG-003 SIMPL-4655 AC4 The NOTARY's comment is shown with a timestamp and the username (ui)<br>ui_notary_requests.feature: The NOTARY writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4655/AC5 | ui_notary_requests.feature: The NOTARY sees the comment history of the applicant and of other NOTARY users (ui) |
| SIMPL-4690/AC1 | ui_applicant_requests.feature: The applicant writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4690/AC2 | ui_applicant_requests.feature: The applicant writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4690/AC3 | ui_applicant_requests.feature: The applicant writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4690/AC4 | regression_ui.feature: REG-003 SIMPL-4690 AC4 The applicant's comment is shown with a timestamp and the username (ui)<br>ui_applicant_requests.feature: The applicant writes a plain text comment and sees it with a timestamp and the username (ui) |
| SIMPL-4690/AC5 | ui_applicant_requests.feature: The applicant sees the comment history of both sides (ui) |
| SIMPL-4697/AC1 | ui_notary_requests.feature: A request in review shows the buttons "Approve" and "Reject" (ui) |
| SIMPL-4697/AC2 | ui_notary_requests.feature: Rejecting asks for a cause and confirmation, then shows the status "Rejected", the cause and the time (ui) |
| SIMPL-4697/AC3 | ui_notary_requests.feature: Rejecting asks for a cause and confirmation, then shows the status "Rejected", the cause and the time (ui) |
| SIMPL-4697/AC4 | ui_notary_requests.feature: Rejecting asks for a cause and confirmation, then shows the status "Rejected", the cause and the time (ui) |
| SIMPL-4697/AC5 | ui_notary_requests.feature: Rejecting asks for a cause and confirmation, then shows the status "Rejected", the cause and the time (ui) |
| SIMPL-4699/AC1 | ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| SIMPL-4699/AC2 | ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| SIMPL-4699/AC3 | ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| SIMPL-4746/AC1 | ui_templates.feature: The summary page has one tab per participant type and shows the procedure of the selected type (ui) |
| SIMPL-4746/AC2 | ui_templates.feature: The summary page has one tab per participant type and shows the procedure of the selected type (ui) |
| SIMPL-4746/AC3 | ui_templates.feature: The summary page offers editing of an existing procedure (ui) |
| SIMPL-4746/AC4 | ui_templates.feature: A participant type without a procedure offers its creation (ui) |
| SIMPL-4746/AC5 | ui_templates.feature: The summary page has one tab per participant type and shows the procedure of the selected type (ui) |
| SIMPL-4747/AC1 | ui_templates.feature: A participant type without a procedure offers its creation (ui) |
| SIMPL-4747/AC2 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-4747/AC3 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-4747/AC4 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-4747/AC5 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-4747/AC6 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-4747/AC7 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-5114/AC1 | templates_procedure.feature: The manager reads a template by its id |
| SIMPL-5114/AC2 | templates_procedure.feature: The manager updates a template and gets 200 with the new details |
| SIMPL-5114/AC3 | templates_procedure.feature: The manager deletes a template that no request uses and gets 204 |
| SIMPL-5114/AC4 | templates_procedure.feature: The manager creates a template and gets 201 with its details |
| SIMPL-5114/AC5 | templates_procedure.feature: The manager lists all templates with their ids |
| SIMPL-5114/AC6 | templates_procedure.feature: <user>, without the T2IAA_M role, gets 403 on <method> <path> |
| SIMPL-5115/AC1 | templates_mime_types.feature: The manager reads a MIME type by its id |
| SIMPL-5115/AC2 | templates_mime_types.feature: The manager updates a MIME type and gets 200 with the new details |
| SIMPL-5115/AC3 | templates_mime_types.feature: The manager deletes a MIME type and gets 204 |
| SIMPL-5115/AC4 | templates_mime_types.feature: The manager creates a MIME type and gets 201 with its details |
| SIMPL-5115/AC5 | templates_mime_types.feature: The manager lists the MIME types |
| SIMPL-5115/AC6 | templates_mime_types.feature: <user>, without the T2IAA_M role, gets 403 on <method> <path> |
| SIMPL-5152/AC1 | requests_comments.feature: The applicant adds a comment to its request in progress<br>requests_comments.feature: The NOTARY adds a comment to a request in review |
| SIMPL-5152/AC2 | requests_comments.feature: The applicant adds a comment to its request in progress<br>requests_comments.feature: The NOTARY adds a comment to a request in review |
| SIMPL-5152/AC3 | requests_comments.feature: <user>, who may not comment, gets 403 and no comment is stored |
| SIMPL-5152/AC4 | requests_comments.feature: A comment on an unknown request answers 404 (<user>) |
| SIMPL-5152/AC5 | requests_comments.feature: An empty or missing comment (<body>) answers 400 and nothing is stored<br>requests_comments.feature: A JSON null body answers 400 and nothing is stored |
| SIMPL-5152/AC6 | regression.feature: REG-003 A comment carries the author, a timestamp and the content, newest first<br>requests_comments.feature: The applicant adds a comment to its request in progress<br>requests_comments.feature: The NOTARY adds a comment to a request in review<br>requests_comments.feature: Comments are listed newest first |
| SIMPL-5152/AC7 | requests_comments.feature: The applicant comments on someone else's request and gets 404 |
| SIMPL-5190/AC1 | requests_documents.feature: An empty request for an additional document (<body>) answers 400 and adds nothing |
| SIMPL-5190/AC2 | requests_documents.feature: A request for an additional document that is not valid JSON answers 400 and adds nothing |
| SIMPL-5190/AC3 | requests_documents.feature: The NOTARY requests an additional document on a request in review |
| SIMPL-5190/AC4 | requests_documents.feature: A request for an additional document with <what> answers 400 and adds nothing |
| SIMPL-5190/AC5 | requests_documents.feature: A request for an additional document with <what> answers 400 and adds nothing |
| SIMPL-5190/AC6 | requests_documents.feature: A request for an additional document with <what> answers 400 and adds nothing |
| SIMPL-5190/AC7 | requests_documents.feature: The NOTARY requests an additional document on a request in review |
| SIMPL-5190/AC8 | not covered: D5 and D11 make an unknown id inside the upload body a 400; that case is checked under SIMPL-5190/AC6. |
| SIMPL-5190/AC9 | not covered: A 500 cannot be caused on purpose through the API. |
| SIMPL-5193/AC1 | requests_documents.feature: The applicant uploads a PDF to a document slot of its request |
| SIMPL-5193/AC2 | requests_documents.feature: A body that is not valid JSON answers 400 and nothing is stored |
| SIMPL-5193/AC3 | requests_documents.feature: The applicant uploads a PDF to a document slot of its request |
| SIMPL-5193/AC4 | not covered: Contradicts D11: the upload body carries no mimeType. |
| SIMPL-5193/AC5 | requests_documents.feature: An upload with <what> answers 400 and nothing is stored |
| SIMPL-5193/AC6 | not covered: Contradicts D11 and D63: MIME values are managed values, not checked against RFC 6838. |
| SIMPL-5193/AC7 | requests_documents.feature: Content that does not match the PDF slot (<fixture>) answers 400 and nothing is stored |
| SIMPL-5193/AC8 | requests_documents.feature: The applicant uploads a PDF to a document slot of its request<br>requests_documents.feature: The applicant and the NOTARY read one document of the request |
| SIMPL-5193/AC9 | requests_documents.feature: The applicant uploads the same document again |
| SIMPL-5193/AC10 | requests_documents.feature: The applicant uploads to someone else's request and gets 404 |
| SIMPL-5236/AC1 | requests_read_list.feature: The applicant reads its own request |
| SIMPL-5236/AC4 | requests_create.feature: An applicant with no request creates one with the template id and gets 201 with the full request |
| SIMPL-5236/AC5 | requests_read_list.feature: The NOTARY lists the requests of every applicant, with the contact e-mail<br>requests_read_list.feature: The list pages through the requests with the page and size parameters<br>requests_read_list.feature: The list is sorted by the creation time <order> |
| SIMPL-5236/AC6 | requests_read_list.feature: The applicant lists only its own requests, with the contact e-mail |
| SIMPL-5236/AC7 | requests_read_list.feature: A user with neither NOTARY nor APPLICANT gets 403 on <method> of a request<br>requests_read_list.feature: A user with neither NOTARY nor APPLICANT gets 403 on the request list |
| SIMPL-5236/AC8 | requests_read_list.feature: An applicant gets 404 for someone else's request on <method> <path> |
| SIMPL-5488/AC1 | not covered: An Identity Provider operation (PUT /participants/{id}/csr), not served by Onboarding (D18, D78). The CSR upload through the applicant page is covered in the UI features. |
| SIMPL-5488/AC2 | not covered: An Identity Provider operation (PUT /participants/{id}/csr), not served by Onboarding (D18, D78). The CSR upload through the applicant page is covered in the UI features. |
| SIMPL-5488/AC3 | not covered: An Identity Provider operation (PUT /participants/{id}/csr), not served by Onboarding (D18, D78). The CSR upload through the applicant page is covered in the UI features. |
| SIMPL-5488/AC4 | not covered: An Identity Provider operation (PUT /participants/{id}/csr), not served by Onboarding (D18, D78). The CSR upload through the applicant page is covered in the UI features. |
| SIMPL-5488/AC5 | not covered: An Identity Provider operation (PUT /participants/{id}/csr), not served by Onboarding (D18, D78). The CSR upload through the applicant page is covered in the UI features. |
| SIMPL-5504/AC1 | lifecycle_decisions.feature: The NOTARY approves a request in review |
| SIMPL-5504/AC2 | lifecycle_decisions.feature: <user> without the NOTARY role cannot approve |
| SIMPL-5504/AC3 | lifecycle_decisions.feature: Approving a request that is already <status> answers 400 and changes nothing |
| SIMPL-5504/AC4 | lifecycle_decisions.feature: Approving an unknown request answers 404 |
| SIMPL-5504/AC5 | lifecycle_decisions.feature: Approving a request that is already <status> answers 400 and changes nothing<br>lifecycle_decisions.feature: The NOTARY's <action> on a request in <status> is refused with 400 |
| SIMPL-5505/AC1 | lifecycle_decisions.feature: The NOTARY rejects a request in review with a cause |
| SIMPL-5505/AC2 | lifecycle_decisions.feature: Rejecting without a valid cause answers 400 (<case>) |
| SIMPL-5505/AC3 | lifecycle_decisions.feature: <user> without the NOTARY role cannot reject |
| SIMPL-5505/AC4 | lifecycle_decisions.feature: Rejecting a request that is already <status> answers 400 and changes nothing |
| SIMPL-5505/AC5 | lifecycle_decisions.feature: Rejecting an unknown request answers 404 |
| SIMPL-5505/AC6 | lifecycle_decisions.feature: Rejecting a request that is already <status> answers 400 and changes nothing<br>lifecycle_decisions.feature: The NOTARY's <action> on a request in <status> is refused with 400 |
| SIMPL-5594/AC1 | ui_credentials.feature: After a CSR upload an approved request shows an enabled "Download Credentials" button (ui) |
| SIMPL-5594/AC2 | not covered: D78: a renewed credential is superseded and not built. |
| SIMPL-5594/AC3 | ui_credentials.feature: The "Download Credentials" button is not displayed when <case> (ui) |
| SIMPL-5594/AC4 | ui_credentials.feature: The first click issues a credential, stores its id and downloads certificate.pem (ui) |
| SIMPL-5698/AC1 | ui_applicant_requests.feature: The detail page of a new request lists the documents of the template for the chosen type (ui) |
| SIMPL-5698/AC2 | ui_applicant_requests.feature: The detail page of a new request lists the documents of the template for the chosen type (ui) |
| SIMPL-5698/AC3 | ui_applicant_requests.feature: Without all mandatory documents the "Submit" button is visible but disabled (ui) |
| SIMPL-5698/AC4 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-5698/AC5 | ui_applicant_requests.feature: The participant type list holds only the types that have a template (ui) |
| SIMPL-6248/AC1 | lifecycle_mail_and_jobs.feature: An IN_PROGRESS request whose timeframe ran out is rejected for inactivity; a request in review is not<br>lifecycle_mail_and_jobs.feature: A request with time left is not expired by the job |
| SIMPL-6248/AC2 | lifecycle_mail_and_jobs.feature: An IN_PROGRESS request whose timeframe ran out is rejected for inactivity; a request in review is not |
| SIMPL-6248/AC3 | lifecycle_mail_and_jobs.feature: An IN_PROGRESS request whose timeframe ran out is rejected for inactivity; a request in review is not |
| SIMPL-6248/AC4 | lifecycle_mail_and_jobs.feature: Only one instance runs the expiry job at a time, and a failed run logs an ERROR line (wip) |
| SIMPL-6248/AC5 | lifecycle_mail_and_jobs.feature: Only one instance runs the expiry job at a time, and a failed run logs an ERROR line (wip) |
| SIMPL-6270/AC1 | lifecycle_decisions.feature: The NOTARY requests a revision: the same request goes back to IN_PROGRESS |
| SIMPL-6270/AC2 | lifecycle_decisions.feature: A revision of a request in <status> answers 400 "Operation not permitted" |
| SIMPL-6270/AC3 | lifecycle_decisions.feature: <user> without the NOTARY role cannot request a revision (403, D5) |
| SIMPL-6270/AC4 | lifecycle_decisions.feature: A revision of a request that is already <status> answers 400 |
| SIMPL-6270/AC5 | lifecycle_decisions.feature: A revision of an unknown request answers 404 |
| SIMPL-6273/AC1 | lifecycle_decisions.feature: The NOTARY's <action> on a request in <status> is refused with 400<br>lifecycle_decisions.feature: Rejecting a request in <status> is refused with 400 |
| SIMPL-6273/AC2 | lifecycle_decisions.feature: Every status change records the time of the latest status change |
| SIMPL-6283/AC1 | ui_notary_requests.feature: Requesting a revision asks for confirmation, then shows feedback and the status "In progress" (ui) |
| SIMPL-6283/AC2 | ui_notary_requests.feature: Requesting a revision asks for confirmation, then shows feedback and the status "In progress" (ui) |
| SIMPL-6283/AC3 | ui_notary_requests.feature: Requesting a revision asks for confirmation, then shows feedback and the status "In progress" (ui) |
| SIMPL-6283/AC4 | ui_notary_requests.feature: Requesting a revision asks for confirmation, then shows feedback and the status "In progress" (ui) |
| SIMPL-6283/AC5 | ui_notary_requests.feature: Outside IN_REVIEW (<status>) revision, comments and document requests are disabled for the NOTARY (ui) |
| SIMPL-6283/AC6 | ui_notary_requests.feature: Outside IN_REVIEW (<status>) revision, comments and document requests are disabled for the NOTARY (ui) |
| SIMPL-6284/AC1 | ui_applicant_requests.feature: The applicant submits a complete request after confirming, and sees the new status (ui) |
| SIMPL-6284/AC2 | ui_applicant_requests.feature: Without all mandatory documents the "Submit" button is visible but disabled (ui)<br>ui_applicant_requests.feature: A request in progress shows its expiration date (ui)<br>ui_applicant_requests.feature: In status <status> submit, comments and uploads are disabled for the applicant (ui) |
| SIMPL-6362/AC1 | lifecycle_submit_evaluation.feature: The NOTARY retries the FAULT executions: only they run again and the request goes through EVALUATING |
| SIMPL-6362/AC2 | lifecycle_submit_evaluation.feature: Retrying when no execution is FAULT answers 400 with the story's message |
| SIMPL-6364/AC1 | templates_validation_rules.feature: The manager lists the content check rules of the template |
| SIMPL-6364/AC2 | templates_validation_rules.feature: The manager creates a content check rule and gets 201 |
| SIMPL-6364/AC3 | templates_validation_rules.feature: The manager updates a content check rule and gets 200 |
| SIMPL-6364/AC4 | templates_validation_rules.feature: A content check rule update with an invalid date is refused and nothing changes |
| SIMPL-6364/AC5 | templates_validation_rules.feature: A content check rule cannot change its type |
| SIMPL-6364/AC6 | templates_validation_rules.feature: <user>, without the T2IAA_M role, gets 403 on <method> of the rules |
| SIMPL-7923/AC1 | ui_rules.feature: Without rules the Rules tab says "No rules have been created" (ui) |
| SIMPL-7923/AC2 | ui_rules.feature: With rules the Rules tab lists them (ui) |
| SIMPL-7923/AC3 | ui_rules.feature: Without document templates the Rules tab says no rules can be created (ui) |
| SIMPL-7923/AC4 | ui_rules.feature: With a document template the Rules tab shows "Edit Rules" (ui) |
| SIMPL-7923/AC5 | ui_rules.feature: The manager creates a content check rule with the endpoint of the validation service (ui) |
| SIMPL-7923/AC6 | ui_rules.feature: The manager creates a content check rule with the endpoint of the validation service (ui) |
| SIMPL-7923/AC7 | ui_rules.feature: Editing a <kind> rule allows every field but the type, and saving updates it (ui) |
| SIMPL-7923/AC8 | ui_rules.feature: The manager creates a content check rule with the endpoint of the validation service (ui)<br>ui_rules.feature: Editing a <kind> rule allows every field but the type, and saving updates it (ui) |
| SIMPL-7924/AC1 | lifecycle_submit_evaluation.feature: Submitting a request with a content rule moves it to EVALUATING, then to IN_REVIEW<br>lifecycle_submit_evaluation.feature: The validation call carries a client-credentials token of onboarding-sa and the document in base64 |
| SIMPL-7924/AC2 | lifecycle_submit_evaluation.feature: After a revision, submitting with an updated document that has rules moves the request to EVALUATING |
| SIMPL-7924/AC3 | lifecycle_submit_evaluation.feature: Submitting a request in <status> answers 400 "Operation not permitted" |
| SIMPL-7924/AC4 | lifecycle_submit_evaluation.feature: A disabled rule is not copied into a new request and is never evaluated |
| SIMPL-7928/AC1 | templates_procedure.feature: A template created with no identity attributes lists an empty set |
| SIMPL-7928/AC2 | templates_procedure.feature: Replacing the identity attributes links only the codes sent |
| SIMPL-7928/AC3 | not covered: D73 is dropped: template identity attribute codes are not checked. |
| SIMPL-7928/AC4 | templates_procedure.feature: A malformed identity attribute body is refused with a 400 problem (<case>)<br>templates_procedure.feature: An identity attribute body that is not JSON is refused with a 400 problem |
| SIMPL-7928/AC5 | templates_procedure.feature: <user>, without the T2IAA_M role, cannot replace the identity attributes of a template |
| SIMPL-7929/AC1 | lifecycle_identity_and_documents.feature: Before any change the request has the identity attributes of its template |
| SIMPL-7929/AC2 | lifecycle_identity_and_documents.feature: The NOTARY replaces the identity attributes; only the codes sent stay linked |
| SIMPL-7929/AC3 | lifecycle_identity_and_documents.feature: The NOTARY replaces the identity attributes; only the codes sent stay linked |
| SIMPL-7929/AC4 | lifecycle_identity_and_documents.feature: An empty list unlinks every identity attribute |
| SIMPL-7929/AC5 | lifecycle_identity_and_documents.feature: A code the dataspace does not know answers 400 and the stored codes stay |
| SIMPL-7929/AC6 | lifecycle_identity_and_documents.feature: <user> without the NOTARY role cannot change the identity attributes of a request |
| SIMPL-8226/AC1 | regression_ui.feature: REG-009 Retry Failed Rules sends a request with FAULT executions back to evaluation (ui)<br>ui_notary_requests.feature: With a FAULT execution in review the NOTARY retries the failed rules (ui) |
| SIMPL-8226/AC2 | regression_ui.feature: REG-008 SIMPL-8226 AC2 No Retry Failed Rules button when all rules ended without FAULT (ui)<br>ui_notary_requests.feature: Without FAULT executions the retry button is not shown (ui) |
| SIMPL-8226/AC3 | regression_ui.feature: REG-008 SIMPL-8226 AC3 No Retry Failed Rules button when no rules are defined (ui)<br>ui_notary_requests.feature: Without rules the retry button is not shown (ui) |
| SIMPL-8227/AC1 | ui_templates.feature: A new template has an empty identity attribute list with "Edit Attributes" and "Add Attribute" (ui) |
| SIMPL-8227/AC2 | ui_templates.feature: A new template has an empty identity attribute list with "Edit Attributes" and "Add Attribute" (ui) |
| SIMPL-8227/AC3 | ui_templates.feature: The manager picks attributes from the data space catalogue in a pop-up and saves them (ui) |
| SIMPL-8227/AC4 | regression_ui.feature: REG-016 Selected attributes are added and saved on the template (ui)<br>ui_templates.feature: The manager picks attributes from the data space catalogue in a pop-up and saves them (ui) |
| SIMPL-8227/AC5 | ui_templates.feature: Removing an attribute with the trash icon and saving unlinks it and returns to read-only (ui) |
| SIMPL-8228/AC1 | ui_notary_requests.feature: The Recap tab shows the default identity attributes of the template (ui) |
| SIMPL-8228/AC2 | ui_notary_requests.feature: The NOTARY adds a data space attribute that the request does not have yet and saves (ui) |
| SIMPL-8228/AC3 | ui_notary_requests.feature: The NOTARY adds a data space attribute that the request does not have yet and saves (ui) |
| SIMPL-8228/AC4 | ui_notary_requests.feature: The NOTARY adds a data space attribute that the request does not have yet and saves (ui) |
| SIMPL-8228/AC5 | ui_notary_requests.feature: The NOTARY removes an attribute from the request with the trash icon and saves (ui) |
| SIMPL-8228/AC6 | ui_notary_requests.feature: Approving without identity attributes warns that the participant gets none (ui) |
| SIMPL-8228/AC7 | ui_notary_requests.feature: Approving with attributes no longer in the data space warns and names them (ui) |
| SIMPL-8410/AC1 | templates_procedure.feature: Document templates are created with a name stored next to the description |
| SIMPL-8410/AC2 | templates_procedure.feature: The name of a document template is updated |
| SIMPL-8410/AC3 | templates_procedure.feature: Reading a template shows the name of each document template |
| SIMPL-8499/AC1 | templates_validation_rules.feature: The manager lists the composite rules of the template |
| SIMPL-8499/AC2 | templates_validation_rules.feature: The manager creates a composite rule with two child rules and gets 201 |
| SIMPL-8499/AC3 | templates_validation_rules.feature: The manager updates a composite rule and gets 200 |
| SIMPL-8499/AC4 | templates_validation_rules.feature: A composite rule update with an unknown strategy is refused and nothing changes |
| SIMPL-8499/AC5 | templates_validation_rules.feature: A composite rule with one child rule is refused on create<br>templates_validation_rules.feature: A composite rule with one child rule is refused on update |
| SIMPL-8499/AC6 | templates_validation_rules.feature: A composite rule cannot change its type |
| SIMPL-8499/AC7 | templates_validation_rules.feature: <user>, without the T2IAA_M role, gets 403 on <method> of the rules |
| SIMPL-8500/AC1 | ui_rules.feature: A composite rule can be expanded and previewed with its children (ui) |
| SIMPL-8500/AC2 | ui_rules.feature: A composite rule can be expanded and previewed with its children (ui) |
| SIMPL-8500/AC3 | ui_rules.feature: Editing a composite rule: heading fields, child edit with highlight, and child removal with confirmation (ui) |
| SIMPL-8500/AC4 | ui_rules.feature: Editing a composite rule: heading fields, child edit with highlight, and child removal with confirmation (ui) |
| SIMPL-8500/AC5 | ui_rules.feature: The manager creates a composite rule with two children and saves it (ui) |
| SIMPL-8500/AC6 | ui_rules.feature: Editing a composite rule: heading fields, child edit with highlight, and child removal with confirmation (ui) |
| SIMPL-8500/AC7 | ui_rules.feature: A validation error in a <level> highlights the field and disables saving (ui) |
| SIMPL-8500/AC8 | ui_rules.feature: A validation error in a <level> highlights the field and disables saving (ui) |
| SIMPL-8500/AC9 | ui_rules.feature: A validation error in a <level> highlights the field and disables saving (ui) |
| SIMPL-8500/AC10 | ui_rules.feature: At the configured maximum nesting level no further child rule can be added (ui) |
| SIMPL-8500/AC11 | ui_rules.feature: The manager creates a composite rule with two children and saves it (ui) |
| SIMPL-8500/AC12 | ui_rules.feature: The manager creates a composite rule with two children and saves it (ui) |
| SIMPL-8887/AC1 | regression_ui.feature: REG-005 SIMPL-8887 AC1 The Document Name field of a new document template is mandatory (ui)<br>ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui)<br>ui_templates.feature: A document without a name cannot be saved (ui) |
| SIMPL-8887/AC2 | ui_templates.feature: The manager renames a document template and sees the name in the list (ui) |
| SIMPL-8887/AC3 | ui_templates.feature: The manager renames a document template and sees the name in the list (ui) |
| SIMPL-9745/AC1 | templates_procedure.feature: A template is created with a timeframe and a time unit |
| SIMPL-9745/AC2 | templates_procedure.feature: A template is updated with a timeframe and a time unit |
| SIMPL-9745/AC3 | templates_procedure.feature: Reading a template shows the timeframe and the time unit |
| SIMPL-9746/AC1 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-9746/AC2 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-9746/AC3 | ui_templates.feature: The detail page shows the timeframe with its unit (ui) |
| SIMPL-10115/AC1 | lifecycle_mail_and_jobs.feature: A REJECTED request older than the retention period is deleted with its documents and comments (wip) |
| SIMPL-10115/AC2 | lifecycle_mail_and_jobs.feature: A REJECTED request older than the retention period is deleted with its documents and comments (wip)<br>lifecycle_mail_and_jobs.feature: The retention job deletes the applicant account when no other request is left (wip) |
| SIMPL-10115/AC3 | lifecycle_mail_and_jobs.feature: Only one instance runs the retention job at a time, and a failed run logs an ERROR line (wip) |
| SIMPL-10115/AC4 | lifecycle_mail_and_jobs.feature: Only one instance runs the retention job at a time, and a failed run logs an ERROR line (wip) |
| SIMPL-10510/AC1 | templates_validation_rules.feature: The manager lists the presence check rules of the template |
| SIMPL-10510/AC2 | templates_validation_rules.feature: The manager creates a presence check rule and gets 201 |
| SIMPL-10510/AC3 | templates_validation_rules.feature: The manager updates a presence check rule and gets 200 |
| SIMPL-10510/AC4 | templates_validation_rules.feature: A presence check rule update with a wrong value type is refused and nothing changes |
| SIMPL-10510/AC5 | templates_validation_rules.feature: A presence check rule cannot change its type |
| SIMPL-10510/AC6 | templates_validation_rules.feature: <user>, without the T2IAA_M role, gets 403 on <method> of the rules |
| SIMPL-10511/AC1 | ui_rules.feature: Without rules the Rules tab says "No rules have been created" (ui) |
| SIMPL-10511/AC2 | ui_rules.feature: With rules the Rules tab lists them (ui) |
| SIMPL-10511/AC3 | ui_rules.feature: Without document templates the Rules tab says no rules can be created (ui) |
| SIMPL-10511/AC4 | ui_rules.feature: With a document template the Rules tab shows "Edit Rules" (ui) |
| SIMPL-10511/AC5 | ui_rules.feature: The manager creates a presence check rule with all its fields (ui) |
| SIMPL-10511/AC6 | ui_rules.feature: The manager creates a presence check rule with all its fields (ui) |
| SIMPL-10511/AC7 | ui_rules.feature: Editing a <kind> rule allows every field but the type, and saving updates it (ui) |
| SIMPL-10511/AC8 | ui_rules.feature: The manager creates a presence check rule with all its fields (ui)<br>ui_rules.feature: Editing a <kind> rule allows every field but the type, and saving updates it (ui) |
| SIMPL-10611/AC1 | lifecycle_submit_evaluation.feature: Every rule SUCCESS and none for approval: the request goes to IN_REVIEW |
| SIMPL-10611/AC2 | lifecycle_submit_evaluation.feature: Every rule SUCCESS and one for approval: the request is approved automatically |
| SIMPL-10611/AC3 | lifecycle_submit_evaluation.feature: The validator answers <code>: the execution is FAULT and the request goes to IN_REVIEW<br>lifecycle_submit_evaluation.feature: The validator answers 400 without errors: the execution is FAULT, not REJECTED<br>lifecycle_submit_evaluation.feature: The validator answers after more than 10 seconds: the execution is FAULT |
| SIMPL-10611/AC4 | lifecycle_submit_evaluation.feature: A rule that is not required is REJECTED: the request goes to IN_REVIEW with the validator's remark |
| SIMPL-10611/AC5 | lifecycle_submit_evaluation.feature: A required rule is REJECTED: the request goes back to IN_PROGRESS (temporarily rejected) |
| SIMPL-10820/AC1 | lifecycle_submit_evaluation.feature: After an automatic return for correction, the updated document is evaluated again |
| SIMPL-10820/AC2 | lifecycle_submit_evaluation.feature: A FAULT execution runs again on re-submission; an unchanged REJECTED one does not |
| SIMPL-10820/AC3 | lifecycle_submit_evaluation.feature: Re-submitting with every execution SUCCESS and no document changed goes straight to IN_REVIEW |
| SIMPL-10820/AC4 | lifecycle_submit_evaluation.feature: Submitting a request in <status> answers 400 "Operation not permitted" |
| SIMPL-10821/AC1 | lifecycle_submit_evaluation.feature: Submitting a request without rules moves it to IN_REVIEW and answers 200 with the request |
| SIMPL-10821/AC2 | lifecycle_submit_evaluation.feature: Submitting a request in <status> answers 400 "Operation not permitted" |
| SIMPL-12206/AC1 | lifecycle_submit_evaluation.feature: A request stuck in EVALUATING beyond the evaluation timeout goes to IN_REVIEW with FAULT executions (wip) |
| SIMPL-12206/AC2 | lifecycle_submit_evaluation.feature: A request stuck in EVALUATING beyond the evaluation timeout goes to IN_REVIEW with FAULT executions (wip) |
| SIMPL-12206/AC3 | lifecycle_submit_evaluation.feature: A failing run of the stuck evaluation job is rolled back and retried on the next run (wip) |
| SIMPL-13256/AC1 | ui_notary_requests.feature: In review, requesting a document tells the NOTARY that a revision must be requested (ui) |
| SIMPL-13256/AC2 | ui_notary_requests.feature: In review, requesting a document tells the NOTARY that a revision must be requested (ui) |
| SIMPL-13256/AC3 | ui_notary_requests.feature: Outside review, a requested document without content shows that the applicant has not uploaded it (ui) |
| SIMPL-13257/AC1 | regression_ui.feature: REG-013 While the request is in review the applicant is told the upload comes after the review (ui)<br>ui_applicant_requests.feature: While the request is in review the applicant is told the requested document can be uploaded after the review (ui) |
| SIMPL-13257/AC2 | ui_applicant_requests.feature: After a revision the applicant sees the requested document with its MIME type and can upload it (ui) |
| SIMPL-15726/AC1 | ui_credentials.feature: An approved request without a credential shows an enabled CSR upload (ui) |
| SIMPL-15726/AC2 | ui_credentials.feature: Once the request has a credentialId the CSR upload is disabled with a message (ui) |
| SIMPL-17750/AC1 | ui_credentials.feature: After a CSR upload an approved request shows an enabled "Download Credentials" button (ui) |
| SIMPL-17750/AC2 | ui_credentials.feature: With a linked credential the button stays enabled and downloads the same credential again (ui) |
| SIMPL-17944/AC1 | ui_credentials.feature: An approved request without a credential shows an enabled CSR upload (ui) |
| SIMPL-17944/AC2 | ui_credentials.feature: A valid CSR is sent to the Identity Provider and a success message is shown (ui) |
| SIMPL-17944/AC3 | ui_credentials.feature: A CSR that the Identity Provider refuses shows an error and no credential is issued (ui) |
| SIMPL-17944/AC4 | ui_credentials.feature: A valid CSR is sent to the Identity Provider and a success message is shown (ui) |
| SIMPL-17945/AC1 | ui_credentials.feature: After a CSR upload an approved request shows an enabled "Download Credentials" button (ui) |
| SIMPL-17945/AC2 | ui_credentials.feature: The first click issues a credential, stores its id and downloads certificate.pem (ui) |
| SIMPL-17945/AC3 | ui_credentials.feature: The "Download Credentials" button is not displayed when <case> (ui) |
| SIMPL-17945/AC4 | ui_credentials.feature: The first click issues a credential, stores its id and downloads certificate.pem (ui) |
| SIMPL-18234/AC1 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-18234/AC2 | ui_templates.feature: The manager creates a procedure with documents, a timeframe with unit and application instructions (ui) |
| SIMPL-18234/AC3 | ui_templates.feature: The manager updates the application instructions and sees them on the detail page (ui) |
| SIMPL-18234/AC4 | ui_templates.feature: The manager updates the application instructions and sees them on the detail page (ui) |
| SIMPL-18234/AC5 | ui_templates.feature: The <tab> tab of the update page warns to keep the instructions in line (ui) |
| SIMPL-18234/AC6 | ui_templates.feature: The manager updates the application instructions and sees them on the detail page (ui) |
| SIMPL-18235/AC1 | templates_procedure.feature: A template is created with application instructions |
| SIMPL-18235/AC2 | templates_procedure.feature: A template is created with empty application instructions, which are stored as sent |
| SIMPL-18235/AC3 | templates_procedure.feature: A template is updated with new application instructions |
| SIMPL-18235/AC4 | templates_procedure.feature: Empty application instructions on update empty the stored value |
| SIMPL-18235/AC5 | templates_procedure.feature: Application instructions longer than 2000 characters are refused with 400 |
| SIMPL-18329/AC1 | ui_applicant_requests.feature: The detail page shows the application instructions of the template as plain text (ui) |
| SIMPL-18911/AC1 | regression_ui.feature: REG-014 A document template used by a rule cannot be deleted (ui)<br>ui_templates.feature: A document template used by a rule cannot be deleted and the UI says why (ui) |
| SIMPL-19809/AC1 | requests_create.feature: The applicant reads the application instructions of the template on the request |
| SIMPL-19809/AC2 | requests_create.feature: Without instructions on the template the request has no application instructions |
| SIMPL-19832/AC1 | lifecycle_mail_and_jobs.feature: A request submitted without rules reaches IN_REVIEW: every NOTARY gets the review mail<br>lifecycle_mail_and_jobs.feature: A request reaches IN_REVIEW after the rule evaluation: every NOTARY gets the review mail |
| SIMPL-19832/AC2 | not covered: D20 sends no NOTARY mail on automatic approval. |
| SIMPL-19833/AC1 | lifecycle_mail_and_jobs.feature: The NOTARY approves: the applicant gets a mail with the organisation and the new status |
| SIMPL-19833/AC2 | lifecycle_mail_and_jobs.feature: The request is approved automatically: the applicant gets a mail with the new status |
| SIMPL-19833/AC3 | lifecycle_mail_and_jobs.feature: The NOTARY rejects: the applicant gets a mail with the new status and the cause |
| SIMPL-19833/AC4 | lifecycle_mail_and_jobs.feature: The NOTARY requests a revision: the applicant gets a mail with the new status |
| SIMPL-19833/AC5 | lifecycle_mail_and_jobs.feature: The request is returned for correction automatically: the applicant gets a mail with the new status |
| SIMPL-19833/AC6 | lifecycle_mail_and_jobs.feature: An IN_PROGRESS request whose timeframe ran out is rejected for inactivity; a request in review is not |
| SIMPL-20243/AC1 | ui_applicant_requests.feature: An eIDAS user sees the eIDAS document and an enabled "Retrieve My eIDAS Data" button (ui) |
| SIMPL-20243/AC2 | ui_applicant_requests.feature: An eIDAS user sees the eIDAS document and an enabled "Retrieve My eIDAS Data" button (ui) |
| SIMPL-20243/AC3 | ui_applicant_requests.feature: Retrieving the eIDAS data shows "View My eIDAS Data" and a pop-up with the attributes (ui) |
| SIMPL-20243/AC4 | ui_applicant_requests.feature: Retrieving the eIDAS data shows "View My eIDAS Data" and a pop-up with the attributes (ui) |
| SIMPL-20243/AC5 | ui_applicant_requests.feature: A user not logged in with eIDAS sees the note on the eIDAS document (ui) |
| SIMPL-20243/AC6 | ui_applicant_requests.feature: An error of the API behind "<button>" shows an error message (ui) |
| SIMPL-20243/AC7 | ui_applicant_requests.feature: An error of the API behind "<button>" shows an error message (ui) |
| SIMPL-20249/AC1 | lifecycle_eidas.feature: The applicant logged in with eIDAS fetches the eIDAS document into the request |
| SIMPL-20249/AC2 | lifecycle_eidas.feature: An applicant who did not log in with eIDAS cannot fetch the eIDAS document |
| SIMPL-20249/AC3 | lifecycle_eidas.feature: Fetching into a document that is not of type EIDAS answers 400 |
| SIMPL-20249/AC4 | lifecycle_eidas.feature: <user> without the APPLICANT role cannot fetch eIDAS documents |
| SIMPL-20249/AC5 | lifecycle_eidas.feature: A call without a token cannot fetch eIDAS documents |
| SIMPL-20250/AC1 | ui_rules.feature: With eIDAS enabled and an eIDAS document the "eIDAS rule" item is offered and clickable (ui) |
| SIMPL-20250/AC2 | ui_rules.feature: Without an eIDAS document the "eIDAS rule" item is not clickable and says why (ui) |
| SIMPL-20250/AC3 | ui_rules.feature: With eIDAS enabled and an eIDAS document the "eIDAS rule" item is offered and clickable (ui) |
| SIMPL-20250/AC4 | ui_rules.feature: The eIDAS rule form has the eIDAS fields (ui) |
| SIMPL-20250/AC5 | ui_rules.feature: A complete eIDAS rule form enables "Save Changes" and the rule is saved (ui) |
| SIMPL-20250/AC6 | ui_rules.feature: Updating an existing eIDAS rule enables "Save Changes" and saves the change (ui) |
| SIMPL-20250/AC7 | ui_rules.feature: A complete eIDAS rule form enables "Save Changes" and the rule is saved (ui)<br>ui_rules.feature: Updating an existing eIDAS rule enables "Save Changes" and saves the change (ui) |
| SIMPL-20250/AC8 | ui_rules.feature: With eIDAS disabled the "eIDAS rule" item is not offered (ui) |
| SIMPL-20250/AC9 | ui_templates.feature: The deployment guide names the eIDAS switch and says it is off by default (wip, ui) |
| SIMPL-20251/AC1 | templates_validation_rules.feature: The manager creates an eIDAS rule with all its parameters and gets 201 |
| SIMPL-20251/AC2 | templates_validation_rules.feature: The manager updates an eIDAS rule and gets 200 |
| SIMPL-20251/AC3 | templates_validation_rules.feature: An eIDAS rule cannot change its type |
| SIMPL-20251/AC4 | templates_validation_rules.feature: <user>, without the T2IAA_M role, gets 403 on <method> of the rules |
| SIMPL-20251/AC5 | templates_validation_rules.feature: A call without a token on the rules answers 401 (<method>) |
| SIMPL-20251/AC6 | templates_eidas.feature: With eIDAS off an eIDAS rule is refused with 403 and not stored |
| SIMPL-20251/AC7 | not covered: Deployment documentation, not visible through the API. |
| SIMPL-20516/AC1 | ui_templates.feature: With eIDAS enabled the manager adds an eIDAS document with prefilled values (ui) |
| SIMPL-20516/AC2 | regression_ui.feature: REG-015 The eIDAS document form is prefilled (ui)<br>ui_templates.feature: With eIDAS enabled the manager adds an eIDAS document with prefilled values (ui) |
| SIMPL-20516/AC3 | ui_templates.feature: Once an eIDAS document is saved the item is disabled with a message (ui) |
| SIMPL-20516/AC4 | ui_templates.feature: With eIDAS disabled the eIDAS document item is not offered (ui) |
| SIMPL-20516/AC5 | ui_templates.feature: The deployment guide names the eIDAS switch and says it is off by default (wip, ui) |
| SIMPL-20517/AC1 | ui_templates.feature: The "Add Documents" button opens a list with at least "User Upload" (ui) |
| SIMPL-20519/AC1 | templates_procedure.feature: A template is created with an UPLOAD and an EIDAS document template |
| SIMPL-20519/AC2 | templates_procedure.feature: Two EIDAS document templates in one new template answer 409 and nothing is stored |
| SIMPL-20519/AC3 | templates_procedure.feature: Adding a second EIDAS document template on update answers 409 |
| SIMPL-20519/AC4 | templates_eidas.feature: With eIDAS off a new template with an EIDAS document template is refused with 403 and not stored |
| SIMPL-20519/AC5 | templates_eidas.feature: With eIDAS off adding an EIDAS document template on update is refused with 403 |
| SIMPL-20519/AC6 | not covered: Deployment documentation, not visible through the API. |
| SIMPL-20532/AC1 | templates_procedure.feature: A template is created with an UPLOAD and an EIDAS document template |
| SIMPL-20532/AC2 | templates_procedure.feature: A new document template with type null becomes UPLOAD on create |
| SIMPL-20532/AC3 | templates_procedure.feature: A document template type that does not exist is refused on create and nothing is stored |
| SIMPL-20532/AC4 | templates_procedure.feature: A new document template with a type is added on update |
| SIMPL-20532/AC5 | regression.feature: REG-004 Changing the type of an existing document template answers 400 (D21)<br>templates_procedure.feature: Changing the type of an existing document template is refused |
| SIMPL-20532/AC6 | templates_procedure.feature: A new document template with type null is refused on update |
| SIMPL-20532/AC7 | templates_procedure.feature: A document template type that does not exist is refused on update |
| SIMPL-20596/AC1 | lifecycle_eidas.feature: <user> reads the eIDAS attributes after the fetch: names and values |
| SIMPL-20596/AC2 | lifecycle_eidas.feature: <user> reads the eIDAS attributes after the fetch: names and values |
| SIMPL-20596/AC3 | lifecycle_eidas.feature: <user> reads the eIDAS attributes before any fetch: an empty list (D53) |
| SIMPL-20596/AC4 | lifecycle_eidas.feature: <user> reads the eIDAS attributes before any fetch: an empty list (D53) |
| SIMPL-20596/AC5 | lifecycle_eidas.feature: An applicant reading the eIDAS document of another applicant's request gets 404 |
| SIMPL-20596/AC6 | lifecycle_eidas.feature: <user> reading eIDAS attributes of a document that is not EIDAS gets 400 |
| SIMPL-20596/AC7 | lifecycle_eidas.feature: <user> without APPLICANT or NOTARY cannot read eIDAS attributes |
| SIMPL-20596/AC8 | lifecycle_eidas.feature: A call without a token cannot read eIDAS attributes |
| SIMPL-20623/AC1 | lifecycle_eidas.feature: IS_PRESENT on an attribute the eIDAS document has: the rule is SUCCESS |
| SIMPL-20623/AC2 | lifecycle_eidas.feature: IS_PRESENT on an attribute the eIDAS document lacks: the rule is REJECTED |
| SIMPL-20623/AC3 | lifecycle_eidas.feature: CONTAINS with a part of the attribute's value: the rule is SUCCESS |
| SIMPL-20623/AC4 | lifecycle_eidas.feature: CONTAINS with a value the attribute does not contain: the rule is REJECTED, and a required one returns the request |
| SIMPL-20623/AC5 | not covered: An internal error of the eIDAS evaluation cannot be provoked through the API. |
| SIMPL-20637/AC1 | templates_eidas.feature: The manager lists the eIDAS attributes with their URI, names, person type and category |
| SIMPL-20637/AC2 | templates_eidas.feature: <user>, without the T2IAA_M role, cannot list the eIDAS attributes |
| SIMPL-20637/AC3 | templates_eidas.feature: A call without a token on the eIDAS attributes answers 401 |
| SIMPL-20637/AC4 | templates_eidas.feature: With eIDAS off the catalogue answers 403 'eIDAS Login feature disabled' |
| SIMPL-20637/AC5 | not covered: Deployment documentation, not visible through the API. |
| SIMPL-21599/AC1 | ui_notary_requests.feature: The NOTARY views the eIDAS attributes of the fetched eIDAS document (ui) |
| SIMPL-21602/AC6 | requests_create.feature: A user with a role other than APPLICANT (<user>) gets 403 and nothing is stored |
| SIMPL-21602/AC7 | requests_create.feature: A caller without a token gets 401 and nothing is stored |
| SIMPL-21602/AC8 | not covered: A pending role request cannot be set up over HTTP. |
| SIMPL-21608/AC3 | ui_access_and_entry.feature: An eIDAS user without a request lands on the list and opens a creation form without personal fields (ui) |
| SIMPL-21608/AC4 | ui_access_and_entry.feature: An applicant with requests lands on the paginated list of their requests (ui) |
| SIMPL-21608/AC7 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-22405/AC1 | requests_patch.feature: The NOTARY changes the timeframe and the other fields stay as they were<br>requests_patch.feature: The NOTARY sets only the credential id and the timeframe stays as it was<br>requests_patch.feature: The NOTARY sets all three fields at once<br>requests_patch.feature: The NOTARY may set the timeframe to the bound <value> |
| SIMPL-22405/AC2 | requests_patch.feature: The applicant sets the credential id of its own request |
| SIMPL-22405/AC3 | requests_patch.feature: The NOTARY sends an invalid value (<what>) and gets 400 with no change |
| SIMPL-22405/AC4 | regression.feature: REG-011 The NOTARY sends none of the supported fields: 400 and nothing changes<br>requests_patch.feature: The NOTARY sends a body without any supported field and gets 400 with no change |
| SIMPL-22405/AC5 | requests_patch.feature: The NOTARY uses an id that is not a UUID and gets 400 |
| SIMPL-22405/AC6 | requests_patch.feature: The applicant sends an invalid credential id (<what>) and gets 400 with no change |
| SIMPL-22405/AC7 | requests_patch.feature: The applicant sends a timeframe field (<body>) and gets 400 with no change |
| SIMPL-22405/AC8 | regression.feature: REG-011 The owner sends no supported field: 400<br>requests_patch.feature: The applicant sends a body without the credential id and gets 400 with no change |
| SIMPL-22405/AC9 | requests_patch.feature: The applicant uses an id that is not a UUID and gets 400 |
| SIMPL-22405/AC10 | requests_patch.feature: The applicant patches someone else's request and gets 404 with no change |
| SIMPL-22405/AC11 | requests_patch.feature: The applicant patches an unknown request and gets 404 |
| SIMPL-22405/AC12 | requests_patch.feature: The NOTARY uses an unknown request id and gets 404 |
| SIMPL-22405/AC13 | requests_patch.feature: A caller without a token gets 401 with no change |
| SIMPL-22405/AC14 | requests_patch.feature: <user>, without NOTARY or APPLICANT, gets 403 with no change |
| SIMPL-22408/AC1 | ui_credentials.feature: After a CSR upload an approved request shows an enabled "Download Credentials" button (ui) |
| SIMPL-22408/AC2 | ui_credentials.feature: The first click issues a credential, stores its id and downloads certificate.pem (ui) |
| SIMPL-22408/AC3 | ui_credentials.feature: With a linked credential the button stays enabled and downloads the same credential again (ui) |
| SIMPL-22408/AC4 | ui_credentials.feature: The first click issues a credential, stores its id and downloads certificate.pem (ui) |
| SIMPL-22408/AC5 | ui_credentials.feature: The "Download Credentials" button is not displayed when <case> (ui) |
| SIMPL-22408/AC6 | ui_credentials.feature: A failure of <step> shows an error and downloads no file (ui) |
| SIMPL-22676/AC1 | ui_access_and_entry.feature: A newly registered applicant lands on an empty request list with a create button (ui) |
| SIMPL-22676/AC2 | ui_access_and_entry.feature: An applicant with requests lands on the paginated list of their requests (ui) |
| SIMPL-22676/AC3 | ui_applicant_requests.feature: The eye icon in the Actions column opens the detail page (ui) |
| SIMPL-22676/AC4 | ui_access_and_entry.feature: The legacy additional-request route sends the applicant to the request list (ui) |
| SIMPL-22676/AC5 | ui_applicant_requests.feature: The detail page of a request that is <whose> shows a no-permission page (ui) |
| SIMPL-22676/AC6 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-22677/AC2 | requests_create.feature: The same organisation name in another case answers 409 and nothing is stored |
| SIMPL-22677/AC1 | requests_create.feature: An applicant with a request creates a second one with another organisation name |
| SIMPL-22684/AC9 | ui_applicant_requests.feature: The submit button stays disabled until every mandatory field holds a valid value (ui) |
| SIMPL-22684/AC1 | ui_access_and_entry.feature: The start page shows "Access the onboarding portal" whether eIDAS is <eidas> (ui) |
| SIMPL-22684/AC2 | ui_access_and_entry.feature: The portal button leads to the Keycloak login page with registration and external providers (ui) |
| SIMPL-22684/AC3 | ui_access_and_entry.feature: The Keycloak registration form asks for username, first name, last name, e-mail and password (ui) |
| SIMPL-22684/AC4 | ui_access_and_entry.feature: With terms and conditions enabled in the realm, registration requires accepting them (ui) |
| SIMPL-22684/AC5 | ui_access_and_entry.feature: A newly registered applicant lands on an empty request list with a create button (ui) |
| SIMPL-22684/AC6 | ui_access_and_entry.feature: A registered applicant who logs out and in again lands on the request list (ui) |
| SIMPL-22684/AC7 | ui_applicant_requests.feature: The creation form has labelled fields for organisation, contact e-mail and participant type only (ui) |
| SIMPL-22684/AC8 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-22686/AC1 | requests_create.feature: An applicant with no request creates one with the template id and gets 201 with the full request |
| SIMPL-22686/AC2 | requests_create.feature: A body without <what> answers 400 and nothing is stored (<user>) |
| SIMPL-22686/AC4 | requests_create.feature: A user with a role other than APPLICANT (<user>) gets 403 and nothing is stored |
| SIMPL-22686/AC5 | requests_create.feature: A caller without a token gets 401 and nothing is stored |
| SIMPL-22686/AC6 | not covered: A pending role request cannot be set up over HTTP. |
| SIMPL-22924/AC1 | requests_create.feature: An eIDAS applicant creates a request and the name and e-mail fields in the body are not used |
| SIMPL-22924/AC2 | requests_create.feature: A body without <what> answers 400 and nothing is stored (<user>) |
| SIMPL-22924/AC3 | requests_create.feature: An eIDAS applicant may use an organisation name that is not in the eIDAS identity |
| SIMPL-23296/AC1 | requests_read_list.feature: An applicant logged in with Keycloak reads its basic user data<br>requests_read_list.feature: An applicant logged in with eIDAS reads its basic user data with the eIDAS provider |
| SIMPL-23296/AC2 | requests_read_list.feature: Reading the user data without a token answers 401 |
| SIMPL-23296/AC3 | not covered: A 500 cannot be caused on purpose through the API. |
| SIMPL-23302/AC1 | ui_access_and_entry.feature: A newly registered applicant lands on an empty request list with a create button (ui)<br>ui_applicant_requests.feature: The creation form has labelled fields for organisation, contact e-mail and participant type only (ui) |
| SIMPL-23302/AC2 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-23304/AC1 | ui_access_and_entry.feature: The start page shows "Access the onboarding portal" whether eIDAS is <eidas> (ui) |
| SIMPL-23304/AC2 | ui_access_and_entry.feature: The legacy creation route sends a visitor without a session to the Keycloak login page (ui) |
| SIMPL-23304/AC3 | ui_access_and_entry.feature: The legacy creation route sends a logged in applicant <who> to the creation page (ui) |
| SIMPL-23304/AC4 | ui_access_and_entry.feature: The legacy creation route sends a logged in applicant <who> to the creation page (ui) |
| SIMPL-23307/AC1 | requests_create.feature: An applicant with no request creates one with the template id and gets 201 with the full request<br>requests_create.feature: The participant type is ignored when a template id is given |
| SIMPL-23307/AC2 | requests_create.feature: An unknown template id answers 400 and nothing is stored |
| SIMPL-24176/AC1 | templates_procedure.feature: Removing a document template that a validation rule uses answers 422 |
| SIMPL-24262/AC1 | ui_rules.feature: A rule used by an existing request is deleted after confirmation (ui) |
| SIMPL-24263/AC1 | templates_validation_rules.feature: A rule that a request has run is deleted for good and the request keeps its snapshot |
| SIMPL-24263/AC2 | regression.feature: REG-001 A bulk PUT that leaves out a used rule deletes it, the request keeps its snapshot<br>templates_validation_rules.feature: Replacing the rule list without a rule that a request has run deletes it and keeps the snapshot |
| SIMPL-24267/AC1 | requests_read_list.feature: The applicant filters its own requests by a part of the organisation name, ignoring case |
| SIMPL-24267/AC2 | requests_read_list.feature: The NOTARY filters all requests by a part of the organisation name, ignoring case |
| SIMPL-24268/AC1 | ui_notary_requests.feature: The request table has the columns Status, Requester Email, Participant Type, Request Date and Organisation name (ui)<br>ui_notary_requests.feature: The organisation filter matches part of the name, ignoring case (ui) |
| SIMPL-24268/AC2 | ui_notary_requests.feature: Clicking a row opens the detail page with e-mails, type, date, status and organisation (ui) |
| SIMPL-24269/AC2 | lifecycle_mail_and_jobs.feature: The retention job deletes the applicant account when no other request is left (wip) |
| SIMPL-24269/AC1 | lifecycle_mail_and_jobs.feature: The retention job keeps the applicant account while the applicant has another request (wip) |
| SIMPL-24271/AC1 | ui_applicant_requests.feature: The creation page does not prefill the organisation name and does not call GET /user/onboardingData (ui) |
| SIMPL-24286/AC1 | ui_applicant_requests.feature: Without any template the creation page shows a message and no form (ui) |
| SIMPL-24286/AC2 | ui_applicant_requests.feature: The participant type list holds only the types that have a template (ui) |
| SIMPL-24286/AC3 | ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| SIMPL-24290/AC1 | requests_create.feature: An applicant reads the list of onboarding procedure templates |
| SIMPL-31016/AC1 | ui_notary_requests.feature: Clicking a row opens the detail page with e-mails, type, date, status and organisation (ui) |
| SIMPL-31018/AC1 | ui_applicant_requests.feature: The "Delete" button is <state> for a request in <status> (ui) |
| SIMPL-31018/AC2 | ui_applicant_requests.feature: The "Delete" button is <state> for a request in <status> (ui) |
| SIMPL-31018/AC3 | ui_applicant_requests.feature: The applicant confirms the deletion and returns to the list without the request (ui) |
| SIMPL-31018/AC4 | ui_applicant_requests.feature: The applicant confirms the deletion and returns to the list without the request (ui) |
| SIMPL-31018/AC5 | ui_applicant_requests.feature: Cancelling the deletion keeps the request and the detail page (ui) |
| SIMPL-31019/AC1 | ui_notary_requests.feature: The NOTARY "Delete" button is <state> for a request in <status> (ui) |
| SIMPL-31019/AC2 | ui_notary_requests.feature: The NOTARY "Delete" button is <state> for a request in <status> (ui) |
| SIMPL-31019/AC3 | ui_notary_requests.feature: Deleting a rejected request shows its message and returns to the list after success (ui) |
| SIMPL-31019/AC4 | ui_notary_requests.feature: Deleting an approved request warns that the participant keeps operating (ui) |
| SIMPL-31019/AC5 | ui_notary_requests.feature: Deleting a rejected request shows its message and returns to the list after success (ui)<br>ui_notary_requests.feature: Deleting an approved request warns that the participant keeps operating (ui) |
| SIMPL-31019/AC6 | ui_notary_requests.feature: Cancelling the deletion keeps the request and the NOTARY detail page (ui) |
| SIMPL-31308/AC1 | ui_applicant_requests.feature: The creation form has labelled fields for organisation, contact e-mail and participant type only (ui) |
| SIMPL-31308/AC2 | ui_applicant_requests.feature: The submit button stays disabled until every mandatory field holds a valid value (ui) |
| SIMPL-31459/AC1 | requests_create.feature: The contact e-mail is stored and returned |
| SIMPL-31459/AC2 | requests_create.feature: A body without a contact e-mail answers 400 and nothing is stored |
| SIMPL-31459/AC3 | requests_create.feature: An invalid contact e-mail "<email>" answers 400 and nothing is stored |
| SIMPL-31472/AC1 | requests_create.feature: The contact e-mail is stored and returned<br>requests_read_list.feature: <user> reads the contact e-mail of a request |
| SIMPL-31473/AC1 | requests_read_list.feature: The NOTARY lists the requests of every applicant, with the contact e-mail<br>requests_read_list.feature: The applicant lists only its own requests, with the contact e-mail |
| SIMPL-31476/AC1 | ui_applicant_requests.feature: The detail page of a request in progress shows type, status, dates, documents and contact e-mail (ui) |
| SIMPL-31514/AC1 | requests_delete.feature: The NOTARY deletes an approved request and the participant stays in the Identity Provider<br>requests_delete.feature: Deleting a request also removes its documents and comments, so the organisation name is free again |
| SIMPL-31514/AC2 | requests_delete.feature: The NOTARY deletes a rejected request |
| SIMPL-31514/AC3 | requests_delete.feature: The NOTARY cannot delete a request in status <status> |
| SIMPL-31514/AC4 | requests_delete.feature: The NOTARY deletes an unknown request and gets 404 |
| SIMPL-31514/AC5 | requests_delete.feature: <user>, without the NOTARY role, cannot delete an approved request |
| SIMPL-31514/AC6 | requests_delete.feature: A caller without a token cannot delete a request |
| SIMPL-31515/AC1 | requests_delete.feature: The applicant deletes its own request in status <status><br>requests_delete.feature: The applicant deletes a request with an uploaded document and a comment |
| SIMPL-31515/AC2 | requests_delete.feature: The applicant cannot delete its own request in status <status> |
| SIMPL-31515/AC3 | requests_delete.feature: The applicant cannot delete its own request in status <status> |
| SIMPL-31515/AC4 | requests_delete.feature: The applicant cannot delete someone else's request and gets 404 |
| SIMPL-31515/AC5 | requests_delete.feature: The applicant deletes an unknown request and gets 404 |
| SIMPL-31515/AC6 | requests_delete.feature: A user without the APPLICANT role cannot delete an open request |
| SIMPL-31515/AC7 | requests_delete.feature: A caller without a token cannot delete a request |
| SIMPL-31516/AC1 | requests_business_log.feature: The NOTARY deletes an approved request and onboarding_request_deleted names the participant |
| SIMPL-31516/AC2 | requests_business_log.feature: The applicant deletes its request and onboarding_request_deleted is written |
| SIMPL-31516/AC3 | requests_business_log.feature: Deleting the applicant account writes applicant_account_deleted and a line per deleted request |
| SIMPL-31516/AC4 | requests_business_log.feature: Deleting the applicant account writes applicant_account_deleted and a line per deleted request |
| SIMPL-32181/AC1 | requests_business_log.feature: Creating a request writes onboarding_request_created with the actor USER |
| SIMPL-32181/AC2 | requests_business_log.feature: A status change by a person writes onboarding_request_status_change with the actor USER |
| SIMPL-32181/AC3 | requests_business_log.feature: A status change by the evaluation engine writes onboarding_request_status_change with the actor SYSTEM |

## Decisions

| Decision | Status | Scenarios, or why none |
|---|---|---|
| D1 | settled | A rule for reading the sources. It shapes every scenario (paths follow the OpenAPI) but has no behaviour of its own. |
| D2 | confirmed | scenarios: 7, for example: ui_access_and_entry.feature: An applicant with an account logs in and lands on the request list (ui)<br>ui_access_and_entry.feature: A newly registered applicant lands on an empty request list with a create button (ui)<br>ui_access_and_entry.feature: A registered applicant who logs out and in again lands on the request list (ui) |
| D3 | settled | scenarios: 4, for example: ui_access_and_entry.feature: The portal button leads to the Keycloak login page with registration and external providers (ui)<br>ui_access_and_entry.feature: The Keycloak registration form asks for username, first name, last name, e-mail and password (ui)<br>ui_access_and_entry.feature: With terms and conditions enabled in the realm, registration requires accepting them (ui) |
| D4 | settled | scenarios: 11, for example: health_and_store_down.feature: With the store down, <method> <path> answers a server error problem that reveals no internals<br>health_and_store_down.feature: With the store down, creating a request answers a server error problem that reveals no internals<br>lifecycle_eidas.feature: An applicant who did not log in with eIDAS cannot fetch the eIDAS document |
| D5 | settled | scenarios: 38, for example: lifecycle_decisions.feature: Approving an unknown request answers 404<br>lifecycle_decisions.feature: Rejecting an unknown request answers 404<br>lifecycle_decisions.feature: <user> without the NOTARY role cannot request a revision (403, D5) |
| D6 | confirmed | scenarios: 19, for example: lifecycle_decisions.feature: Another applicant cannot set the credentialId of a request it does not own<br>lifecycle_decisions.feature: The applicant may not change the expiration timeframe<br>lifecycle_eidas.feature: An applicant cannot fetch into a request of another applicant |
| D7 | settled | scenarios: 27, for example: lifecycle_decisions.feature: The NOTARY approves a request in review<br>lifecycle_decisions.feature: Approving a request that is already <status> answers 400 and changes nothing<br>lifecycle_decisions.feature: The NOTARY rejects a request in review with a cause |
| D8 | settled | scenarios: 43, for example: lifecycle_decisions.feature: The approval passes the identity attributes the NOTARY chose to the Security Attributes Provider<br>lifecycle_eidas.feature: IS_PRESENT on an attribute the eIDAS document has: the rule is SUCCESS<br>lifecycle_eidas.feature: IS_PRESENT on an attribute the eIDAS document lacks: the rule is REJECTED |
| D9 | confirmed | scenarios: 12, for example: lifecycle_identity_and_documents.feature: A requested document that is still empty blocks the next submit<br>lifecycle_submit_evaluation.feature: Submitting a request without rules moves it to IN_REVIEW and answers 200 with the request<br>lifecycle_submit_evaluation.feature: Submitting without every mandatory document answers 400 "Missing mandatory documents" |
| D10 | confirmed | scenarios: 36, for example: lifecycle_eidas.feature: The applicant logged in with eIDAS fetches the eIDAS document into the request<br>lifecycle_eidas.feature: An applicant who did not log in with eIDAS cannot fetch the eIDAS document<br>lifecycle_eidas.feature: Fetching the eIDAS document outside IN_PROGRESS answers 409 |
| D11 | confirmed | scenarios: 14, for example: lifecycle_identity_and_documents.feature: Requesting an additional document with an unknown MIME type id answers 400<br>requests_documents.feature: The applicant uploads a PDF to a document slot of its request<br>requests_documents.feature: The applicant uploads the same document again |
| D12 | settled | scenarios: 22, for example: lifecycle_decisions.feature: The NOTARY changes the expiration timeframe of a request in <status><br>lifecycle_decisions.feature: An expiration timeframe outside 0 to 1000 HOUR, DAY or YEAR answers 400 (<case>)<br>lifecycle_decisions.feature: The applicant may not change the expiration timeframe |
| D13 | confirmed | scenarios: 25, for example: lifecycle_mail_and_jobs.feature: A REJECTED request older than the retention period is deleted with its documents and comments (wip)<br>lifecycle_mail_and_jobs.feature: The retention job keeps the applicant account while the applicant has another request (wip)<br>lifecycle_mail_and_jobs.feature: The retention job deletes the applicant account when no other request is left (wip) |
| D14 | settled | scenarios: 17, for example: health_and_store_down.feature: With the store down, creating a request answers a server error problem that reveals no internals<br>regression_ui.feature: REG-012 A failure loading the templates halts the creation (ui)<br>requests_create.feature: An applicant with no request creates one with the template id and gets 201 with the full request |
| D15 | confirmed | scenarios: 3, for example: requests_create.feature: An applicant with a request creates a second one with another organisation name<br>requests_create.feature: The same organisation name in another case answers 409 and nothing is stored<br>requests_create.feature: Two applicants may use the same organisation name |
| D16 | dropped | Dropped (Barry, 8 Dec, O42): no page or array limits to test. |
| D17 | settled | scenarios: 30, for example: lifecycle_decisions.feature: The NOTARY approves a request in review<br>lifecycle_decisions.feature: The approval passes the identity attributes the NOTARY chose to the Security Attributes Provider<br>lifecycle_decisions.feature: Approval with an empty set of identity attributes creates the participant and skips the assignment |
| D18 | settled | scenarios: 13, for example: lifecycle_decisions.feature: <user> stores a valid credentialId on a request in <status><br>lifecycle_decisions.feature: A credentialId that is not base58btc of exactly 48 bytes answers 400 (<case>)<br>lifecycle_decisions.feature: Another applicant cannot set the credentialId of a request it does not own |
| D19 | confirmed | Monetisation is out of scope, so there is nothing to test. |
| D20 | settled | scenarios: 9, for example: lifecycle_mail_and_jobs.feature: A request submitted without rules reaches IN_REVIEW: every NOTARY gets the review mail<br>lifecycle_mail_and_jobs.feature: A request reaches IN_REVIEW after the rule evaluation: every NOTARY gets the review mail<br>lifecycle_mail_and_jobs.feature: A request returned for correction does not send the review mail to the NOTARY |
| D21 | settled | scenarios: 35, for example: regression.feature: REG-004 Changing the type of an existing document template answers 400 (D21)<br>regression_ui.feature: REG-005 SIMPL-8887 AC1 The Document Name field of a new document template is mandatory (ui)<br>regression_ui.feature: REG-012 A failure loading the templates halts the creation (ui) |
| D22 | confirmed | scenarios: 8, for example: lifecycle_submit_evaluation.feature: Submitting a request with a content rule moves it to EVALUATING, then to IN_REVIEW<br>lifecycle_submit_evaluation.feature: The validator answers <code>: the execution is FAULT and the request goes to IN_REVIEW<br>lifecycle_submit_evaluation.feature: The validator answers 400 without errors: the execution is FAULT, not REJECTED |
| D23 | dropped | scenarios: 2, for example: lifecycle_decisions.feature: The Identity Provider is unreachable: approval answers 503 and the request stays in review<br>lifecycle_decisions.feature: The Security Attributes Provider is unreachable: approval answers 503, nothing is committed, no compensation |
| D24 | settled | scenarios: 36, for example: lifecycle_eidas.feature: IS_PRESENT on an attribute the eIDAS document has: the rule is SUCCESS<br>lifecycle_eidas.feature: IS_PRESENT on an attribute the eIDAS document lacks: the rule is REJECTED<br>lifecycle_eidas.feature: CONTAINS with a part of the attribute's value: the rule is SUCCESS |
| D25 | confirmed | scenarios: 7, for example: regression_ui.feature: REG-003 SIMPL-4655 AC4 The NOTARY's comment is shown with a timestamp and the username (ui)<br>regression_ui.feature: REG-003 SIMPL-4690 AC4 The applicant's comment is shown with a timestamp and the username (ui)<br>requests_comments.feature: A comment is stored as plain text, as sent |
| D26 | settled | scenarios: 50, for example: lifecycle_decisions.feature: <user> without the NOTARY role cannot approve<br>lifecycle_decisions.feature: <user> without the NOTARY role cannot reject<br>lifecycle_decisions.feature: <user> without the NOTARY role cannot request a revision (403, D5) |
| D27 | settled | scenarios: 10, for example: regression_ui.feature: REG-006 The NOTARY request list has no WCAG 2.1 AA violations (ui)<br>regression_ui.feature: REG-006 The page "<page>" has no WCAG 2.1 AA violations (ui)<br>regression_ui.feature: REG-007 The template manager's onboarding procedure template page meets WCAG 2.1 AA (ui) |
| D28 | settled | scenarios: 23, for example: lifecycle_decisions.feature: The NOTARY approves a request in review<br>lifecycle_mail_and_jobs.feature: A request submitted without rules reaches IN_REVIEW: every NOTARY gets the review mail<br>lifecycle_mail_and_jobs.feature: The NOTARY approves: the applicant gets a mail with the organisation and the new status |
| D29 | settled | scenarios: 14, for example: lifecycle_decisions.feature: The NOTARY approves a request in review<br>lifecycle_decisions.feature: The NOTARY rejects a request in review with a cause<br>lifecycle_decisions.feature: The NOTARY requests a revision: the same request goes back to IN_PROGRESS |
| D30 | settled | scenarios: 6, for example: health_and_store_down.feature: The main backend reports overall health UP<br>health_and_store_down.feature: The store-down backend reports overall health DOWN<br>health_and_store_down.feature: With the store down, <method> <path> answers a server error problem that reveals no internals |
| D31 | dropped | Dropped: unknown properties in a body are not checked. |
| D32 | settled | Name formats are covered through the criteria that create names; no extra behaviour is fixed. |
| D33 | settled | scenarios: 6, for example: reference_data.feature: The participant types are the four fixed values, each with an id and a label<br>reference_data.feature: The management side sees the same participant types<br>security_and_errors.feature: The participant types are public through the gateway |
| D34 | settled | scenarios: 15, for example: regression_ui.feature: REG-006 The NOTARY request list has no WCAG 2.1 AA violations (ui)<br>requests_read_list.feature: The applicant filters its own requests by a part of the organisation name, ignoring case<br>requests_read_list.feature: The NOTARY filters all requests by a part of the organisation name, ignoring case |
| D35 | settled | scenarios: 4, for example: ui_applicant_requests.feature: The detail page of a request in progress shows type, status, dates, documents and contact e-mail (ui)<br>ui_applicant_requests.feature: An approved request shows "Approved" and the decision time, not the approver (ui)<br>ui_applicant_requests.feature: A rejected request shows "Rejected", the rejection cause and the decision time (ui) |
| D36 | settled | scenarios: 9, for example: reference_data.feature: The template manager sets a status label and the status list shows it<br>reference_data.feature: <user> may not set a status label<br>reference_data.feature: Setting the label of an unknown status answers 404 |
| D52 | settled | scenarios: 5, for example: templates_validation_rules.feature: A rule that a request has run is deleted for good and the request keeps its snapshot<br>templates_validation_rules.feature: Replacing the rule list without a rule that a request has run deletes it and keeps the snapshot<br>templates_validation_rules.feature: Replacing the rule list keeps the rules sent, creates the new ones and deletes the rest |
| D53 | settled | scenarios: 2, for example: lifecycle_eidas.feature: <user> reads the eIDAS attributes before any fetch: an empty list (D53)<br>lifecycle_eidas.feature: <user> reading eIDAS attributes of a document that is not EIDAS gets 400 |
| D54 | settled | scenarios: 1, for example: requests_documents.feature: An upload to a slot id that the request does not have answers 400 |
| D55 | dropped | Dropped: the store-down check follows D30 (health DOWN) and only asks for a 5xx problem without internals. |
| D56 | settled | Metric names and formats are not fixed beyond D29 and D30; no metrics path is built (D30). |
| D57 | settled | scenarios: 12, for example: requests_create.feature: The applicant reads the application instructions of the template on the request<br>requests_create.feature: Without instructions on the template the request has no application instructions<br>templates_procedure.feature: A template is created with application instructions |
| D58 | settled | scenarios: 1, for example: requests_business_log.feature: Deleting the applicant account writes applicant_account_deleted and a line per deleted request |
| D59 | dropped | Dropped: no check on applicant username and password in the create body. |
| D60 | dropped | Dropped: https to the validation stub is not tested. |
| D61 | dropped | Dropped: no concurrency tests. |
| D62 | settled | scenarios: 3, for example: reference_data.feature: An applicant logged in with eIDAS reads the onboarding data with first and last name<br>security_and_errors.feature: An Accept header the API cannot satisfy answers 406<br>security_and_errors.feature: A method the contract does not declare for a path answers 405 with an Allow header |
| D63 | settled | scenarios: 3, for example: templates_mime_types.feature: The manager creates a MIME type and gets 201 with its details<br>templates_mime_types.feature: Creating a MIME type with a value that already exists answers 409<br>templates_mime_types.feature: Updating a MIME type to the value of another one answers 409 |
| D64 | settled | scenarios: 2, for example: requests_read_list.feature: A page past the last one answers 200 with an empty list and the real totals<br>ui_notary_requests.feature: Paging through the list keeps the chosen sort order (ui) |
| D65 | settled | A rule for the spec factory: the suite uses the published OpenAPI copies in fixtures/contracts/. |
| D66 | settled | scenarios: 3, for example: ui_access_and_entry.feature: A visitor sees a short text on onboarding on the public start page (ui)<br>ui_access_and_entry.feature: The start page shows "Access the onboarding portal" whether eIDAS is <eidas> (ui)<br>ui_access_and_entry.feature: The portal button leads to the Keycloak login page with registration and external providers (ui) |
| D67 | settled | scenarios: 6, for example: regression_ui.feature: REG-006 The applicant's request detail has no WCAG 2.1 AA violations (ui)<br>ui_access_and_entry.feature: An applicant with an account logs in and lands on the request list (ui)<br>ui_access_and_entry.feature: A newly registered applicant lands on an empty request list with a create button (ui) |
| D68 | settled | scenarios: 16, for example: templates_eidas.feature: With eIDAS off the catalogue answers 403 'eIDAS Login feature disabled'<br>templates_eidas.feature: With eIDAS off an eIDAS rule is refused with 403 and not stored<br>templates_eidas.feature: With eIDAS off an update of an eIDAS rule is refused with 403 and nothing changes |
| D69 | dropped | Dropped: no eIDAS document signature check. |
| D70 | dropped | Dropped: no compensation or idempotency of the approval; D17 keeps one transaction without compensation. |
| D71 | dropped | Dropped: no mail outbox. |
| D72 | dropped | Dropped: Keycloak rights of the service account are not tested. |
| D73 | dropped | Dropped: template identity attribute codes are not checked, so SIMPL-7928/AC3 stays uncovered. |
| D74 | settled | scenarios: 1, for example: ui_applicant_requests.feature: Submitting the creation form creates the request by template id and opens its detail page (ui) |
| D75 | confirmed | scenarios: 5, for example: regression_ui.feature: REG-013 While the request is in review the applicant is told the upload comes after the review (ui)<br>ui_applicant_requests.feature: After a revision the applicant sees the requested document with its MIME type and can upload it (ui)<br>ui_applicant_requests.feature: While the request is in review the applicant is told the requested document can be uploaded after the review (ui) |
| D76 | dropped | Dropped with the load test. |
| D77 | settled | scenarios: 7, for example: requests_comments.feature: The applicant adds a comment to its request in progress<br>requests_comments.feature: The NOTARY adds a comment to a request in review<br>requests_comments.feature: Comments are listed newest first |
| D78 | confirmed | scenarios: 10, for example: ui_credentials.feature: An approved request without a credential shows an enabled CSR upload (ui)<br>ui_credentials.feature: A request in <status> shows no CSR block (ui)<br>ui_credentials.feature: A valid CSR is sent to the Identity Provider and a success message is shown (ui) |
| E1 | settled | Environment choice (Keycloak). Used by the harness to fetch tokens; no behaviour of the component. |
| E2 | confirmed | scenarios: 31, for example: lifecycle_decisions.feature: <user> without the NOTARY role cannot approve<br>lifecycle_decisions.feature: <user> without the NOTARY role cannot reject<br>lifecycle_decisions.feature: <user> without the NOTARY role cannot request a revision (403, D5) |
| E3 | settled | Environment choice (PostgreSQL). Seen only through the store-down scenarios. |
| E4 | settled | No broker: nothing to observe. |
| E5 | settled | Ports and base paths: set through the environment variables of the harness. |
| E6 | settled | Stubs and test controls: the harness uses them; no behaviour of the component. |
| E7 | settled | Reuse choices inside the build: not visible over HTTP. |

## Quality targets (NFR-13)

| Target | Status | Load test |
|---|---|---|
| Q1 | dropped | none: Dropped (Barry, 8 Dec, O42). |
| Q2 | dropped | none: Dropped (Barry, 8 Dec, O42). |
| Q3 | dropped | none: Dropped (Barry, 8 Dec, O42). The 10 MiB document limit is still tested through D11 (413). |
| Q4 | dropped | none: Dropped (Barry, 8 Dec, O42). |
| Q5 | dropped | none: Dropped (Barry, 8 Dec, O42). |
| Q6 | dropped | none: Dropped (Barry, 8 Dec, O42). Code coverage and mutation scores are not black-box. |
| Q7 | dropped | none: Dropped (Barry, 8 Dec, O42). |
| Q8 | dropped | none: Dropped (Barry, 8 Dec, O42). Trace ids in logs are still tested through D30. |

## Scenario counts

| Feature file | Scenarios (outlines count once) |
|---|---|
| health_and_store_down.feature | 4 |
| lifecycle_decisions.feature | 29 |
| lifecycle_eidas.feature | 19 |
| lifecycle_identity_and_documents.feature | 11 |
| lifecycle_mail_and_jobs.feature | 15 |
| lifecycle_submit_evaluation.feature | 27 |
| reference_data.feature | 12 |
| regression.feature | 7 |
| regression_ui.feature | 16 |
| requests_business_log.feature | 6 |
| requests_comments.feature | 11 |
| requests_create.feature | 20 |
| requests_delete.feature | 13 |
| requests_documents.feature | 21 |
| requests_patch.feature | 18 |
| requests_read_list.feature | 17 |
| security_and_errors.feature | 25 |
| templates_eidas.feature | 9 |
| templates_mime_types.feature | 17 |
| templates_procedure.feature | 47 |
| templates_validation_rules.feature | 30 |
| ui_access_and_entry.feature | 20 |
| ui_applicant_requests.feature | 33 |
| ui_credentials.feature | 10 |
| ui_notary_requests.feature | 38 |
| ui_rules.feature | 19 |
| ui_templates.feature | 18 |
| total | 512 |

## UI automation (step 60)

Browser steps: Playwright for Python, Chromium, headless. `./run.sh ui` runs `@ui`, not `@wip`, not `@manual`,
and writes behave JSON to `reports/ui.json`. Every scenario opens a new browser context with no stored session,
cookies or storage (`lib/onb/ui.py`). Elements are found by roles and the visible texts, labels and column names
of the criteria and decisions. The only routes used are the ones the specs name (list in `lib/onb/ui.py`).
Every check waits for its expected text with a timeout (UI_WAIT_SECONDS, default 15), never a single read.
Failure evidence (screenshot and accessibility tree) goes to `reports/ui-failures/`.

### Result of the last run (10 Dec 2026)

194 runnable UI scenarios: 179 passed, 15 failed. All 15 failures are differences between the build and the
specs or decisions, or a contradiction in the specs. No test-writer bug is left.

### Accessibility (`@a11y`, axe, tags wcag2a, wcag2aa, wcag21a, wcag21aa)

Nine checks, one per main page: public start page, applicant request list, request creation page, applicant
request detail, NOTARY request list, NOTARY request detail, onboarding procedure template page (twice, REG-006
and REG-007), validation rules tab. All pass with zero violations. Per-page results are in `reports/a11y/`.

### Failures: build differs from the specs or decisions (scenarios kept as they are)

| Scenario | Criteria, decisions | What the build does |
|---|---|---|
| ui_access_and_entry.feature:33 | SIMPL-246/AC1, SIMPL-255/AC1, SIMPL-22684/AC2 | The Keycloak login page of realm onboarding has no eIDAS login link (no eIDAS identity provider in the realm). |
| ui_access_and_entry.feature:90, :120 (manager1 row) | SIMPL-271/AC2, AC3, SIMPL-246/AC3, D27 | A T2IAA_M user without NOTARY who opens the request administration list is sent to the template pages; no "Access denied". other1 does get it. |
| ui_applicant_requests.feature:59 | SIMPL-24286/AC3, D14 | The creation call sends participantType.id as well as the template id. D14 says one or the other. |
| ui_applicant_requests.feature:236 | SIMPL-4650/AC4, AC5 | After an upload the document shows the file name but no upload date. |
| ui_applicant_requests.feature:245 | SIMPL-4650/AC6 | A failed upload shows the server's error detail, not "Error uploading file, try again". |
| ui_applicant_requests.feature:295, :308, :353 (Retrieve row) | SIMPL-20243/AC1 to AC4, AC6, D24, E1 | No "Retrieve My eIDAS Data" button for eidas1; the page shows the non-eIDAS note. Cause: tokens of the UI client (frontend-cli) carry no `idp` claim for eidas1 (checked with a password grant); only the tests' client onboarding-tests carries idp=eidas. The realm setup maps the claim for one client only. |
| ui_notary_requests.feature:184 | SIMPL-8228/AC7, D17 | Approving with an attribute the Security Attributes Provider no longer lists shows the plain approve dialog, no warning naming it. |
| ui_rules.feature:121 | SIMPL-8500/AC3, AC4 | Child rules are always editable inline; there is no edit icon per child and no rule menu to highlight. |
| ui_rules.feature:211 | SIMPL-20250/AC4 | "Applicable To" (Natural Person, Legal Person) is not marked required (no required attribute, no aria-required, no asterisk). |
| ui_templates.feature:59 | SIMPL-8887/AC1 | A new document without a name shows "Document Name is required." but "Save Changes" stays enabled. |

### Failures: contradiction in the specs (question for the owners)

| Scenario | Criteria, decisions | Contradiction |
|---|---|---|
| ui_credentials.feature:100, :114 | SIMPL-22408/AC2 to AC4, D18, D78 | D18: credentialId is base58btc, no multibase prefix, exactly 48 bytes. The Identity Provider contract: credentialId maxLength 64, example with the multibase prefix "z" (46 bytes). A SHA-384 id cannot meet both. The suite's IdP stub answers the contract's example; the build refuses it by D18 ("credentialId must be a base58btc string of a 48-byte value"), so no credential is linked and the second click issues a new one. Question: which rule wins, D18 or the IdP contract? |

### `@manual`

| Scenario | Criterion | Why, and the missing decision |
|---|---|---|
| ui_rules.feature:165 | SIMPL-8500/AC10 | The maximum nesting level of composite rules is a UI setting that no decision gives, and the API has no depth limit (D8). Question: what is the maximum nesting level, and how is it configured? |

### Test-writer fixes in this step

- Sorting by "Last update date" (SIMPL-275): D34 names that column "Last change date". The sort and column
  steps accept the D34 name for the spec's name.
- The NOTARY's request-document dialog (SIMPL-13256/AC2, AC3): the steps required the word "revision"; they now
  also accept the example text the criterion gives ('Make sure to click the "Request review" button to allow
  the applicant to upload this document.'), which the build shows.
- `the request "R1" field "credentialId" is present` raised an error instead of failing; it now polls up to 10 s
  and fails as an assertion that names the field.
- An earlier pass of this step corrected set-up data in three docstrings (step texts unchanged).
