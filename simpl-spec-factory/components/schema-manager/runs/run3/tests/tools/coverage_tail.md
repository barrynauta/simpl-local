
## Quality targets (Q decisions)

There are no Q decisions in `input/decisions/decisions.json`. So there is no load test and no `load/` folder. `./run.sh load` writes `reports/load.json` with status `skipped` and exits 0.

NFR-13 (performance targets need a measured baseline) is why nothing is invented here: without a Q decision there is no agreed number to check. The functional NFR tags that do have scenarios are NFR-04 (2 scenarios) and NFR-07 (1, `@wip`).

## Regression scenarios

`input/regressions/REGRESSIONS.md` has no entry ("No build bug yet") and `input/regressions/features/` has no feature file. No regression scenario is included.

The register's "Not taken" section mentions a rule "covered by the two `@D64 @pso-source` scenarios". D64 is not in the current decisions. That behaviour (a RESOURCE schema needs a resource type) is now D4 and is covered by schema_create.feature "A resource description schema without a resource type is rejected" (`@D4`).

## Assumptions

- A1. The default properties check (D19) needs a valid resource description schema. The specs give the five offering links and three default properties, but not every namespace. The fixtures use `http://w3id.org/gaia-x/validation#`, `http://w3id.org/gaia-x/simpl#`, `http://schema.org/` and Dublin Core terms. If the build uses other IRIs, put corrected fixtures in a folder and set `FIXTURES_DIR`.
- A2. Which namespaces the SDK treats as internal or external is not specified (D23). The semantic error scenarios (`localReferenceUnavailable`) carry `@needs_internal_vocabulary` and run only when `INTERNAL_VOCABULARY_BASE` gives the build's value; otherwise they are skipped with "environment not configured". The external warning scenarios always check 201 and the stored state, and check the code `externalReferenceSkipped` only when `EXTERNAL_VOCABULARY_BASE` is set. A run starts with a fixture precheck: if the build rejects `resource-valid.ttl`, the run stops with one clear message (A1).
- A3. Provider e-mails are read from Mailpit (`MAIL_API_URL`, port 8295), the mail sink named in `build.yaml`. If the build uses the Apprise stub of D41 instead, set `APPRISE_JOURNAL_URL` and the same steps read the stub journal.
- A4. SIMPL-19992/AC4 is read as the negative subscription rules (bad URL, empty or unknown events) and AC5 as delete of an unknown id (404).
- A6. Provider e-mail recipients are checked against the canned stubs: exactly data.provider@ and app.provider@, never consumer@ or disabled.provider@ (D25, D41). If the stack uses other stub data, set `PROVIDER_EMAILS` and `NON_PROVIDER_EMAILS`.
- A7. Version order (D31): the tests check only that versions 10 and 11 come before 2 to 9. Where version 1 sits depends on the form of the version subject URI (D15 path form or the glossary form with a query string), which is open.
- A5. D6 allows only three resource types, so scenarios cannot each own a resource type (D40). Scenarios that need a PUBLISHED schema first revoke every PUBLISHED schema of their scope. D53 allows this. These scenarios carry `@serial` and must not run in parallel.

## Questions

- Q1. No health URL. NFR-07 and MACH-08 need a health or readiness endpoint, but the build profile gives none. The scenario is `@wip`. Set `HEALTH_URL` to run it.
- Q2. No short-lived token. An expired token test (401) needs a client whose tokens live a few seconds. The build profile gives none. The scenario is `@wip`. Set `SHORT_TOKEN_CLIENT` and `SHORT_TOKEN_LIFESPAN_SECONDS` to run it.
- Q3. Vocabulary Manager stub. D42 names a stub, but the build profile gives no way to register a vocabulary or mark it deprecated. D51 (deprecated vocabulary warning) is therefore not tested. External references are tested with an unknown external IRI (warning `externalReferenceSkipped`).
- Q4. The build profile does not give the base URLs of the Identity Provider, Authentication Provider and Apprise stubs. `stubs/stub_server.py` serves the first two plus an Apprise recorder on port 8297; the stack must point at it.
- Q5. D24 says a subscription is deleted after 10 failed deliveries. It is not clear whether one event with 3 failed attempts counts as 1 or 3 failures. The test sends 10 events (10 new versions of a schema that stays REVOKED) to a receiver that always answers 500, and checks only that the subscription is gone at the end. That holds under both readings. It is `@slow`.

