# Final report: Schema Manager, run 2 (simpl-open-schema-manager-run2)

Engine 85a8047. Build profile `schema-manager`, compose project `sm-factory-run2`. The run started on 9 Dec 2026 and the report was written on 10 Dec 2026.

## 1. In short

**What was built.** The run built a Schema Manager backend: Java 21, Spring Boot 3.5.14, Apache Jena 6.3.0, with Apache Jena Fuseki as the store. It also built a Vue 3 / PrimeVue UI served by nginx, and a compose stack with Keycloak, Mailpit, Apprise and HTTP stubs. The build ran in two sessions. The first stopped at about 00:37 when the agent hit its usage limit. The second, from 06:20, checked the first session's work, fixed what failed and wrote the missing reports (BUILD-LOG section 1, `RUN.json` step `write`).

**How it scored.**
- **Black-box suite:** 311 passed, 8 failed, 9 not run, of 328 scenarios.
  - API and store-down: 276 passed, 2 failed, 7 not run, of 285.
  - UI: 35 passed, 6 failed, 2 not run, of 43.
- **Fuzzing:** 0 server errors. There are 10 findings, all explained below.
- **Scans:** 2 CRITICAL remain in the component (spring-webmvc 6.2.19). The build accepted them with a reason.
- **Own tests:** backend line coverage 97.5%, UI line coverage 98.6%, mutation score 83%.

**What it means.**
- **Regressions do not block.** The register holds no REG id yet.
- **The technology stack check does block.** 11 of the 43 checks do not match, and no person-approved decision covers any of them. Ten are formal: exact pins inside the allowed ranges, and a Maven property the checker does not resolve. One is real: `@simpl/vue-components` is not used. Under the rules the run is not accepted until each mismatch is fixed or approved by a person.
- **The 8 failures have five causes:**
  - Three are build defects, all in the UI: one colour contrast problem that fails 4 scenarios, the new version form's inline validation, and the Resource Type column in the versions table.
  - One is a test bug: the e-mail order check compares timestamps as text. This is the one unstable scenario.
  - One is a decision that can be read two ways: D22, declared media type versus detected media type.
- **No API behaviour that the suite could run failed for a build reason.**

One caveat. The D19 default-properties check is hand-coded in the build, and the suite's "known-good" fixtures are guessed. Neither side had the upstream SHACL shape files. The 4 fixture scenarios pass, but that only shows the two guesses agree. It does not show conformance to upstream (step 45 SR-01, 70c finding 5).

## 2. Results

### Scenarios, overall

311 passed, 8 failed, 9 not run, of 328. One of the 8 failures is the unstable scenario: it passed in the first run and failed in the rerun, and it counts as failed.

### Per feature

| Feature | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| The suite's known-good schema files are accepted (D19, D20) | 4 | 0 | 0 | 4 |
| List of schemas (GET /schemas) | 19 | 0 | 0 | 19 |
| Version history of a schema (GET versions) | 18 | 0 | 0 | 18 |
| Create a schema (POST /schemas) | 30 | 0 | 0 | 30 |
| New version of a schema (POST versions) | 18 | 0 | 0 | 18 |
| Schema definition of the latest version and of a given version | 18 | 0 | 0 | 18 |
| Revoke a schema (PATCH /schemas/{schemaName}) | 16 | 0 | 0 | 16 |
| Status of a schema after create, new version and revoke (D13) | 14 | 0 | 0 | 14 |
| Validation of schema definitions on create and new version | 21 | 1 | 5 | 27 |
| Order of checks on schema writes (D55) | 9 | 0 | 0 | 9 |
| Authentication and roles (D26, D27) | 36 | 0 | 1 | 37 |
| Webhook subscriptions | 27 | 0 | 0 | 27 |
| Schema events delivered to subscribers (D24, D43) | 15 | 0 | 0 | 15 |
| Provider notifications by e-mail (D25, D41) | 10 | 1 | 1 | 12 |
| HTTP conventions of the API | 12 | 0 | 0 | 12 |
| Concurrent writes in one scope (D54) | 4 | 0 | 0 | 4 |
| A backend whose store cannot be reached | 5 | 0 | 0 | 5 |
| UI: accessibility of the main pages | 0 | 4 | 0 | 4 |
| UI: revoke, downloads and validation messages | 16 | 0 | 2 | 18 |
| UI: create a schema and create a new version | 11 | 1 | 0 | 12 |
| UI: list of schemas and version history | 8 | 1 | 0 | 9 |

