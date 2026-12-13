# Final report: Schema Manager, run 3 (simpl-open-schema-manager-run3)

Engine f9e431b, 405 rules. Build profile `schema-manager`, compose project `sm-factory-run2`. The run went from 12:05 to 15:11 on 13 Dec 2026, about 3 h 06 min. Model cost was about USD 103: write tests 11.0, write code 31.5, review 3.8, suite fix 14.5, UI 4.8, fix round 34.8 and design review 3.0. Acceptance is measured against the good enough bar frozen on 10 Dec 2026, whose baseline is run 2.

## 1. In short

**What was built.** The backend is a Schema Manager in Java 21 and Spring Boot 3.5.14, using Apache Jena 6.3.0, with Fuseki as the store. The UI is Vue 3 with PrimeVue, served by nginx. The compose stack adds Keycloak, Mailpit, Apprise and HTTP stubs. Every in-scope operation of D2 is built, plus webhook events (D24), Provider e-mails (D25) and the validation chain (D19 to D23). Tier 2 access control (SIMPL-24175) and SIMPL-28815, 32497 and 32797 are not built, as D2 and D52 decide.

**How it scored.**
- **Black-box suite:** 258 passed, 29 failed, 7 not run, of 294 scenarios.
  - API and store-down: 240 passed, 3 failed, 5 not run, of 248.
  - UI: 18 passed, 26 failed, 2 not run, of 46.
- **Fuzzing:** 0 server errors, 9 other findings. None is explained in the fuzz list.
- **Technology stack:** 43 of 43 checks match.
- **Stability:** 0 unstable scenarios. The second run gave the same results.
- **Verdict: NOT GOOD ENOUGH.** The criteria check failed: 148 of 183 tested criteria pass all their scenarios (80.9 %), and the minimum is 90 %.

**What it means.**
- **One cause decides the verdict.** All 26 UI failures stop at the same step, before they test their own criterion: the suite cannot find a list row by the schema name.
  - The fix round turned the schema name into a link with the aria-label "Open the versions of schema {name}".
  - That label replaces the accessible name of the table cell. The suite's row lookup matches the cell's accessible name exactly, so it finds nothing.
  - 21 of these 26 scenarios passed before the fix round.
- **None of the 29 failures shows the build breaking a decision.**
  - The 3 API failures are suite bugs. The build follows D15, D55 and D31.
- **The fix round made the result worse overall.**
  - Before it: 13 failed, and 161 of 183 criteria passed (88.0 %), also under the bar.
  - After it: 29 failed, and 148 of 183 passed.
- **One patch should be enough.** Fixing the row lookup (in the suite), or dropping the aria-label (in the build), should bring the criteria to about 177 of 183 (96.7 %). That estimate assumes the five UI fixes the code writer claims, which no scenario has checked yet, really work.

## 2. Results

### Scenarios per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Tier 1 access control for schema operations | 27 | 0 | 0 | 27 |
| Operational checks the environment cannot run yet | 0 | 0 | 2 | 2 |
| Provider notifications by e-mail | 11 | 0 | 0 | 11 |
| Read the content of a schema | 20 | 0 | 0 | 20 |
| Create a schema (POST /schemas) | 36 | 1 | 0 | 37 |
| Schema events to webhook subscribers | 16 | 0 | 0 | 16 |
| List schemas (GET /schemas) | 24 | 1 | 0 | 25 |
| Revoke a schema (PATCH /schemas/{schemaName}) | 20 | 0 | 0 | 20 |
| Schema validation on create and new version | 16 | 0 | 3 | 19 |
| New versions and the versions list | 38 | 1 | 0 | 39 |
| Behaviour with the store unreachable | 7 | 0 | 0 | 7 |
| Webhook subscriptions | 25 | 0 | 0 | 25 |
| UI: accessibility of the main pages | 2 | 2 | 0 | 4 |
| UI: create a schema and create a new version | 7 | 8 | 0 | 15 |
| UI: revoke, download and validation messages | 3 | 13 | 2 | 18 |
| UI: schema list and versions page | 6 | 3 | 0 | 9 |
| **Total** | **258** | **29** | **7** | **294** |

