# Suite review

## 1. In short

- **Scenarios reviewed:** 289, counting each outline row: 247 API scenarios (7 of them in store-down mode, 2 `@wip`) and 42 `@ui` scenarios that are Gherkin only. The behave dry run is clean: no undefined steps, and the regex matcher anchors every step.
- **Regressions:** `REGRESSIONS.md` has no REG id ("No build bug yet"), so no `@regression` scenario is needed. Nothing is missing or weakened.
- **Findings:** 24 in total. 3 blockers, 7 major, 14 minor.

| Kind | Blocker | Major | Minor | Total |
|---|---|---|---|---|
| Over-assertion | 2 | 1 | 1 | 4 |
| Proof that cannot work | 1 | 2 | 0 | 3 |
| Misreading | 0 | 2 | 1 | 3 |
| Under-assertion | 0 | 1 | 6 | 7 |
| Fragile | 0 | 1 | 2 | 3 |
| Traceability | 0 | 0 | 3 | 3 |
| Gaps | 0 | 0 | 1 | 1 |

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What the scenario should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | proof that cannot work | schema_validation.feature:113 "A schema with an unknown internal vocabulary term fails semantic validation"; :123 "A new version with an unknown internal vocabulary term..."; :148 "Semantic validation runs before the default property check" (also ui_schema_actions:121, :128) | D23, D42, D22 | D23 says it is SDK behaviour, and not specified, which namespaces are internal and which terms fail. The fixture guesses the internal base from the OpenAPI example (`https://authority.example/vocabulary-manager/content/`, assumption A2). A build following the decisions may set INTERNAL_VOCABULARY_BASE to another value. The upload then gets 201 with a warning or a Default Properties Error, and the scenario fails. | Take the internal base from the build's declared setting (D42 makes the code writer write the SDK interface down in INTERFACES.md). If that value is not given, stop setup with an "environment not configured" error instead of a scenario failure. Raise as an owner question. |
| SR-02 | blocker | over-assertion | schema_versions.feature:271 "Versions are ordered by the version URI as text, so 10 comes before 2" | D31, D15, glossary "Version URI" | The scenario asserts the exact order `1,10,11,2,...,9`. That order holds only if the subject URI ends in `/{version}`. The glossary (rank 1) defines the version URI with `?schemaType=...` appended, which sorts `10,11,1,2,...`. D31 fixes only "10 sorts before 2". | Assert that the set is 1 to 11 and that 10 and 11 come before 2 to 9. Do not assert where 1 sits. |
| SR-03 | blocker | over-assertion | webhooks.feature:46 "A target URL that is not an absolute http or https URL is rejected" (4 rows) | D29 | `the problem detail mentions "url"`: D29 fixes status 400 only, not the detail. A correct build with a detail such as "Invalid target address" fails. The likelihood is low because the OpenAPI example text contains "targetUrl", but by the rubric this is a blocker. | Assert status, problem type and Content-Type only. |
| SR-04 | major | proof that cannot work | schema_validation.feature:134 and :141 "An external vocabulary term gives a warning..." | D23, AC_SIMPL-22407_AC1/AC2 | Whether `https://example.org/vocab/...` is skipped silently, warned about with `externalReferenceSkipped`, or treated another way is SDK behaviour (D23). A correct build may return 201 with no warning. | Keep the 201 check. Assert the warning code only when the build declares which namespaces are external (INTERFACES.md). Otherwise mark the check as depending on configuration. |
| SR-05 | major | proof that cannot work | Every RESOURCE scenario through `fixtures/resource-valid.ttl` (and the derived fixtures) | D19 (1) to (3), assumption A1 | D19 requires the prefixes "with the namespaces upstream expects", from shape files the test writer cannot see. The fixture guesses `http://w3id.org/gaia-x/simpl#` and the others. If the guess is wrong, a correct build rejects the base fixture and about 150 scenarios fail on setup. The semantic stage may also flag the `simpl:` namespace as an unknown internal one (D42 stub default). | Add one precondition scenario or `before_all` check that creates a schema from `resource-valid.ttl` and aborts the run with a clear "fixture namespaces do not match the build" message. Ask the owners for the IRIs. |
| SR-06 | major | misreading | schema_events.feature:36 "A new version that re-publishes a revoked schema sends SchemaPublished" | D24, D12, glossary lifecycle | D24 says literally: "SchemaRevoked is sent ... when POST versions is made on a REVOKED schema". D12 and the glossary make the schema PUBLISHED and imply SchemaPublished. The scenario asserts 1 SchemaPublished and 0 SchemaRevoked. A build that follows the D24 text fails. | Hold the scenario's event assertions until the owner answers Q1. Meanwhile assert only the status transition (covered in schema_versions:203). |
| SR-07 | major | misreading | store_down.feature:8, :16, :24, :31 (the 500 scenarios) | D37 | D37 says internal-failure criteria are "verified only in component tests with an injected fault... not part of end-to-end tests". The suite runs them end to end against a backend whose store is unreachable. Nothing fixes 500 there: a correct build may answer 503, or fail its readiness check. | Drop the `@D37` tag and treat store-down as an informational mode, or relax to "5xx problem+json that reveals no internals" (rules API-44, OWT-A10). Keep the three "checks before the store" scenarios (:37, :49, :55). |
| SR-08 | major | under-assertion | provider_notifications.feature:7, :28, :46 | D25, D41, AC_SIMPL-14709_AC1, AC_SIMPL-33694_AC1 to AC3 | "Each recipient got exactly one" counts duplicates only. Nothing checks who receives the e-mail. A build that sends to every participant (Consumer, disabled Provider) or to only one Provider passes. The canned stubs make the expected set known: data.provider@example.org and app.provider@example.org. | Assert that the recipient set equals those two addresses, and that consumer@ and disabled.provider@ get nothing. |
| SR-09 | major | fragile | schema_events.feature:45 "A new version of a schema that stays revoked sends SchemaRevoked"; schema_create.feature:306 "Parallel creates of the same name..."; every non-`@serial` scenario whose Given is "... stored as revoked" | D40, README `@serial` rule | These scenarios change or depend on the one-PUBLISHED state of a scope (the Given may publish a "Holder"; the parallel create may publish "Same"), but they are not `@serial`. The README tells a runner that non-serial scenarios may run in parallel. events:45 then fails, and serial scenarios that just cleared the Data scope break. It passes today only because behave runs one scenario at a time. | Tag every scenario that creates a schema in a RESOURCE scope or depends on that scope's state as `@serial`, or change the README to say the whole API mode runs serially. |
| SR-10 | major | over-assertion | ui_schema_list.feature:7 "The schema list shows one row per schema with its key columns" | D30, SIMPL-32790/AC1 | The scenario requires a "Creation Date" column. D30 says `created` in GET /schemas "may be present and is not asserted", so a correct backend may not supply it. The scenario fails or passes depending on something the decisions leave open. | Remove "Creation Date" from the required columns, or make it conditional on `created` being in the API answer. Raise with the owners (Q8). |
| SR-11 | minor | under-assertion | provider_notifications.feature:19 "A new schema stored as revoked gets the published e-mail and then the revoked e-mail" | D25 | D25 says "followed by", but the scenario checks only that both e-mails exist. | Compare the arrival time or order of the two messages. |
| SR-12 | minor | under-assertion | Step "has the schema event payload" (schema_events.feature:14, :24, :33, :53, :63, :80) | D24 | The step checks that the keys are present and the values of status, version and schemaType. It does not check name, title, description, resourceType, changelog or that `uri` matches. A build sending wrong values passes. | Compare those values with the scenario's schema reference and the expected version URI. |
| SR-13 | minor | under-assertion | schema_create.feature:312 "Parallel creates of federated search schemas publish exactly one" | D54, D8 | The scenario checks the status codes but not the stored state. | Also assert "exactly one federated search schema is published and it is the 201 one". |
| SR-14 | minor | under-assertion | schema_create.feature:180 outline, row with `name` missing | D15 | "A was not created" is always true: name A was never sent. | Prove nothing was stored another way, for example no listed schema carries the row's title. |
| SR-15 | minor | under-assertion | provider_notifications.feature:7, :28, :46 (lines checks) | D25, AC_SIMPL-33694_AC1 | The line check is a case-insensitive substring match, so "Name" is satisfied by "Schema Name". The new-schema e-mail is not checked for version "1". | Match line labels at line start (`^Name:`) and check the version value. |
| SR-16 | minor | under-assertion | schema_events.feature:101 "A subscriber gets only the event types it subscribed to" | D24, D29 | Shows only that SchemaRevoked is absent. A build that sends nothing at all passes. | Also trigger a SchemaPublished event and assert it arrives. |
| SR-17 | minor | fragile | schema_list.feature:126 "The list is ordered by name ascending" | D31 | Python's code-point sort is compared with a store that holds names from earlier runs and from the build's smoke test. D31 does not fix the collation (for example "SmZ" against "Sma"). | Compare only the scenario's own names, or accept either code-point or case-insensitive order. |
| SR-18 | minor | fragile | Step "the Location header is the URI of version" (schema_create:15, schema_versions:17, schema_content:14 and others) | D15, D38, D26 | Expects `API_URL` exactly. If a gateway stand-in fronts the service (D26 allows it), the "request URL" the service sees can have another host. | Compare the path (`/v1/schemas/{name}/{v}`) and require an absolute URI. Or state in the README that the host must equal API_URL. |
| SR-19 | minor | over-assertion | webhooks.feature:5 "A participant subscribes to both event types" | D29 | Asserts that `targetUrl` is echoed byte for byte, but D29 says the URL is normalised. | Compare after the same normalisation, or only when normalisation is a no-op. |
| SR-20 | minor | traceability | schema_list.feature:168 and :174; schema_content.feature:132; schema_revoke.feature:112 | README tag rule | These four have only rule tags (API-37, API-38, API-39), with no AC or D tag, against the README's "every scenario without an AC tag has one". | Add `@D55` or `@D44` (OpenAPI 406, 415 and Vary). |
| SR-21 | minor | traceability | schema_content.feature:141 (`@AC_SIMPL-33537_AC5`, `@D9` on a RESOURCE retention scenario); operations.feature:5 (`@D38` on health); ui_schema_actions.feature:37 (all five SIMPL-13361 ACs on every outline row; AC6 is the 500 case D37 sends to component tests) | D18, D38, D37 | The tags do not match what the scenarios check. | Remove the AC_SIMPL-33537_AC5 and D9 tags from :141. Tag the health scenario NFR-07 only. Split the outline so each row carries its own AC. |
| SR-22 | minor | misreading | ui_schema_create.feature:134 "A viewer cannot start the write actions" | D26, D14 | Expects "Create New Version" to be disabled on the list page. That action lives on the details page (D14, SIMPL-32808). | Check the list page for "New schema" and "Revoke", and the details page for "Create New Version". |
| SR-23 | minor | gaps | (none) | D24, D29, D8, D22, D53, D28 | No scenario covers: D24 "a later success resets the failure count"; D29 URL normalisation (COVERAGE C10 explains it); D8 title and description required for SEARCH; D22 stage 1 non-text media type ("Media type check error"); D53 "no warning in the API"; D28 DELETE /webhooks without a token (401). | Add short scenarios, or give the reasons in COVERAGE.md. |
| SR-24 | minor | traceability | (register) | REGRESSIONS.md "Not taken" | The register says the rule is "covered by the two `@D64 @pso-source` scenarios in the suite". The suite has none, and D64 is not in the current decisions. The behaviour is covered by schema_create.feature:138 under D4. | Note the mapping (D64 now D4, schema_create:138) in COVERAGE.md. |

