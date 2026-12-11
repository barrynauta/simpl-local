# Suite review

## 1. In short

- **Scenarios reviewed:** 236 scenario definitions, or 314 with outline rows expanded. About 28 are UI Gherkin and 2 are `@wip`. I also reviewed `steps.py`, `support/`, the fixtures, `README.md` and `COVERAGE.md`. A behave dry run (`--tags="not @ui"`) found no undefined steps and no parse errors.
- **Traceability:** every `@AC_` tag exists in `ids.json`, and no struck criterion is tagged. The 18 live criteria without a scenario all have a valid reason in `COVERAGE.md`. Every rule tag exists in `rules.json`.
- **Regressions:** the register holds no REG id, so no regression scenario is required and none is missing.
- **Findings:** 20 in total.
  - By severity: 1 blocker, 8 major, 11 minor.
  - By kind: proof that cannot work 3, over-assertion 5, under-assertion 5, traceability 3, gaps 3, fragile 1, misreading 0.

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What the scenario should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | proof that cannot work | `fixtures/data.ttl`, `application.ttl`, `infrastructure.ttl`, `search.ttl` (used by about 150 scenarios that create a schema or a version) | D19, D20 | D19 makes the build check uploads with the upstream SHACL shape files it copies: "the namespaces upstream expects", and sub-shapes with "their mandatory properties (for example ...)". The fixtures guess the namespaces (`simpl: http://w3id.org/gaia-x/simpl#`, `schema: http://schema.org/`, ...) and the list of sub-shape properties. `COVERAGE.md` Q4 admits this. If the guess is wrong, a build that follows D19 answers 400 to every "valid" upload. Nearly every scenario then fails for a reason that has nothing to do with what it tests. | Use a known-good sample from the upstream shape set (an owner input) or one the build publishes (the `SCHEMA_FIXTURES_DIR` hook). Add one first smoke scenario, "the known-good fixture is accepted", so a fixture mismatch shows up as one clear failure instead of 150. |
| SR-02 | major | proof that cannot work | 08_validation.feature:87, :97, :125; ui_revoke_download_messages.feature:114 | D23, D42 | These scenarios rely on `INTERNAL_VOCABULARY_BASE` (assumed `https://authority.example/vocabulary-manager/content/`) counting as "internal" for the SDK. D23 says which namespaces are internal is SDK behaviour and not specified. With another base, the fixture only gives warnings and the answer is 201. Separately, "at least 2 issues" assumes one issue per unknown namespace, which no decision fixes. | Read the internal base from the build's `INTERFACES.md` or stub config (D42). Assert at least one `localReferenceUnavailable` issue unless the owners confirm one issue per namespace. |
| SR-03 | major | proof that cannot work | 13_provider_notifications.feature (whole feature, `support/mail.py`) | D41, D25 | D41: the service sends through Apprise and the harness stubs Apprise (records recipient, title, body), the Identity Provider and the Authentication Provider. The suite reads Mailpit over SMTP, following `build.yaml`. A build that follows D41 puts nothing in Mailpit, so every `@mail` scenario fails. | Read the Apprise stub's records as D41 says, or get the inputs aligned (see question 3). |
| SR-04 | major | over-assertion | 12_schema_events.feature:126 and :138 (step "got 3 delivery attempts", steps.py:1196-1203) | D24 | The step requires all retries to carry the same `eventId`. D24 does not fix this. The rule came from the dropped D50 ("same eventId on retries"). A build that builds a fresh event per attempt still follows D24 and fails here. | Count attempts only. Drop the same-`eventId` assertion unless a decision restores it. |
| SR-05 | major | over-assertion | 05_schema_content.feature:134 "The latest content of a schema name that breaks the pattern is rejected" | D16, D48, D44 | GET /schemas/{schemaName} is not in the OpenAPI. D16 names only 200 and 404. D48's "patterns (400), then lookup (404)" sits under the version parameter of GET /schemas/{schemaName}/{version}. A correct build can answer 404 for `bad_name`. | Accept 400 or 404, or get a decision (question 6). |
| SR-06 | major | over-assertion | ui_revoke_download_messages.feature:82, :107, :114 | D32, D22 | These require the form message to show a text starting with "Syntax Error: ", "Default Properties Error: " or "Semantic Validation Error: ". D32 says the message shows the problem title and one line per description. Syntax and default-property failures carry the prefix in `detail`, and D22 gives issues only for semantic errors. A UI that follows D32 may show the title and no issue lines. | Assert what D32 fixes (title, plus one line per issue description), or get a decision that the form also shows `detail` (question 7). |
| SR-07 | major | under-assertion | All of 12_schema_events.feature (step "gets the event", steps.py:1141) | D24 | D24: delivery is synchronous, after the change is stored and before the API answers. The steps wait up to 5 s after the answer. A build that delivers after answering passes. | Record the time the response arrived. Assert the first delivery's arrival time in the receiver journal is earlier. |
| SR-08 | major | under-assertion | 12_schema_events.feature:149 "A subscription is deleted after 10 failed deliveries" | D24, D43 | It only checks that the subscription is gone after 10 failing events. A build that deletes after the first failure, or after 3 attempts, passes. | Check the subscription still exists after 9 failed deliveries, then that it is gone after the 10th. |
| SR-09 | major | under-assertion | 13_provider_notifications.feature:16, :26, :36 (steps.py:1239-1250) | D25, D41 | "Every Provider and no other participant" is only checked when `PROVIDER_EMAILS` / `NON_PROVIDER_EMAILS` are set, and both default to empty. By default the check passes vacuously. A build that mails a fixed address passes. | Take the Provider and non-Provider addresses from the D41 stub data and fail when they are unknown, or tag the recipient check `@wip`. |
| SR-10 | minor | under-assertion | 13_provider_notifications.feature:38 (steps.py:1265-1271) | D25 | Order check: `min(first) <= max(second)`. With several Providers this is almost always true, even in the wrong order. | Compare per recipient: the published e-mail arrives at or before the revoked e-mail for each Provider. |
| SR-11 | minor | under-assertion | 12_schema_events.feature event payload step (steps.py:1171); 13_provider_notifications.feature:15 | D24, D25 | The payload step checks that `data.schema.uri`, `data.version.uri`, `changelog` and `created` are present, not their values. The e-mail "Version" check is `"1" in text`, which almost any body passes. | Check `version.uri` against the D15 version URI, `changelog` against the one sent, and `created` as ISO 8601 UTC. Match the "Version: 1" line, not a bare digit. |
| SR-12 | minor | over-assertion | 06_revoke.feature:103 | D10 | The test asserts type `urn:problem-type:simpl:conflict`. D10 fixes the status and the detail only, and the OpenAPI lists no 409 on PATCH. | Assert status and detail. Keep the type only if a decision fixes it (question 13). |
| SR-13 | minor | over-assertion | ui_schema_list.feature:5 "Creation Date" column | D30 | D30 says `created` on GET /schemas "may be present and is not asserted", yet the UI must show a Creation Date. A build without `created` cannot fill the column. | Get a decision on whether `created` is required (question 11), or make the column conditional. |
| SR-14 | minor | fragile | 14_http_conventions.feature:70 (`/schemas/NoSuchSchemaXyz123/versions`) | D40 | A fixed name in a store that is never reset and is shared with the step-70 fuzzing. | Use a fresh unique name, as every other not-found scenario does. |
| SR-15 | minor | traceability | 16_store_down.feature:8, :15, :23 | D37 | D37 places SIMPL-20528/AC2, 20534/AC2, 13357/AC6, 32807/AC9 and 20529/AC9 in component tests only. "No stored change" cannot be proven here. `COVERAGE.md` counts them as covered. | Keep the scenarios as extra checks, but report these criteria as "component tests (D37)", not as covered by this suite. |
| SR-16 | minor | traceability | 03_create_schema.feature:5 | D9 | Tagged `@D9`, but the scenario checks no PATCH or publish rule. | Drop `@D9`. |
| SR-17 | minor | traceability | REGRESSIONS.md "Not taken" versus the suite | D4 | The register says the run 1.2 gap is covered by two `@D64 @pso-source` scenarios. Neither tag exists, and D64 is not a run-2 decision. The gap is covered by 03_create_schema.feature:126 under `@D4`. This is not a REG id, so it does not block. | Note the mapping in `COVERAGE.md` so step 70a does not look for `@D64`. |
| SR-18 | minor | gap | none | D6 | "Matched case-insensitively, stored as sent" is untested: for example `DATA` on create gives 201, is listed as `DATA`, and falls in the Data scope. | Add a create with `DATA` and check the stored value and the scope, once question 10 is answered. |
| SR-19 | minor | gap | 05_schema_content.feature (all content checks) | D21 | D21 says "prefixes kept". Graph isomorphism ignores prefixes. | Also assert that the returned Turtle declares the uploaded prefixes. |
| SR-20 | minor | gap | none | D22(1), D8, D29, D24 | No scenario for: a `.ttl` upload with a non-text media type ("Media type check error: "); a missing title or description on a federated search schema; target URL normalisation (409 on an equivalent URL); the failure count reset after a success. | Add these scenarios, or give the reasons in `COVERAGE.md`. |