### Scenarios per tag kind

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| Criterion (`@AC_...`) | 137 | 20 | 4 | 161 |
| Decision (`@D..`) | 253 | 26 | 7 | 286 |
| `@negative` | 161 | 13 | 5 | 179 |
| `@serial` | 77 | 1 | 0 | 78 |
| `@ui` | 18 | 26 | 2 | 46 |
| API, not `@ui` | 240 | 3 | 5 | 248 |

**The 7 not run:**
- 5 are `@needs_internal_vocabulary`. They are skipped with "environment not configured" because `INTERNAL_VOCABULARY_BASE` is not set (SR-01).
- 2 are `@wip`. No health URL and no short-lived token client were given (COVERAGE Q1 and Q2).

### Criteria and decisions

- **Live criteria:** 206, of which 0 are retired by a decision.
  - 183 (89 %) have a scenario.
  - 148 (72 %) pass all their scenarios.
- **The 35 tested criteria that do not pass:**
  - 29 fail. All of them are UI criteria that fail on the row lookup: SIMPL-13346/AC1, 13358/AC1 to AC3, 13361/AC1 to AC6, 15837/AC1 and AC3, 20067/AC1 and AC2, 20530/AC1, 20770/AC1 to AC3, 24172/AC2 and AC4, 24174/AC4, 32787/AC1, 32790/AC1 and AC3, and 32808/AC1 to AC5.
  - 6 only have scenarios that were not run: SIMPL-14797/AC1 and AC2, 22407/AC3 and AC4, and 24174/AC1 and AC2.
  - None of the 3 failed API scenarios carries a criterion tag.
- **Decisions:** 55 are counted, including D46 and D50, which are dropped. 53 are live.
  - 44 have a scenario.
  - 25 pass all their scenarios.
  - Decisions with a failed scenario: D3, D9, D11, D14, D15, D16, D17, D22, D26, D30, D31, D32, D33, D35, D36. Only D14, D15 and D31 fail through API scenarios. The others fail only through the UI row lookup.
  - Decisions with no scenario: D1, D2, D37, D39, D40, D41, D46 (dropped), D49, D50 (dropped), D51, D52.
- **Rules:** 20 are tested. Those with a failure are BLG-col-sort (0 passed, 1 failed), BLG-err-problem (41 passed, 2 failed) and OWT-A05 (8 passed, 1 failed). All three failures are the API suite bugs below.

## 3. Failures

### API scenarios (3)

1. **Create a schema: "A missing required field is rejected and nothing is stored -- @1.4 one required field missing each time"** (D15, BLG-err-problem, OWT-A05). **Test bug.**
   - The suite expected 400 and got 415 `unsupportedMediaType`.
   - When the row leaves out the file, the suite's client sends a form-encoded body, not multipart.
   - D15 says a body that is not multipart/form-data gives 415. D55 checks the media type (step 2) before the required fields (step 3). The build follows both.
   - The code writer reports that a multipart request without the file already gets 400.
   - Step 45 did not flag this row.
   - Fix in the suite: always send multipart, with the file part left out.
2. **New versions: "A new version without a file is rejected"** (D14). **Test bug,** same cause as item 1. Step 45 did not flag it.
3. **List schemas: "The list is ordered by name ascending"** (D31, BLG-col-sort). **Test bug.**
   - The suite expects its two schemas on page 1 of `pageSize=100`. The store holds 379 to 561 schemas, because the build profile forbids resetting it.
   - The two names also start with different run ids (`Sm8755880147Alpha`, `Sm8755880146Zeta`), so "Zeta" correctly sorts first.
   - The code writer checked the order across every page.
   - Step 45 flagged this scenario as SR-17 (minor, fragile). The test writer's fix, "compare only the scenario's own two names", deals with neither the paging nor the shared prefix.

### UI scenarios (26): one cause

Each of these fails at a step that finds a list row by name ("the user is on the details page of", "clicks Revoke on the row of", "clicks the name of" and others). The message is always of the form `no row of A (A82028311002866A) on the page; rows: [['A82028311002866A'], ...]`, so the row is plainly on the page.