### Per tag kind

A scenario can carry several kinds of tag, so the rows overlap.

| Tag kind | Passed | Failed | Not run | Total |
|---|---|---|---|---|
| UI scenarios | 35 | 6 | 2 | 43 |
| API and store-down scenarios | 276 | 2 | 7 | 285 |
| Tagged with a criterion (`@AC_`) | 168 | 2 | 6 | 176 |
| Tagged with a decision (`@D`) | 303 | 4 | 9 | 316 |
| Tagged with a rule | 74 | 4 | 1 | 79 |
| `@negative` | 193 | 2 | 6 | 201 |
| `@serial` | 90 | 1 | 1 | 92 |
| `@internal-vocabulary` | 0 | 0 | 5 | 5 |
| `@provider-addresses` | 0 | 0 | 1 | 1 |
| `@wip` | 0 | 0 | 3 | 3 |

### Why 9 scenarios did not run

- **5 `@internal-vocabulary` scenarios.** `08_validation.feature:88`, `:98` and `:126`, and the two outline rows at `ui_revoke_download_messages.feature:125` and `:126`. They are skipped because `INTERNAL_VOCABULARY_BASE` was not set. This follows step 45 SR-02. The build's INTERFACES.md names the base, but the orchestrator did not pass it on. So the semantic-error path has no black-box result. The build covers it with unit tests only (BUILD-LOG section 7).
- **1 `@provider-addresses` scenario.** "Every Provider and no other participant gets the e-mail of each event" (`13_provider_notifications.feature:108`). The Provider addresses were not set. This follows step 45 SR-09.
- **3 `@wip` scenarios.** They wait for owner answers on D51, D42 and D23, and on the expired-token case of D26.

### Criteria

There are 206 live criteria. The verifier counts 0 as retired by a decision.

| Measure | Criteria |
|---|---|
| With at least one scenario | 188 (91%) |
| With every scenario passing | 171 (83%) |
| With at least one passing scenario | 178 |

The 17 criteria that have a scenario but are not all passing:

- **Failed:**
  - SIMPL-13346/AC1
  - SIMPL-32787/AC1
  - SIMPL-13358/AC2
  - SIMPL-32808/AC4
- **Only skipped scenarios:**
  - SIMPL-14797/AC1 and AC2
  - SIMPL-22407/AC3 and AC4
  - SIMPL-24174/AC1 and AC2
- **Some scenarios skipped:**
  - SIMPL-14709/AC1
  - SIMPL-14712/AC1
  - SIMPL-14791/AC1
  - SIMPL-22407/AC1
  - SIMPL-33694/AC1, AC2 and AC3

### Decisions

There are 55 decisions.

| Measure | Decisions |
|---|---|
| With a scenario | 46 |
| With every scenario passing | 34 |

- **Without a scenario (9):** D1, D2, D36, D38, D39, D40, D45, D46, D50. These are scope, environment and dropped decisions.
- **Not all passing because of a failure (7):** D7, D11, D22, D25, D30, D31, D32.
- **Not all passing only because scenarios were skipped (5):** D23, D26, D41, D42, D51.

### Rules

15 rules are tested. NFR-10 has 0 passed, 4 failed, 0 not run, of 4. OWASP-08 has 16 passed, 0 failed, 1 not run, of 17. The other 13 rules pass every scenario.

## 3. Failures

### Failing scenarios

**1. "A .ttl upload sent with a media type that is not text is rejected before the syntax check"** (`08_validation.feature:200`, D22)
- **What happened:** the file part was sent as `application/octet-stream` with Turtle content. The test expected 400 "Media type check error: ". The build answered 201.
- **Why:** the build detects the media type from the content and the file name with Apache Tika (`UploadCheck`). It ignores the declared part type. Upstream does exactly the same (`ValidatorUtil.validateFileExtAndMediaType`, Tika `DefaultDetector`).
- **Verdict:** D22 step (1) says "a .ttl file of a text type" and does not say whether "type" means the declared type or the detected type. The decision is ambiguous, so this is a spec gap. The build follows upstream, and the suite read the decision the other way.
- **Step 45:** step 45 asked for this scenario (SR-20) and the test writer added it. Step 45 did not raise the ambiguity.
- **Question for the owner:** is it the declared part type, the detected content type, or both? See section 7, item 1.