## 3. Questions for the decisions

1. **D19:** Give the known-good resource description sample, or the exact namespaces and sub-shape properties of the upstream shape files. Without it, no suite can show that "valid" input is valid.
2. **D23, D42:** What is the internal vocabulary base the build uses? Does the SDK report one `localReferenceUnavailable` per unknown namespace?
3. **D41 versus build.yaml:** Does the build send e-mail through Apprise to a recording stub (D41), or over SMTP to Mailpit (build.yaml)? Which participants and addresses does the stub hold?
4. **D24:** Do retries of one delivery reuse the same `eventId`? The rule existed only in the dropped D50.
5. **D24 versus D12:** When a new version publishes a REVOKED schema again, D24 matches both "status PUBLISHED, so SchemaPublished" and "POST versions on a REVOKED schema, so SchemaRevoked". Which event, or both?
6. **D16, D48:** Is the schemaName pattern checked (400) on GET /schemas/{schemaName}, or is it lookup only (404)?
7. **D32:** For syntax and default-property errors, which have no issues, does the form message show the problem `detail`?
8. **Glossary versus decisions:** The lifecycle table says a schema stored as REVOKED raises no event or e-mail, and that PATCH on a REVOKED schema answers 200. The glossary also has the version URI with a query string, byte-for-byte storage, the outbox, the https allow list and NOTIFICATION_RECIPIENT. All of these contradict D7, D10, D15, D21, D24 and D25. D13 calls the table "as amended", but it was not amended. Both sources rank first. Please fix the glossary.
9. **D26, D44:** Must the gateway's 401 and 403 bodies follow the OpenAPI ForbiddenResponse (problem+json, `simpl:forbidden`)? The suite asserts this on every 403.
10. **D6 versus D40 and build.yaml:** D40 asks for "its own resource type" per scenario, but only three values exist. Is `DATA` the same scope as `Data`?
11. **D30:** Is `created` required on GET /schemas items, since the UI must show Creation Date?
12. **D54:** "Two concurrent new versions: the other gets 409" conflicts with "answered as if it arrived after the winner", which would be 201. The suite accepts both. Which is meant?
13. **D10:** What problem type does the PATCH 409 use? The OpenAPI lists none.