**Cause.**
- The fix round made the name cell a `RouterLink` with `aria-label="Open the versions of schema {name}"` (`frontend/src/views/SchemaListView.vue:187-192`, text in `locales/en.json:43`).
- The suite's `row_of` (`tests/work/features/steps/ui_steps.py:233-239`) looks for `get_by_role("cell", name=<schema name>, exact=True)`. The link's aria-label now gives the cell another accessible name, so nothing matches.

**Classification: test bug, triggered by a build change.**
- The link is the behaviour SIMPL-15837/AC3 and SIMPL-32790/AC3 ask for.
- The label contains the visible name, so it meets WCAG 2.5.3 (label in name).
- Step 45 could not flag it: it reviewed Gherkin only, and the UI steps were written in step 60.

**Two ways out:**
- In the suite, match the row by its visible text (`has_text`).
- In the build, drop the aria-label and keep the link. The sealed suite then passes again, with no change to what users can do.

The second fits a patch round on this build. The first should follow in the suite anyway.

**The 26 scenarios:**
- UI: accessibility: "The schema details page has no WCAG 2.1 AA violations"; "The new version form has no WCAG 2.1 AA violations".
- UI: create and new version:
  - "Create a new version of a resource description schema"
  - "The new version form has no schema type selection box"
  - "Create a new version of the federated search schema"
  - "The new version form has no version field"
  - "Front-end validation of the new version form -- @1.1" and "-- @1.2"
  - "An API error keeps the user on the new version form"
  - "A viewer cannot start the write actions"
- UI: revoke, download and validation messages:
  - "Revoke a published schema after confirming"
  - "Cancel in the revoke popup does nothing"
  - "Revoke shows only for published schemas and there is no Publish button"
  - "A failed revoke shows the error detail and changes nothing", rows @1.1 to @5.1
  - "Download the latest content of a schema"
  - "Download one version of a schema"
  - "A failed download shows the problem detail"
  - "A syntax error in a new version is shown in the form"
  - "A valid new version shows no validation error"
- UI: schema list and versions page: "The schema list shows one row per schema with its key columns"; "Clicking a schema name opens its details page with all versions"; "The versions page lists each version".

### Fix round (step 55)

- **Before the fix round:** 13 failed, 6 API and 7 UI, in 11 failure groups.
- **Fixed, and the rerun confirms it (5):**
  - The three Provider e-mail scenarios ("A new published resource description schema is announced to every Provider", "A new version is announced with its changelog", "A revoked schema is announced to every Provider"). The fix changed only the stub's participant data, not the D25 logic. No input fixes these addresses (see gap 3 in section 7).
  - "The schema list page has no WCAG 2.1 AA violations": the icon paging buttons now have names.
  - "A filter with no match shows the headers, an empty body and a no-results message": the paging controls are now hidden.
- **Left on purpose (3):** the three API scenarios above. The code writer's reasons are right in all three.
- **Claimed fixed but not yet verified (5):** the schema list columns, the name as a link, the versions page columns, the inline message on the file field (@1.2) and the details page button names. These scenarios now stop at the row lookup before reaching the fixed step.
- **Broken by the fix (21):** scenarios that passed before and now fail, all through the aria-label. "A viewer cannot start the write actions", "The new version form has no WCAG 2.1 AA violations" and the 19 revoke, download, new-version and validation scenarios listed above.
- **Net result:** failures went from 13 to 29, and passing criteria from 161 to 148 of 183.
- **Why the build's own checks missed it:** the code writer's browser checks (13 of 13) and axe check passed, but they find elements in other ways (test ids). Nothing in the build ran the sealed suite's lookups.

### Fuzz findings (9, no server error)