## 3. Questions for the decisions

1. **D24 against D12 and the glossary.** A new version that re-publishes a REVOKED schema: is the event SchemaPublished (D12, glossary), SchemaRevoked (D24 text), or both? (SR-06)
2. **D19, D23 and D42 inputs.** Give the namespace IRIs D19 expects for the eight prefixes. Give the value of INTERNAL_VOCABULARY_BASE, and which namespaces the SDK treats as internal, external or skipped. Without these, the semantic and default-property fixtures cannot be correct by design. (SR-01, SR-04, SR-05)
3. **Version subject URI.** D15 says Location has no query string. The glossary's version URI has `?schemaType=...&resourceType=...` and is "also its named graph". Which form does D31's text ordering use? (SR-02)
4. **Glossary against decisions.** Both rank first, and the glossary still says:
   - a schema stored as REVOKED raises no event and no e-mail (D7 and D25 say it does);
   - PATCH on a revoked schema answers 200 (D10 says 409);
   - content is stored "byte for byte" (D21 says isomorphic);
   - the allow list (D46) and outbox (D50), both dropped;
   - one "configured recipient" for Provider e-mail (D25 says all Providers);
   - event payload field `occurredAt` (D24 says `timestamp` and `data`).

   Which wins?
5. **build.yaml against decisions.**
   - It sets PUBLIC_BASE_URL, which D15 says does not exist.
   - It uses Mailpit where D41 uses an Apprise stub.
   - Its ports differ from D38.
   - It requires an own resource type per scenario, which D6 makes impossible (D40).