**2. "A schema stored as REVOKED gets the published e-mail followed by the revoked e-mail"** (`13_provider_notifications.feature:36`, D25, D7)
- **What happened:** it passed in the first run. In the rerun it failed with: data.provider got 'SIMPL Schema Revoked' before 'SIMPL New Schema Published'.
- **Why:** the build sends both e-mails in order in one task (`ProviderNotifier.schemaCreated`). The test compares Mailpit's `Created` timestamps as text. Mailpit drops trailing zeros. In the rerun the published e-mail arrived at `07:05:02.8Z` and the revoked one at `07:05:02.82Z`. That is the right order, but `"…02.8Z"` sorts after `"…02.82Z"` as text. The running Mailpit holds 651 published and revoked pairs and none is out of order by time.
- **Verdict:** a test bug.
- **Step 45:** step 45 flagged the earlier order check as too weak (SR-10). The test writer's fix (per-recipient compare) brought in the text comparison.
- **Fix:** parse the timestamps before comparing them.

**3 to 6. Four accessibility scenarios fail on one cause** (`ui_accessibility.feature:7`, `:14`, `:21`, `:27`; NFR-10)
- The scenarios are "The schemas list page / The details page of a schema / The create schema form / The new version form meets WCAG 2.1 AA".
- **Why:** on each page, axe finds the PrimeVue primary button with white text on `#10b981`, a contrast of 2.53:1. WCAG 2.1 AA needs 4.5:1. The buttons are "New schema", "New version", "Create schema" and "Create version".
- **Verdict:** a build bug. The build did not run an audit tool (QUALITY.md, NFR-10 "not measured"). It used the default PrimeVue theme instead of the Simpl components.

**7. "The new version form validates its fields inline"** (`ui_schema_forms.feature:100`; SIMPL-32808/AC4, SIMPL-13358/AC2, D32)
- **What happened:** no inline message appeared next to the empty changelog field.
- **Why:** `NewVersionView.vue` shows the messages only after a submit attempt (`attempted && errors.changelog`). The submit button stays enabled until then. `CreateSchemaView.vue` uses the same pattern.
- **Verdict:** a build bug. SIMPL-32808/AC4 is clear: "When I leave the changelog blank, or do not upload a file. Then the UI shall display inline validation error messages ... And the form submission button shall be disabled". D32 confirms that inline messages are wanted. Only the exact moment (on leaving the field or on first submit) is not decided; see section 7, item 3.

**8. "The details page lists the versions of a schema"** (`ui_schema_list.feature:74`; SIMPL-13346/AC1, SIMPL-32787/AC1, D11, D30, D31)
- **What happened:** the table has Version, Schema Type, Creation Date, Changelog and Actions. Resource Type is missing.
- **Verdict:** a build bug that comes from a reading gap. SIMPL-32787/AC1 lists ResourceType. D11 removes only the Status column and D30 only the Creator column. The build's TRACEABILITY.md (SIMPL-13346/AC1) cites D11 and D30 for its columns but also dropped Resource Type. The schema's resourceType is known on the details page.
- **Smaller gap:** version items carry no resourceType (D30 owner question). See section 7, item 4.

### Fuzz findings

Source: `fuzz-summary.md`. Schemathesis made 30 examples per operation with seed 1, against the input contract `specs/api/schema_openapi.yaml`. There were 10 findings, 0 explained by `fuzz-known.yaml`, and 0 server errors.