| Operation | Finding | Cause |
|---|---|---|
| POST /schemas | ST202, 400 "Invalid file extension." | A decision the fuzz list misses: D22 stage 1 and D55 step 4 (the upload must be a `.ttl` file). Contract gap: the OpenAPI does not state the rule. |
| POST /schemas/{schemaName}/versions | ST202, 400 "Invalid file extension." | Same as above. |
| POST /vocabularies | ST103, 404 | A decision the fuzz list misses: D2 (out of scope). Contract problem: the frozen OpenAPI includes operations this component does not serve. |
| GET /vocabularies | ST103, 404 | Same as above. |
| GET /schemas | ST108, `next` is null | Contract problem: the frozen OpenAPI types `next` as a non-null string, while D31 says null on the last page. The build's decided OpenAPI adds `nullable`, but the fuzzer ran against the frozen file. |
| PATCH /schemas/{schemaName} | ST205, Allow advertises GET | A decision the fuzz list misses: D16 adds GET /schemas/{schemaName}, which the frozen OpenAPI lacks. |
| GET /schemas/{schemaName}/{version} | ST202, 400 for a version containing `%3B` | Build choice: the HTTP firewall rejects an encoded `;` "because matrix parameters could slip past path-based role rules" (BUILD-LOG section 3). D48 says the version is looked up as given, which points to 404. No decision covers encoded reserved characters. **Spec gap** (section 7, gap 1). The choice is also missing from DEVIATIONS.md. |
| DELETE /webhooks/{webhookId} | ST103, 400 for an id containing `%3B` | Same firewall choice. Contract problem: the OpenAPI documents no 400 for this operation. |
| Stateful, POST /schemas with no body | ST202, 415 | A decision the fuzz list misses: D15 (not multipart gives 415). |

No fuzz finding is a confirmed build bug. Eight would disappear if `fuzz-known.yaml` named D2, D15, D16, D22/D55 and D31, or if the fuzzer used the decided OpenAPI.

## 4. Traceability

| Measure | Value |
|---|---|
| Live criteria with a passing scenario (all passing) | 148 of 206 (72 %) |
| Live criteria with a scenario | 183 of 206 (89 %) |
| Live criteria with code, per the build's TRACEABILITY.md | 197 of 206 (96 %), mapped at story level |

**Criteria with no code according to the build:**
- SIMPL-28815/AC1 to AC6 (out of scope, D2).
- SIMPL-24175/AC1 to AC3 (Tier 2, D52). The Tier 1 scenarios tagged with these criteria do pass.

**Criteria with no scenario (23), with COVERAGE.md's reasons:**
- **Withdrawn by a decision (7):** SIMPL-13357/AC3 (D3); SIMPL-20529/AC1, 20529/AC8, 20530/AC2 to AC4 and 31098/AC2 (D9).
- **Internal failure, left to component tests by D37 (5):** SIMPL-13357/AC6, 20528/AC2, 20529/AC9, 20534/AC2 and 32807/AC9.
- **Outcome in another component (3):** SIMPL-14701/AC1 and SIMPL-32436/AC1 and AC2 (D18, D2).
- **Not built upstream, out of scope (2):** SIMPL-13365/AC1 and AC2. TRACEABILITY.md still maps SIMPL-13365 to SchemaDetailView (section 7, gap 10).
- **Out of scope (6):** SIMPL-28815/AC1 to AC6 (D2).

**Criteria with nothing at all** (no scenario and no code): SIMPL-28815/AC1 to AC6.

Although 7 criteria are withdrawn by D3 or D9, the verification counts 0 as retired, so they still count as live (section 7, gap 9).

## 5. Quality of the build

### Quality targets

| Target (Q decision) | Target value | Measured | Verdict |
|---|---|---|---|
| none | - | - | Not measured. The decisions have no Q decisions, so there is no agreed number to check, no load test and no `load.json` (COVERAGE.md). The design review rates NFR-13 (a MUST) not met: QUALITY.md has no table of NFR targets with measured values or reasons. |

Measured without a target, for information:
- Clean stack start: 38 to 40 s.
- Fuzzing: 0 server errors in about 29,000 generated cases.
- The design load in `operations.md` is an estimate, not a measurement.

### Reuse

