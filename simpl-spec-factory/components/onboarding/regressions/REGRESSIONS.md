# Regressions: Onboarding

Every bug found once stays a test. The code is generated again each run, so an old bug can come back. Two faults of this kind already came back in Onboarding: the missing accessible names found by axe in run 1 (three pages) came back in run 2 (two other pages), and the broken tab markup of the template pages failed axe in run 2 (`aria-required-children`) and again in run 3 (`aria-valid-attr-value`). A bug goes in here when a run, the real stack or a person finds it, before the next run is prepared. Each row has at least one scenario in `features/`, tagged `@regression` and its `@REG-nnn`. A regression is never deleted; it is retired only by a decision that changes the behaviour, named in the last column.

This first list was built on 9 Dec 2026 from the build bugs of runs 1, 2 and 3. It was checked against the decisions as reviewed against upstream on 8 Dec 2026 (rule: replicate upstream, no new features). Bugs whose right behaviour rests on a dropped or changed decision are not in the table. They are listed under "Not taken".

The test writer (step 40) takes every scenario into the suite. The code writer (step 50) gets this register only, never the scenarios. Step 70a reports the regression scenarios on their own line, and names any REG id that failed (a bug that came back).

A scenario in `features/` is copied from the run's suite. Where a tag names a decision that is now dropped, the tag is removed and a comment line says so. Where two scenarios of one REG come from features with different Backgrounds, the missing Given steps are written into the scenario.

| Id | Found in | What went wrong | Right behaviour | Criteria and decisions | Retired by |
|---|---|---|---|---|---|
| REG-001 | Run 1 suite (2 scenarios); 2 Dec 2026 | A bulk PUT of validation rules kept the rules the body left out. | A bulk PUT replaces the whole rule list. A rule the body leaves out is deleted, also when a request used it. The request keeps its snapshot. | SIMPL-24263/AC2, D8, D52 | |
| REG-002 | Run 1 suite (1 scenario); 2 Dec 2026 | The trace id of the `traceparent` header did not reach the business log line. | The business log line of a call carries the trace id of the call (W3C `traceparent`). | D30, D29, BLG-trace-w3c | |
| REG-003 | Run 2 suite (3 scenarios); 3 to 4 Dec 2026 | The author of a comment was the full name ("Ann Applicant", "Nora Notary") in the API and in the UI. | The author is the `preferred_username` of the token (for example `applicant1`), in the API field and in the UI. | SIMPL-5152/AC6, SIMPL-4655/AC4, SIMPL-4690/AC4, D77 | |
| REG-004 | Run 2 suite (1 scenario); 3 to 4 Dec 2026 | A PUT that changed the type of an existing document template from UPLOAD to EIDAS answered 200. | The type of an existing document template cannot change: 400, and the stored type stays. | SIMPL-20532/AC5, D21 | |
| REG-005 | Run 2 suite (1 scenario); 3 to 4 Dec 2026 | The Document Name field of a new document template was not marked mandatory (no marker, no `required`, no message). | The Document Name field is marked mandatory. | SIMPL-8887/AC1, D21 | |
| REG-006 | Run 1 suite (3 pages), run 2 suite (2 pages); 2 to 4 Dec 2026 | axe `label` and `select-name` (critical): inputs and selects without an accessible name. Run 1: NOTARY request detail, template page, validation rules page. Run 2: the file inputs of the applicant request detail, the page size select of the NOTARY request list. | Every input and select has an accessible name. | NFR-10, D27, D67, D10, D34 | |
| REG-007 | Run 2 and run 3 suites (1 scenario, run 3 version); 4 Dec 2026 | axe on the template page tabs: run 2 `aria-required-children` (the `tablist` held buttons without role `tab`), run 3 `aria-valid-attr-value` on the Documents tab. | The tabs of the template pages are valid ARIA: `tablist`, `tab` and `tabpanel` with valid attribute values. | NFR-10, D27, D21 | |
| REG-008 | Run 1 suite (2 scenarios); 2 Dec 2026 | "Retry Failed Rules" was shown on a request without a FAULT execution. | The button is shown only when at least one rule execution is FAULT. It is not shown when all rules ended in SUCCESS, or when there are no rules. | SIMPL-8226/AC2, AC3, D8 | |
| REG-009 | Run 3 suite (1 scenario); 4 Dec 2026 | After "Retry Failed Rules" the page showed "Loading..." for more than 20 seconds and the status did not change to Evaluating. | The retry sends the request back to EVALUATING and shows the failed rules as running. | SIMPL-8226/AC1, D7, D8 | |
| REG-010 | Run 1 suite (1 scenario); 2 Dec 2026 | A logged-in user without the NOTARY or T2IAA_M role got no "Access denied" page. | A user with neither role sees an "Access denied" page. | SIMPL-271/AC3, D27 | |
| REG-011 | Run 3 suite (2 scenarios, one with 3 rows); 4 Dec 2026 | A PATCH of a request with a body that holds none of the supported fields answered 200. | A body with none of the supported fields answers 400 and nothing changes. | SIMPL-22405/AC4, AC8, D12, D18 | |
| REG-012 | Run 3 suite (1 scenario); 4 Dec 2026 | When loading the templates failed, the creation page showed the error but also kept the Submit button. | A failure loading the templates halts the creation: an error message, no form, no creation. | SIMPL-24286, D14, D21 | |
| REG-013 | Run 3 suite (1 scenario); 4 Dec 2026 | While a request with a requested document was in review, the applicant page showed only the badge, not the message about the upload. | The page shows a message that the upload is possible only after the review has completed, and the upload controls are disabled. | SIMPL-13257/AC1, D10, D75 | |
| REG-014 | Run 3 suite (1 scenario); 4 Dec 2026 | Deleting a document template used by a rule: the trash icon removed the form, Save answered 200, the document stayed and no message was shown. | The template page says that the document cannot be deleted because it is linked to validation rules, and the document stays. | SIMPL-18911/AC1, D21, D5 | |
| REG-015 | Run 3 suite (1 scenario); 4 Dec 2026 | The eIDAS document form showed the type "eIDAS", not the UI label "eIDAS document". | The form is prefilled with the name, the description, Mandatory off and the read-only type "eIDAS document". | SIMPL-20516/AC2, D24 | |
| REG-016 | Run 3 suite (1 scenario); 4 Dec 2026 | Attributes selected and saved on a template were stored (the PUT worked), but the read-only view said that no attributes were linked. | The read-only identity attribute list shows the saved attributes. | SIMPL-8227/AC4, D17 | |