| Operation and check | Cause | Verdict |
|---|---|---|
| POST /schemas, ST202 400 "Invalid file extension." | D22 step (1): an upload that is not `.ttl` gets 400. The contract types the file as plain binary with no extension or media type rule. | Decided behaviour. The fuzz list misses D22, and the contract does not state the rule (contract problem). |
| POST /schemas/{schemaName}/versions, ST202 400 "Invalid file extension." | Same as above (D22). | Same. |
| POST /vocabularies, ST103 404 | D2: the /vocabularies operations are out of scope and not built. | The fuzz list misses D2. The input contract still declares the operations (D2 owner question). |
| POST /vocabularies, ST204 404 | Same (D2). | Same. |
| GET /vocabularies, ST103 404 | Same (D2). | Same. |
| GET /schemas, ST108 "null is not of type string" | `next` is null on the last page (D31). The contract's own description says so, but its type is `string` and it is not nullable. | Contract problem. The fuzz list also misses D31. |
| GET /schemas/{schemaName}/{version}, ST202 400 "The request URL is not acceptable." | The path `/schemas/MrCELe6/%3B%C2%B7%C3%9D%22` (encoded `;`) is rejected by the Spring Security firewall. D48 says any version value that does not exist gives 404, and the contract sets no pattern on `version`. | The build differs from D48 (build bug), unless the owners decide that the firewall may reject such URLs. See section 7, item 5. |
| PATCH /schemas/{schemaName}, ST205 Allow header mismatch on 405 | The build answers OPTIONS with 405 and `Allow: GET, PATCH`. GET on this path is added by D16 and is missing from the input contract (BUILD-LOG gap 8). | Contract problem in the input OpenAPI. The fuzz list misses D16. |
| DELETE /webhooks/{webhookId}, ST103 400 "The request URL is not acceptable." | The path `/webhooks/%C3%A68_%23_%25…` (encoded `#` and `%`) is rejected by the firewall. D29 gives 404 for an unknown id, and the contract declares no 400 for DELETE. | Build differs from D29 (build bug), or a decision is missing on firewall rejections; same question as GET version (section 7, item 5). Contract problem: no 400 declared. |
| Stateful tests, ST202 415 | D55 step (2) checks the request media type first. The stateful link sent no multipart body. | Decided behaviour. The fuzz list misses D55. |

The build's own Schemathesis run (SECURITY-SCAN.md) reported 8 findings over 1118 cases, with no 5xx. It did not see the two firewall 400s with seed 1, but its earlier attempt had one ("a URL with an encoded semicolon").

## 4. Traceability

There are 206 live criteria.

| Measure | Criteria | Share |
|---|---|---|
| With every scenario passing | 171 | 83% |
| With at least one passing scenario | 178 | 86% |
| With a scenario at all | 188 | 91% |
| With code, according to the build's TRACEABILITY.md | 188 | 91% |

The build lists every live criterion. It marks 18 as "Not implemented" or "Out of scope".

**17 criteria have neither a scenario nor code.** Each has a reason in COVERAGE.md and TRACEABILITY.md:

- **Withdrawn by D3:** SIMPL-13357/AC3.
- **Withdrawn by D9:** SIMPL-20529/AC1 and AC8, SIMPL-20530/AC2 and AC3, SIMPL-31098/AC2.
- **Out of scope by D1:** SIMPL-13365/AC1 and AC2. The UI has a version download anyway, under D35.
- **Out of scope by D18:** SIMPL-14701/AC1, SIMPL-32436/AC1 and AC2.
- **Out of scope by D2:** SIMPL-28815/AC1 to AC6.

**Two mismatches between the suite and the build:**

- **SIMPL-13357/AC5.** It has no scenario: COVERAGE.md treats it as withdrawn by D3. The build keeps the missing-changelog part, with code and a unit test.
- **SIMPL-20530/AC4.** It has a passing UI scenario, a revoke error. The build reads it as a publish error and marks it "Not implemented: D9". One of the two readings is wrong. The owners should say which.

**Retired criteria are not recorded.** The decisions withdraw 8 criteria (D3, D9), but the verifier counts 0 as retired. These criteria therefore count as live without a scenario. If D3 and D9 were recorded as retirements, coverage by scenario would rise accordingly.

**Some covered criteria are not proven here.**
- By D37, five criteria belong to component tests: SIMPL-20528/AC2, SIMPL-20534/AC2, SIMPL-13357/AC6, SIMPL-32807/AC9 and SIMPL-20529/AC9. The store-down scenarios pass, but they are extra checks only. They cannot prove that nothing was stored.
- BUILD-LOG section 7 lists criteria that are implemented but have no test in the build's own suite. Examples are the UI revoke errors 400, 404, 406 and 500 (SIMPL-13361/AC3 to AC6) and the absence of e-mail after a failed write (SIMPL-14712/AC2, SIMPL-14791/AC2).

## 5. Quality of the build

### Quality targets