REUSE.md checks the catalogue entry by entry. What it reuses:
- Keycloak, Fuseki, Apprise
- the Spring Security resource server (no own token or crypto code)
- Jena for RDF, `simpl-semantic-validation-sdk`, `simpl-schema-versioning`
- Tika, spring-retry
- part of `@simpl/vue-components`

It does not use `simpl-http-client` (reasoned) or PostgreSQL and Kafka (excluded by the stack and D24).

70c verdicts on the REUSE rules:

| Rule | Verdict | Finding |
|---|---|---|
| REUSE-01 | met | No own token or crypto code. |
| REUSE-02 | partly | SPARQL updates and RDF triples are built by string concatenation. |
| REUSE-03 | met | Fuseki, Keycloak and Apprise are used as products. |
| REUSE-04 | partly | The event envelope is an own shape, not CloudEvents. D24 decides this. |
| REUSE-05 | partly | The upstream SHACL files of D19 are not reused. |
| REUSE-06 | met | Patterns are named in `design-notes.md`. |
| REUSE-07 | partly | REUSE.md leaves out the hand-built DefaultPropertyCheck and the hand-written SPARQL serialisation. |
| REUSE-09 | met | No vendored or patched framework code. |

One nuance on REUSE-05: BUILD-LOG section 2 does record that the D19 SHACL files are not in `input/`. So this is partly an input gap (section 7, gap 4), but REUSE.md and DEVIATIONS.md should say so too.

### Main 70c findings

The design review covered 153 rules. The five MUST rules not met are NFR-13, API-01, DATA-26, DATA-29 and OPS-37.

1. **Webhooks.** Any authenticated token can subscribe a webhook to any URL (`SecurityConfig.java:83-84`). The backend then calls it inside the write request, up to about 90 s. That is an SSRF path and a way to slow every write down.
   - `security.md`, DEVIATIONS.md and the chart all say "chosen by administrators". That is wrong.
   - The egress fix that `security.md` relies on is contradicted by the chart ("Egress stays open").
   - D28, D29 and dropping D46 accept the risk, but the documents understate it.
2. **D19.** `resources/shacl/` is empty. `DefaultPropertyCheck` is a hand-written structure check that matches local names.
3. **Unbounded resource use (NFR-05).**
   - `FusekiWebhookRepository.findAll` has no limit and runs on every event.
   - Delivery starts one virtual thread per subscription.
   - `ProviderDirectory` can hold up to 100,000 participants in memory.
4. **Process rules.** No CI pipeline (OPS-37), no NFR table (NFR-13), the restore was never tested (NFR-06), and Fuseki is a single point of failure.
5. **Data model.** No CDM or glossary ships with the API (API-01, DATA-29). The added Webhook entity is not in the CDM (DATA-26). `design-notes.md` gives the wrong `schemaType` values (DATA-28).

Two more MUST rules are only partly met:
- **OWT-A09:** 403 responses are probably not logged.
- **OWT-A10:** if a store call fails after the conditional update, the client gets 503 while the change is stored, and no event or e-mail is sent.

**Where 70c disagrees with the build's own documents.**
- **Rated lower than the build claims:**
  - the webhook exposure;
  - "SHACL: built none" and "SPARQL: query texts" in REUSE.md;
  - "subscriptions are few" (NFR-05);
  - DEVIATIONS.md claims ESLint, but there is no ESLint config;
  - `operations.md` reads as if backup and restore were verified, but only the dump was run.
- **Rated better than the build claims:** OWT-A07, ARCH-17 and OWT-A04 are partly met, not plain deviations.

### Own tests

- **Backend:** `mvnw verify`, 47 tests, JaCoCo line coverage 93.4 %. The build's own gate is 80 %.
- **UI:** 84 Vitest tests, 97.6 % of lines and 93.8 % of branches.
- **Engine coverage check:** not measured, because `quality.line_coverage_min` is not set.
- **Mutation score:** not measured.

### Deviations from the rules (DEVIATIONS.md)