- Q6. A new version that republishes a REVOKED schema: is the event SchemaPublished (D12, D24 first sentence), SchemaRevoked (D24 text on REVOKED schemas), or both?
- Q7. With the store unreachable, must the API answer 500 InternalServerErrorResponse end to end, or is any 5xx problem enough? D37 keeps the 500 to component tests; the store-down mode accepts any 5xx problem.
- Q8. SIMPL-32790 asks for a "Creation Date" column, but D30 makes `created` in GET /schemas optional. The UI scenario asks for the column only when the API returns `created`.

## Gaps the suite does not cover

- D24 "a later success resets the failure count": it needs 9 failed events, one success and more failures, about 30 extra events with backoff. Not added; it would be another `@slow` scenario of several minutes.
- D29 URL normalisation: the rules are not given (C10). The receiver URL the tests use is already in normal form (lower-case host, explicit port, no dot segments), so the echoed `targetUrl` check does not depend on them.
- D8 "title and description are required for SEARCH": covered for RESOURCE only (schema_create, missing required field). The same multipart check applies; a SEARCH row is cheap to add later.
- D22 stage 1, a non-text media type: the suite checks a file with a wrong extension (`schema.txt`) and a syntax error, not a binary upload with a `.ttl` name.
- D53 "no warning in the API": the revoke-last-published scenarios check 200 and the empty scope, not the absence of a warning field, because the response schema has no warning field to be absent.

## Contradictions and unclear decisions

- C1. The glossary lifecycle table says a RESOURCE schema stored as REVOKED at create raises no event and no e-mail. D7 and D24 say it raises SchemaRevoked and D25 sends the revoked e-mail. The tests follow the decisions.
- C2. The glossary says PATCH on a REVOKED schema answers 200. D10 says 409 `Schema is already in status REVOKED`. The tests follow D10.
- C3. D40 and `build.yaml` say each scenario uses its own resource type. D6 and D48 allow only Data, Application and Infrastructure. See A5.
- C4. `build.yaml` names Mailpit (SMTP). D41 names an Apprise HTTP stub. See A3.
- C5. D38 gives ports 8080 and 4200. The build profile gives 8296 and 4533. The defaults follow the build profile.
- C6. The glossary still refers to D46 (allow list) and D50 (outbox). Both are dropped. Nothing tests them.
- C7. D24 says a new version on a REVOKED schema raises SchemaRevoked. D12 says such a version republishes the schema when its scope is free, and D24's first sentence sends SchemaPublished when a version is stored and the schema is PUBLISHED. When the schema stays REVOKED the tests expect SchemaRevoked. When it is republished they check only the status change and that a SchemaPublished or SchemaRevoked event arrives (Q6).
- C8. D25 lists "Event occurrence date" and "Follow-up actions" lines. It is not clear whether both apply to the new schema e-mail. The tests check them only for the new version e-mail.
- C9. D54 says of two concurrent new versions "one gets 409" and also "as if it arrived after the other". The test checks only the invariant: distinct version numbers and a consistent list.
- C10. D29 says the subscription id is derived from URL and events, but does not say how URLs are normalised. The tests use exactly the same URL text.

## AC mapping for unnamed criteria

- SIMPL-13343: AC3 401, AC4 403, AC5 400. SIMPL-32258: AC4 401, AC5 403, AC6 400.
- SIMPL-13364 and SIMPL-32798: AC1 version not found, AC2 schema not found, AC3 positive, AC4 second positive (32798).
- SIMPL-20529: AC2 revoke, AC3 400, AC4 403, AC5 404, AC6 406, AC7 409.
- SIMPL-13361: AC1 positive, AC2 403, AC3 400, AC4 404, AC5 406. AC6 is a 500 (D37, component tests).
- SIMPL-17066: AC1 to AC6 positive, AC7 to AC12 negative.

## UI scenarios (step 60)

`./run.sh ui` runs the 46 `@ui` scenarios of `ui_schema_list`, `ui_schema_create`, `ui_schema_actions` and `ui_accessibility` against `UI_URL` (default `http://localhost:4533`). It writes `reports/ui.json` (behave JSON), `reports/a11y.json` (axe violations per page) and a screenshot per failed scenario in `reports/ui-screenshots/`. The browser starts once per run; every scenario gets a new, empty browser context (no stored cookies, storage or sessions) and logs in through the identity provider form with a D39 user.