No `Q` decision exists, so step 70 skipped the load test (`load.json`: "no Q decision with a response time or throughput target"). The build set the rule defaults as its own targets and measured them itself (QUALITY.md). None of these was measured independently by step 70, except accessibility.

| Target (source) | Target | Measured | Verdict |
|---|---|---|---|
| Response time and throughput (no Q decision) | none decided | not measured by step 70 | Not measured (NFR-13: no Q decision) |
| Read latency (build default, NFR-02/03) | p95 below 500 ms at 8 clients | p95: GET /schemas 102 ms, GET latest 82 ms, GET versions 68 ms; 0 5xx (build's own load script) | Met by the build's own measure. Not verified. |
| Write latency (build default) | p95 below 2 s | p95: POST /schemas 314 ms, POST versions 274 ms (build) | Met by the build's own measure. 70c notes that a few slow webhook receivers can push a write past the 60 s nginx timeout. |
| Accessibility (NFR-10) | WCAG 2.1 AA | axe in step 60: 4 pages fail colour contrast (2.53:1) | Not met |
| Availability (build default, NFR-06) | 99.5% per month | not measured | Not measured (local stack, NFR-13) |
| RTO / RPO (NFR-06) | 15 min / 24 h | backup and restore tested once by the build; nothing schedules a backup, and `backups/` is empty (70c) | Partly. The RPO has no scheduled backup behind it. |
| Server errors under fuzzing | none | 0 (step 70 and the build's 1118 cases) | Met |
| Own line coverage | no `quality.line_coverage_min` (report/coverage.md) | backend 97.5% line, 87.7% branch; UI 98.6% line | Not checked by the orchestrator. Build gate 80% passed. |

### Reuse

REUSE.md lists the products reused:

- Keycloak; Spring Security resource server; Fuseki; Jena (RIOT, ARQ, SHACL).
- `simpl-semantic-validation-sdk` 1.0.1-SNAPSHOT.45 and `simpl-schema-versioning`.
- Tika; Spring Retry; Apprise; Mailpit; Actuator and Micrometer.

Built instead of reused:

- The D19 default-properties check, because no upstream shape files were available.
- The in-process write lock (D54).
- Stubs for the Identity Provider, the Authentication Provider and the Vocabulary Manager.

Not used, with a reason:

- `simpl-http-client` and `@simpl/vue-components`, which are not on a public registry.
- The catalogue's Spring Cloud Gateway.

The 70c verdicts on REUSE:

| Rule | Verdict |
|---|---|
| REUSE-01 | met |
| REUSE-02 | partly: URLs are built by hand in three places |
| REUSE-03 | met |
| REUSE-04 | partly: the webhook envelope is not CloudEvents, as D24 decides |
| REUSE-05 | partly: OpenBao and the circuit-breaker entries are not addressed |
| REUSE-06 | partly: an in-JVM lock instead of a store-side conditional update; no circuit breaker; "Bulkhead" overstated |
| REUSE-07 | partly: hand-built URL handling is omitted |
| REUSE-09 | met |

### Design review (70c)

70c reviewed 153 rules.

| Level | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| MUST | 21 | 20 | 7 | 4 |
| SHOULD | 46 | 27 | 13 | 15 |

MUST rules not met: OWT-A04, API-01, ARCH-07, DATA-26, DATA-29, OPS-37, OWASP-05.

Main findings:

1. **Only one replica can run (ARCH-07).** The build says Fuseki has no conditional insert. 70c disagrees: a guarded SPARQL `INSERT ... WHERE { FILTER NOT EXISTS {...} }` is one transaction. So the single replica is a design choice, not a store limit.
2. **Webhook delivery is synchronous (D24) and any authenticated caller can subscribe without a cap.** Slow receivers can push writes past the 60 s nginx timeout. Without an allow list there is an SSRF opening (D46 was dropped).
3. **Thin protection against slow or failing dependencies.** There is no circuit breaker (CODE-46, ARCH-34), no read timeout on Fuseki updates, and retry only on webhooks.
4. **No CDM ships with the decided OpenAPI** (API-01, DATA-26, DATA-29). There is also no logical model and no threat model (SEC-01, OWASP-05).
5. **Self-reported claims that do not hold:**
   - Trace propagation is claimed, but there is no `micrometer-tracing`.
   - The correlation id reaches only webhook receivers (MSV-09).
   - A "Dependencies" table cited in TRACEABILITY does not exist.
   - Audit logs lack the actor (OWT-A09).
   - CODE-11 is claimed, but five collaborators are concrete classes.
   - There is no scheduled backup behind the RPO.

70c was more lenient than the build on MACH-07 (partly) and on D26 (the role-table option is allowed).

### Deviations the build declared (DEVIATIONS.md)

**Rules:**
- ARCH-07 (one replica)
- NFR-04 and OWT-A07 (no rate limit or lockout; left to the gateway, D26)
- OWA-API7 and OWASP-11 (no allow list for webhook URLs; D29, D46 dropped)
- OWT-A04, OWASP-03 and ARCH-17 (no TLS, no encryption at rest)
- OWT-A03, OPS-06, OPS-33, OPS-35 and OPS-37 (no CI pipeline)
- OWASP-07 (2 CRITICAL left open)
- MACH-07 (test credentials in the stack)
- BLG-col-repres and BLG-rep-struct
- a 405 problem type that the contract does not have

**Decisions:**
- D26: the token is validated in the component.
- D38: host ports from the build profile.
- D41: real Apprise in front of Mailpit.
- D54: in-process lock.
- D23: SDK 1.0.1-SNAPSHOT.45 instead of 1.0.2-SNAPSHOT.61.

**Not declared but not met, according to 70c:**
- CODE-46 and ARCH-34
- API-01, DATA-26 and DATA-29
- SEC-01 and OWASP-05
- SEC-15 and SEC-22
- API-35
- OWT-A09
- ARCH-22
- the D19 implementation (hand-coded instead of the SHACL shape files)

### Own tests

- Backend: 113 tests, line 97.5%, branch 87.7%.
- Mutation score (PIT, domain and validation): 83% (125 of 150 killed), test strength 94%.
- UI: 77 Vitest tests, line 98.6%.
- No static analysis server and no linter ran. Only formatters (Spotless, Prettier) and vue-tsc.

### Scans

Trivy, run independently by step 70: `scan-summary.md` compared with the build's SECURITY-SCAN.md.

| Target | CRITICAL | HIGH | Build's account |
|---|---|---|---|
| deps | 2 | 0 | Matches. CVE-2026-47884 and CVE-2026-47890 in spring-webmvc 6.2.19. Fixed only in Spring Framework 7.0.9, which needs Spring Boot 4, while the stack fixes 3.5.14. The build judges them not reachable (no XsltView, no SSE fragments). Accepted with a reason; a stack decision is needed to fix them. |
| schema-manager-be 2.0.0 | 2 | 0 | Matches: the same two CVEs. |
| schema-manager-fe 2.0.0 | 0 | 0 | Matches (fixed: 26 HIGH and 1 CRITICAL before). |
| fuseki 6.3.0 | 0 | 0 | Matches (fixed: 12 HIGH before). |
| stubs 1 | 0 | 0 | Matches (fixed: 22 HIGH before). |
| mailpit 1 | 0 | 0 | Matches (fixed: 7 HIGH before). |
| apprise 1 | 0 | 52 | The build reports 54, per package: 15 distinct ids with no fixed Debian package, plus a stale setuptools record. This is test infrastructure and is not exposed on a host port. The small difference in count is not explained. |
| keycloak 26.8.2 | 0 | 2 | Matches. Guava and OpenJDK, no fixed image. Test identity provider. |

## 6. Technology stack, stability and regressions

### Technology stack (`report/stack.md`)

**11 of 43 checks do not match. No person-approved decision covers any of them, so each one blocks acceptance like a regression.**

| Check | Expected | Found | Assessment |
|---|---|---|---|
| backend formatter spotless-maven-plugin | 2.44.5 | `${spotless.version}` | The property is 2.44.5 (pom.xml line 43). The checker does not resolve Maven properties. Formal mismatch; needs an engine fix or an approval. |
| vue | ^3.5.44 | 3.5.47 | Pinned inside the range. DEVIATIONS cites OWT-A03 (pin versions). No decision. |
| vue-router | ^4.5.1 | 4.6.5 | Same. |
| pinia | ^3.0.3 | 3.0.4 | Same. |
| vue-i18n | ^11.4.16 | 11.4.27 | Same. |
| primevue | ^4.3.9 | 4.5.5 | Same. |
| tailwindcss | ^4.3.2 | 4.3.5 | Same. |
| vitest | ^4.0.2 | 4.1.12 | Same. |
| vite | ^8.3.8 | 8.4.2 | Same. |
| typescript | ~5.8.0 | 5.8.3 | Same. |
| @simpl/vue-components | ^2.31.0 | missing | A real mismatch. The registry cannot be reached from the build, as in run 1. PrimeVue is used instead. It is also the likely root of the colour contrast failure. No decision allows it. |

The other 32 checks match: backend parent, Java, Simpl libraries, required libraries, no Flyway, and the repository layout of both repos.

### Stability

There is one unstable scenario: "A schema stored as REVOKED gets the published e-mail followed by the revoked e-mail". It passed in the first run and failed in the rerun, and it counts as failed. **The likely cause is the test, not the build.** The step compares Mailpit timestamps as text. The real times show the right order (section 3, failure 2).

### Regressions

**Acceptance: not blocked by regressions.** Every live regression has a scenario and passed.

The register holds no REG id. Regression scenarios: 0 passed, 0 failed, 0 not run, of 0. No REG id failed and none is without a scenario.

### Candidate regressions

These are build bugs from section 3 that are not yet in the register:

| Candidate | Failing scenario | Right behaviour | Criteria and decisions |
|---|---|---|---|
| 1 | "The details page lists the versions of a schema" (`ui_schema_list.feature:74`) | The versions table shows a Resource Type column, holding the schema's resourceType, next to Version, Schema Type, Creation Date and Latest Change. It has no Status and no Creator column. | SIMPL-13346/AC1, SIMPL-32787/AC1, D11, D30 |
| 2 | "The new version form validates its fields inline" (`ui_schema_forms.feature:100`) | Leaving the changelog blank or choosing no file shows inline messages next to those fields. Submit stays disabled until they are corrected. The create form should behave the same way. | SIMPL-32808/AC4, SIMPL-13358/AC2, D32 |
| 3 | The four "... meets WCAG 2.1 AA" scenarios (`ui_accessibility.feature:7`, `:14`, `:21`, `:27`) | Every text and background pair, including the primary button, has a contrast of at least 4.5:1. | NFR-10 |
| 4 | Fuzz: GET /schemas/{schemaName}/{version} and DELETE /webhooks/{webhookId} with encoded `;`, `#` or `%` | Per D48 and D29, an unknown version or id gives 404, not a firewall 400. **Hold this one until the owners answer section 7, item 5.** If they allow the firewall 400, retire it and declare 400 in the contract. | D48, D29 |

## 7. New spec gaps

These questions were not raised in steps 20 to 30. They go back into step 30 as findings `R-nnn`.

1. **D22, upload media type.** Does "a .ttl file of a text type" mean the declared part media type, the media type detected from the content, or both? Upstream detects from the content and the name, and ignores the declared type.
2. **D41 and D38 against the build profile.** D41 has the harness stub Apprise. The profile uses Mailpit as the mail stub. D38 puts the backend at 8080 and the UI at 4200; the profile uses 8296 and 4533. Please amend D41 and D38 so that one source holds the environment. Step 45 raised the D41 part as its question 3.
3. **D32, when inline messages appear.** On leaving a field, or on the first submit? Is the submit button disabled before the first attempt? SIMPL-32808/AC4 and SIMPL-13358/AC2 suggest on leaving the field, with submit disabled.
4. **D30 and SIMPL-32787/AC1, the Resource Type column.** Confirm that the versions table keeps Resource Type and takes it from the schema. Version items carry no resourceType.
5. **Malformed URLs.** May the service reject paths with encoded `;`, `%`, `#` or similar characters with 400 at the security layer, before D48 and D29 apply 404? If yes, add 400 to DELETE /webhooks/{webhookId} in the contract.
6. **Contract fixes from fuzzing:**
   - declare `next` as nullable;
   - give the `version` path parameter a pattern, or state that it has none;
   - add GET /schemas/{schemaName} (D16) to the input contract;
   - state the `.ttl` rule on the file parts (D22);
   - mark or remove the /vocabularies operations (D2).
7. **405 problem type.** The contract has no 405 and no type for it. The build uses `urn:problem-type:simpl:methodNotAllowed`. Should OPTIONS get 405?
8. **D40 against D6, test isolation.** D40 asks each scenario for "its own resource type", but D6 allows only Data, Application and Infrastructure. How should tests isolate the one-published rule of D7 and D53? Is `DATA` the same scope as `Data`? Step 45 raised this as its question 10.
9. **Undecided UI texts.** The success messages after create and after a new version, a network failure, a time-out and an expired session. The build chose its own texts (`src/i18n/en.ts`).
10. **Stories against D32.** SIMPL-32790 has its own text for a 403 list load, and SIMPL-32800 goes to the detail page after create. D32 decides otherwise. Please align the stories with D32.
11. **D23, SDK version.** The owner question names 1.0.2-SNAPSHOT.61; only 1.0.1-SNAPSHOT.45 was available. Which version is required? Add it to the technology stack.
12. **D19, shape files.** Put the upstream SHACL shape files, or one known-good resource description, into the inputs. Both the build and the suite guessed the namespaces and the sub-shape properties. Step 45 raised this as SR-01; it is still open.
13. **D54, the store-side mechanism.** Prescribe a conditional SPARQL update with a confirming read, so the service can run more than one replica (ARCH-07). Raised by 70c.
14. **D24 against ARCH-28 and NFR-05.** Synchronous fan-out has no cap on the number of subscriptions and no bound on delivery time. Decide a cap and a bound, or an asynchronous outbox, and align the proxy timeouts. Also record whether the SSRF risk left by dropping D46 is accepted. Raised by 70c.
15. **Quality targets.** No `Q` decision exists. Please give response time, throughput and availability targets, so step 70 can run a load test (NFR-13).
16. **Technology stack: ranges against pins.** OWT-A03 asks for pinned versions. The technology stack gives ranges, and the checker compares the declared text. Is an exact version inside the range compliant? If so, record it once as a decision.
17. **`@simpl/vue-components`.** Give the factory access to the Simpl package registry, or decide on an approved replacement and its theme. The replacement must meet WCAG 2.1 AA.
18. **Webhook event contract (MACH-03).** The D24 event payload has no contract: no `callbacks` or `webhooks` section in the OpenAPI.
19. **Withdrawn criteria.** D3 and D9 withdraw SIMPL-13357/AC3 and AC5, SIMPL-20529/AC1 and AC8, SIMPL-20530/AC2 and AC3, and SIMPL-31098/AC2. The verifier records 0 retired criteria. Should these be formal retirements? And is SIMPL-20530/AC4 a publish error (withdrawn) or a revoke error (live)?

## 8. Compared with earlier runs

`RUN.json` names two earlier runs:

- **Run 1 (28 Oct 2026, by hand, before the engine).** Own suite: 291 API scenarios passed, 0 failed, of 291; 36 UI scenarios passed, 0 failed, of 36. Technology stack recorded as "5 of 43".
- **Run 1.2 (4 Nov 2026).** 293 API scenarios passed, 0 failed, of 293. PSO suite: 23 passed, 4 failed, of 27. The register explains the 4 as decisions taken differently, out-of-scope operations and scenarios PSO marks `@bug`.

**Run 2** (this run): 311 passed, 8 failed, 9 not run, of 328. API and store-down: 276 passed, 2 failed, 7 not run, of 285. UI: 35 passed, 6 failed, 2 not run, of 43. Technology stack: 32 of 43 checks match.

The suites are not the same, so the pass rates are not directly comparable:
- Run 2's suite was written fresh from 55 decisions and reviewed by step 45.
- It adds an axe accessibility check, e-mail order checks and checks of webhook timing.
- It skips 9 scenarios that wait for owner input.

The UI failures are new findings from stricter checks. They are not known regressions, because the register was empty. The stack check improved, from "5 of 43" to 32 matching, but it still blocks acceptance.

## AI use

Added by the engine (pipeline/run.py), not by an agent. Classification provisional, to confirm against the AI@EC risk-level guidance.

- EU AI Act tier of the system built: minimal
- Data level fed to AI: 1 (Publicly available (PA))
- Providers: anthropic-api (external-corporate)
- Models used by the agent steps: default
- Confirmed by: nobody yet
- Last human eye: this report and the build are AI output until a person has checked them (CNECT condition 6).

© European Union 2026. Some content was created using Claude Code (Anthropic).