- **Backed by a decision:**
  - OWA-API7, OWASP-11: no webhook allow list (D29)
  - OWT-A04, OWASP-03, ARCH-17, API-24, API-25: plain HTTP (D38)
  - SEC-12, SEC-13, OWT-A07: no gateway, mutual TLS or Tier 2 (D26, D52)
  - REUSE-04, BLG-async-*, ARCH-28, MACH-03: synchronous webhooks (D24)
  - DDD-09, API-20, API-50, API-52, and BLG-evo-object, BLG-col-paging, BLG-col-repres, BLG-col-embed, BLG-hyp-links, BLG-uri-format, BLG-doc-patch, BLG-cod-design, BLG-req-valid: frozen OpenAPI (D5)
  - API-46: two 404 problem types (D47)
  - BLG-jsn-null: `next` is null (D31)
  - DDD-06: Webhook class added (D24 to D29)
- **For other reasons:**
  - MSV-07, CODE-46, ARCH-34: no circuit breaker
  - ARCH-33: retries for webhooks only
  - BLG-trace-w3c, NFR-08: no `traceparent`
  - BLG-prf-lstmod: no conditional GET
  - NFR-05: GET /webhooks is not paged
  - NFR-09, CODE-55: no SonarQube run
  - CODE-21, CODE-52: no LogWrapper format
  - CODE-12, CODE-48: some HTTP clients built inside the class that uses them
  - UI CSP allows `'unsafe-inline'` styles; the UI bundle is about 2.9 MB
- **Stack items:** the stack check still matches 43 of 43, but DEVIATIONS.md lists:
  - keycloak-js;
  - extra backend libraries;
  - `java-jwt` declared but not used;
  - version overrides for security fixes;
  - Keycloak in `start-dev` mode.

### Scans

| Target | CRITICAL | HIGH | Build's SECURITY-SCAN.md |
|---|---|---|---|
| deps (backend pom) | 2 | 0 | Accepted: CVE-2026-47884 and CVE-2026-47890 in spring-webmvc 6.2.19. Fixed only in Spring Framework 7.0.9, which needs Boot 4. Not reachable: no XsltView, no SSE view fragments. |
| schema-manager-be image | 2 | 0 | Same two, accepted. |
| schema-manager-fe image | 0 | 0 | Clean. |
| apprise image | 0 | 52 | Accepted: 51 Debian packages with no fix published yet, and 1 setuptools finding from base-image metadata. Internal only. |
| keycloak 26.8.2 | 0 | 5 | Accepted: glibc (3), OpenJDK CA distrust, Guava. Local test identity provider only. |
| fuseki, stubs, mailpit | 0 | 0 | Clean. |

The independent scan matches the build's "after" counts exactly. The build fixed 17 HIGH and 8 CRITICAL in the backend dependencies, and 2 in Apprise.

**Semgrep:**
- 1 MEDIUM: `npm-missing-minimum-release-age` in `frontend/.npmrc`.
- 2 WARNING: `request-host-used` in the nginx template.

**gitleaks:** 2 findings, both in the generated `.env`. It holds random local values and is gitignored.

**New since the start of the cycle:** 0.

## 6. Technology stack, stability, acceptance, regressions

### Technology stack

`report/stack.md`: **Stack: matches**, 43 of 43 checks. The Spotless version mismatch found in the fix round (`${spotless.version}` against 2.44.5) was fixed. The check is observed, not blocking.

### Stability

There are no unstable scenarios. The rerun gave the same results in both modes: API 233 passed, 3 failed and 58 not in that mode; UI 18 passed, 26 failed.

### Acceptance

**Verdict: NOT GOOD ENOUGH.**

| Check | Blocking | Result | Detail |
|---|---|---|---|
| regressions | yes | met | 0 of 0 regression scenarios passed |
| server_errors | yes | met | 0 server errors, 9 other fuzz findings |
| criteria | yes | NOT MET | 148 of 183 live criteria with a scenario pass all their scenarios (80.9 %, minimum 90 %); 23 live criteria have no scenario |
| stack | observed | met | technology stack: stack: 43 of 43 checks match |
| coverage | observed | not measured | own line coverage: not checked (no quality.line_coverage_min: not checked) |
| interfaces | observed | met | interfaces: 0 errors in the stub lint and the outbound addresses (report/checks/final) |
| unstable | observed | met | 0 unstable scenarios |
| security | observed | met | Semgrep 3 (MEDIUM 1, WARNING 2); secrets 2; 0 new since the start of the cycle |