6. **D37 end to end.** With the store unreachable, must the API answer 500 InternalServerErrorResponse, or is any 5xx problem acceptable? Is store-down mode part of acceptance? (SR-07)
7. **D54.** For concurrent new versions, does the loser get 409 ("one wins, the other gets 409"), or the next version ("as if it arrived after the winner")?
8. **D30 against SIMPL-32790.** The UI list must show "Creation Date", but `created` in GET /schemas is optional. Should `created` be required, or the column dropped? (SR-10)
9. **D53 against D12.** D53 says a schema stored as REVOKED "cannot be published afterwards", but D12 republishes it through a new version when its scope is free.
10. **D24.** Does one event with 3 failed attempts count as 1 failure or 3 toward the deletion limit of 10?
11. **D29.** Are the 400 detail texts fixed (OpenAPI example "The targetUrl is invalid or malformed.") or free? (SR-03)

## Answers of the test writer (45b)

I fixed 23 of the 24 findings and rejected one minor (SR-24's split into two fixes, SR-21b, is not done). The dry run still parses with no undefined steps. Nothing has been run against a live system.

SR-01: fixed. The three semantic error scenarios and the two UI ones now carry `@needs_internal_vocabulary`. They are skipped with "environment not configured" unless `INTERNAL_VOCABULARY_BASE` is set.
SR-02: fixed. The test now checks that the versions are 1 to 11 and that 10 and 11 come before 2 to 9. It no longer says where 1 sits.
SR-03: fixed. The check on the detail text is removed (D29 fixes only the 400).
SR-04: fixed. The test always checks 201 and the version count. It checks the `externalReferenceSkipped` code only when `EXTERNAL_VOCABULARY_BASE` is set (D23).
SR-05: fixed. Before the first scenario, the run creates one schema from `resource-valid.ttl`. If the build answers 400, the run stops with "fixture namespaces do not match the build".
SR-06: fixed. The test checks that the schema is PUBLISHED and that a SchemaPublished or SchemaRevoked event arrives. Which event is correct is now question Q6 in COVERAGE.md.
SR-07: fixed. `@D37` is replaced by `@D44`, and the test accepts any 5xx problem that reveals no internals.
SR-08: fixed. The test checks that the e-mail went to exactly the two Providers, and that the Consumer and the disabled Provider got nothing.
SR-09: fixed. Two more scenarios are tagged `@serial`, and the README now says the whole API mode must run one scenario at a time.
SR-10: fixed. "Creation Date" is required only when the API returns `created`.
SR-11: fixed. The test checks that the published e-mail came before the revoked e-mail.
SR-12: fixed. The event check now compares the payload values with what the scenario created: name, title, description, resource type, changelog, version URI path and schema URI.
SR-13: fixed. The test checks that the schema that got 201 is the only published SEARCH schema.
SR-14: fixed. Each row now sends a unique title, and the test checks that no listed schema has it.
SR-15: fixed. Line labels must sit at the start of a line, and the new-schema e-mail must contain version "1".
SR-16: fixed. The scenario now also triggers SchemaPublished and checks that it arrives.
SR-17: fixed. The test compares only the scenario's own two names.
SR-18: fixed. Location is compared on path only, as an absolute URI with no query string.
SR-19: rejected, because the receiver URL is already in normal form (lower-case host, explicit port, no dot segments). D29 normalisation does not change it, so the exact echo check stays correct.
SR-20: fixed. `@D44` is added to all four scenarios.
SR-21: mostly fixed. The wrong tags are removed from the retention scenario, and the SIMPL-13361 outline is split so each row carries its own AC. The health scenario keeps `@D38`: the brief requires a decision tag on any scenario without an AC tag.
SR-22: fixed. "Create New Version" is now checked on the details page.
SR-23: fixed. I added a scenario for DELETE /webhooks without a token (401). The other gaps are listed with reasons in COVERAGE.md.
SR-24: fixed. COVERAGE.md now notes that the old D64 rule is D4, covered by "A resource description schema without a resource type is rejected".

Dry run (`./run.sh dry`, all features except `@ui`): 0 undefined steps, 248 scenarios untested and 42 `@ui` skipped (290 in total). behave exits 0 and writes `reports/dry.json`. `./run.sh stubs` passes 9 of 9. COVERAGE.md is regenerated: 183 of 206 criteria have a scenario, and every uncovered criterion and decision has a recorded reason.