## Not taken

Bugs that the run reports class as build bugs, but that do not become regressions. The reason is a decision that is dropped or changed since the run.

| Run and bug | Why not |
|---|---|
| Run 1: POST of a template with an unknown identity attribute code answered 201 | D73 is dropped. Codes are not checked at template writes; approval checks them (D17). |
| Run 1: an upload with a free-text `mimeType` answered 200 | D31 is dropped (unknown body properties are ignored), and D11 says the upload body carries no mime type. The old expectation of 400 no longer holds. |
| Run 1: "Creating a request logs onboarding_request_created with the D29 fields" (no `traceId`) | The scenario is tagged Q8 (dropped), and D29 changed on 8 Dec to the field set of SIMPL-32181 and SIMPL-31516. The trace id part is kept as REG-002. |
| Run 1: the Allow header lists undeclared methods (fuzz finding) | D62 is settled as Spring defaults for 405. A fuzz finding, not a suite scenario. |
| Run 1: the UI groups reported as "build differs" or "not built" (rule editor, confirmation prompts, tabs per participant type, start page, landing route, creation form, request list, upload screen and others) | Reported per group, not as individual build bugs. Several rest on decisions changed on 8 Dec (D66, D67, D25 amended, D34). Run 2 had only 12 UI failures. Only the rows the report names "Build bug" are taken (REG-006, REG-008, REG-010). |
| Run 2: the API scenario "A client cannot set the author of a comment (D31)" | Tagged D31, which is dropped. Its author part is the same bug as REG-003. |
| Run 2: SIMPL-8228/AC7, no "no longer valid for this data space" warning at approval | D73 is dropped and D17 changed (steps and dependency errors as upstream, no catalogue check at writes). The warning has no source any more. |
| Run 2: fuzz finding, GET /mimeTypes with a very large `page` gives a misleading 400 | A fuzz finding, not a suite scenario. D16 (page and array limits) is dropped; D64 (pages past the last one) is unchanged. |
| Run 3: a rejection cause of spaces only answers 200 (`"   "` row) | The expectation came from the decided contract (D65), which on 8 Dec is cut back to the published OpenAPI plus a short list of story-backed corrections. D7 only asks for 1 to 255 characters, and three spaces are three characters. |
| Run 3: fuzz finding, POST /mimeTypes with a NUL byte in the description gave a 500 | A fuzz finding, not a suite scenario, and no decision covers control characters in text. See the note below. |

Note on the 500 for a NUL byte (run 3): it is a real server error, so it may deserve a scenario. It needs an owner answer first on whether control characters are allowed in text fields.