### Known issues

| Issue | Kind | Severity |
|---|---|---|
| 26 UI scenarios: the row lookup fails on the name link's aria-label (section 3) | Test bug, triggered by a fix-round change | - |
| "A missing required field ... @1.4" and "A new version without a file is rejected": the suite sends a non-multipart body | Test bug | - |
| "The list is ordered by name ascending": page and prefix assumptions | Test bug | - |
| Encoded `;` in a path gives 400 (fuzz, D48) | Spec gap; build deviation not in DEVIATIONS.md | low |
| Webhook subscribe open to any token; documents say administrators (70c) | Build bug (documentation and threat model) | medium |
| Store failure after commit gives 503 with no event or e-mail (70c, OWT-A10) | Build bug | medium |
| Unbounded webhook reads and threads, unbounded participant list (70c, NFR-05) | Build bug | medium |
| D19 check hand-built; upstream SHACL files absent and not recorded in REUSE or DEVIATIONS (70c) | Build bug (recording); spec gap (files not in input) | medium |
| 403 responses probably not logged (70c, OWT-A09) | Build bug | low |
| No CI pipeline, no NFR table, restore not tested (OPS-37, NFR-13, NFR-06) | Build bug (process) | low |
| Wrong `schemaType` values in `design-notes.md`; ESLint claimed but absent | Build bug (documentation) | low |
| 5 `@needs_internal_vocabulary` scenarios not run | Spec gap (INTERNAL_VOCABULARY_BASE, D42 stub) | - |
| 2 `@wip` scenarios not run | Environment (no health URL, no short-lived token client) | - |
| Provider addresses in the stubs are set by no input | Spec gap | - |

The 70c items are the design review's findings. No scenario shows them, and this report did not check them against the code.

### Regressions

The register has no REG id, so there are 0 regression scenarios: 0 passed, 0 failed, 0 not run. No REG id failed, and none lacks a scenario.

**Candidate regressions.** These build bugs were found and fixed in this run. They were not yet in the register.

| Candidate | Failing scenario (before the fix) | Right behaviour |
|---|---|---|
| 1 | UI: "Clicking a schema name opens its details page with all versions" | The name in the list is a link or button to the details page (SIMPL-15837/AC3, SIMPL-32790/AC3). Its accessible name should be the visible name, so lookups by name keep working. |
| 2 | UI: "The schema list shows one row per schema with its key columns" | The columns include "Latest Version" (SIMPL-15837/AC1, SIMPL-32790/AC1). |
| 3 | UI: "The versions page lists each version" | The columns include Schema type and Resource type (SIMPL-32787/AC1, SIMPL-13346/AC1). |
| 4 | UI: "A filter with no match shows the headers, an empty body and a no-results message" | Paging controls are hidden or disabled on an empty result (SIMPL-15837/AC5). |
| 5 | UI: "Front-end validation of the new version form -- @1.2" | Submit shows an inline message next to the empty file field (SIMPL-32808/AC4, D32). |
| 6 | UI: "The schema list page has no WCAG 2.1 AA violations" and "The schema details page has no WCAG 2.1 AA violations" | Icon-only paging buttons have an accessible name (axe `button-name`). These pages also failed WCAG 2.1 AA in run 2, so this is the strongest candidate. |
| 7, only if the owners answer gap 1 with 404 | Fuzz: GET /schemas/{schemaName}/{version} with `%3B` | 404 for a version that does not exist (D48). |

## 7. New spec gaps

These questions for the owners were not raised in steps 20 to 30. They go back into step 30 as findings `R-nnn`.