No scenario is `@manual`. Two scenarios (`@needs_internal_vocabulary`, semantic errors in the form) are skipped with "environment not configured" unless `INTERNAL_VOCABULARY_BASE` is set (A2, Q3).

How elements are found:

- Texts, labels and column names come from the stories and decisions only (D26, D32, D33, D35, D36, SIMPL-15837, SIMPL-32790, SIMPL-13346, SIMPL-32787, SIMPL-32800, SIMPL-32808, SIMPL-13361, SIMPL-20067). They are matched without case, spaces and a trailing `*`. Where a story and a decision use two words for one control, both count ("Create New Schema" or "New schema", "Create New Version" or "New version", "confirm" or "Revoke" in the popup, RESOURCE or "resource description schema" (D36), "Latest Change" or "changelog" (SIMPL-13346)).
- No test id, CSS class, route or element id of the build is used. Generic HTML is used where no text applies: the form's submit button, the file input, table rows and column headers, dialog roles.
- API calls are read from the browser's network log. Error answers (403, 400, 404, 406, 500 on PATCH, 500 on GET) are stubbed in the browser for that scenario only.
- Every text check waits for the text with a timeout (`UI_TIMEOUT_MS`, default 20 s). No dialog or message is read once at the moment it appears.

Assumptions:

- A-UI-1. UI scenarios name their schemas `A` + a number that goes down with time (`smtest.world.ui_name`). GET /schemas orders by name (D31), so the newest UI schema is on the first page of the list without paging or filtering.
- A-UI-2. "The user is on the details page of X" (a Given) opens the page with the schema name when it is a link, else with a row action named "Versions", "Details", "View" or "Open" (the "versions page" of SIMPL-13346). The scenario "Clicking a schema name opens its details page" checks the name itself and accepts no fallback.
- A-UI-3. An expired session is simulated: the identity provider cookies are removed, a token refresh is refused, and the API answers 401 "Token expired". The UI must then send the user to the identity provider login.
- A-UI-4. "A filter with no match" uses status PUBLISHED with resource type Infrastructure, after the scenario revokes every PUBLISHED Infrastructure schema through the API (allowed by D53, as the API scenarios do).
- A-UI-5. "Inline message next to a field": the control is `aria-invalid` with a described-by text, or the smallest element around the control holds a text such as "required", "please", "must" or "missing".
- A-UI-6. A sort control works when a click on the column header reverses the order of the rows on the page, or sets `aria-sort`, and no request with a sort parameter goes to the API (D31).

Last result (13 Dec 2026, two runs, same result both times): 46 scenarios: 37 pass, 7 fail, 2 skipped.

| Scenario | Class | What differs |
|---|---|---|
| ui_schema_list: The schema list shows one row per schema with its key columns | build differs from spec | No "Latest Version" column (the build shows "Version"). Also no "Creation Date" column although GET /schemas returns `created` (Q8). |
| ui_schema_list: Clicking a schema name opens its details page with all versions | build differs from spec | The schema name is plain text, not a link (SIMPL-15837/AC3, SIMPL-32790/AC3). |
| ui_schema_list: A filter with no match shows the headers, an empty body and a no-results message | build differs from spec | On "0 of 0" two pagination buttons (next and last page) stay enabled (SIMPL-15837/AC5). |
| ui_schema_list: The versions page lists each version | build differs from spec | The versions table has no SchemaType and no Resource Type column (SIMPL-32787/AC1). |
| ui_schema_create: Front-end validation of the new version form (uploads no file) | build differs from spec | No inline message next to the file field when no file is chosen; the submit button is disabled (SIMPL-32808/AC4, D32). |
| ui_accessibility: schema list page | accessibility finding | `button-name` (critical): the 4 icon-only pagination buttons have no accessible name. |
| ui_accessibility: schema details page | accessibility finding | `button-name` (critical): the same 4 pagination buttons of the versions table. |

The create form and the new version form have no WCAG 2.1 AA violation. Test-writer bugs found and fixed during the runs: the multipart body of an upload was not in the request event (now read by a pass-through route), and the list answer was read after a page reload (now the latest answer is read).

Questions:

- Q-UI-1. D33 says the success message after a revoke is "Success" / "Schema status changed"; SIMPL-13361 says 'Schema "{name}" revoked successfully.'. The suite follows D33.
- Q-UI-2. No decision sets an accessibility level. The `@a11y` scenarios use WCAG 2.1 AA from the step 60 brief; their failures are findings, not spec differences.