## Answers of the test writer (45b)

SR-01: fixed only partly. The real namespaces are still not in any input. `features/00_fixture_smoke.feature` now runs first and tries the four known-good files, so a fixture mismatch shows as one clear failure, not about 150. `SCHEMA_FIXTURES_DIR` takes the build's samples. README and COVERAGE say this.
SR-02: fixed. The check now needs one `localReferenceUnavailable` issue, not two. The 4 scenarios are tagged `@internal-vocabulary` and are skipped with a reason until `INTERNAL_VOCABULARY_BASE` is set from the build's INTERFACES.md (D23, D42).
SR-03: rejected, because build.yaml (the build profile for steps 40 to 70) says "mail: Mailpit as the SMTP stub of D41". build.yaml is newer than D41, and it overrides the environment decisions where it says so (it does the same for D40's store). D41's recipient, title and body map to Mailpit's To, Subject and Text. COVERAGE records this.
SR-04: fixed
SR-05: fixed
SR-06: fixed
SR-07: fixed. Every webhook call must now arrive while the triggering write is still open.
SR-08: fixed. The subscription must still exist after 9 failed deliveries (27 attempts) and be gone after the 10th.
SR-09: fixed. The recipient check is now its own `@provider-addresses` scenario. It is skipped with a reason when the addresses are not set, and fails on any address that is not a Provider.
SR-10: fixed
SR-11: fixed
SR-12: fixed
SR-13: fixed
SR-14: fixed
SR-15: fixed
SR-16: rejected, because D9 says "the 'publish a schema' action of SIMPL-17066/AC4 and AC10 is creating a schema, which needs GA_SCHEMA_ADMIN". This scenario is that admin create, so `@D9` traces the AC4 mapping.
SR-17: fixed
SR-18: fixed
SR-19: fixed
SR-20: fixed in part.
- Added: a `.ttl` upload with a non-text media type, a federated search schema without title or description, and the failure-count reset.
- URL normalisation has a reason in COVERAGE instead: D29 does not say how URLs are normalised.

Dry run (`./run.sh dry-run`): exit 0, 0 undefined steps, 0 parse errors. That is 243 scenario definitions: 285 non-UI runs untested and 39 UI skipped. behave again marks 4 features "failed" with 0 failed scenarios; this is the same Scenario Outline counting quirk as before.

I also ran the changed features against the throwaway fake API. The only failures were checks the fake does not implement, which shows the new checks catch what they should. The e-mail and store-down scenarios have still not run against any server.