1. **Encoded reserved characters in paths.** Must a path segment with an encoded `;` (or another encoded reserved character) answer 400, as the build does for security, or 404 as D48 implies? If 400, the OpenAPI must list 400 for GET /schemas/{schemaName}/{version} and DELETE /webhooks/{webhookId}.
2. **Which contract to fuzz against.** The frozen OpenAPI conflicts with D2, D15, D16, D22/D55 and D31, and all 9 fuzz findings come from that. Should the decided OpenAPI (`backend/openapi/schema_openapi.yaml`) become the contract under `specs/`, or should these decisions be listed in `fuzz-known.yaml`?
3. **Stub participant data (D41).** No input fixes the participants and e-mail addresses the Identity Provider stub returns. The suite and the build each made their own, and the fix round aligned the build to the suite. Put the canned participants in the inputs.
4. **D19 shape files.** D19 says to copy the upstream SHACL files, but none is in `input/`. Provide them under `specs/reference/` with the eight namespace IRIs, or rewrite D19 as a description of the check.
5. **Vocabulary inputs.** Give the value of `INTERNAL_VOCABULARY_BASE`, and a way to register or deprecate a term in the D42 stub (the build profile publishes no port for it). Without these, 5 scenarios are not run and D51 is never tested.
6. **Webhook scope.** D28 lets any authenticated user subscribe, and D29 with D46 dropped means no target check. Restrict POST /webhooks to GA_SCHEMA_ADMIN, or add a minimal target check. Also set a cap on subscriptions, and on the total time a write may wait for delivery (D24).
7. **Store failure after the write.** If the conditional update succeeded but a later store call fails, what should the client get, and must the event and e-mail still go out? D54 and D37 do not say.
8. **Upper bound of pageSize.** The build serves values above 1000 as 1000 with no error. Should a value above the limit give 400?
9. **Retired criteria.** COVERAGE.md treats 7 criteria as withdrawn by D3 and D9, 3 as belonging to other components, and SIMPL-28815 as out of scope (D2). The verification still counts all of them as live (0 retired). Should step 30 record them as retired?
10. **SIMPL-13365.** COVERAGE.md calls it out of scope (not built upstream), while TRACEABILITY.md maps it to SchemaDetailView. Is it in scope?
11. **Build profile.** Add a health or readiness URL (NFR-07, MACH-08) and a client with short-lived tokens, so the two `@wip` scenarios can run.
12. **Accessibility level.** No decision sets one. WCAG 2.1 AA comes from the step 60 brief, and accessibility failed in both run 2 and run 3. Make it a decision.

The questions of step 45 (SUITE-REVIEW section 3, items 1 to 11, for example D24 against D12 on re-publishing and D30 against SIMPL-32790 on "Creation Date") are still open. They should go back too, if step 30 does not already hold them.

## 8. Compared with earlier runs

| Measure | Run 1 (28 Oct, by hand) | Run 1.2 (4 Nov) | Run 2 (10 Dec, baseline) | Run 3 |
|---|---|---|---|---|
| Own black-box suite | 291 of 291 API, 36 of 36 UI | 293 of 293 API | 311 passed, 8 failed, 9 not run, of 328 | 258 passed, 29 failed, 7 not run, of 294 |
| Criteria passing all scenarios | - | - | 171 of 188 (91.0 %) | 148 of 183 (80.9 %) |
| Fuzz | - | - | 0 server errors, 10 findings | 0 server errors, 9 findings |
| Technology stack | 5 of 43 | - | 32 of 43 | 43 of 43 |
| Unstable scenarios | - | - | 1 | 0 |
| Verdict | - | - | GOOD ENOUGH | NOT GOOD ENOUGH |

Run 3 is clearly better than run 2 on the stack (43 against 32 checks) and on stability (0 against 1 unstable). It is worse on the criteria bar, almost entirely through one suite lookup that a fix-round change set off.

The suites differ between runs: each run writes its own, and run 3's has 294 scenarios against 328. So scenario counts are not directly comparable. The accessibility of the list and details pages failed in both runs.

The next step from `acceptance.md` is a patch on this build (`./factory baseline`), at most 2 rounds per cycle. Dropping the aria-label on the name link is the smallest patch that should clear the criteria check. The suite fixes of section 3 should follow in the suite.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic).
