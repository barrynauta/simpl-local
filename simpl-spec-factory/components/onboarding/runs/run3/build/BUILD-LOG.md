# Build log

Run 3 of the Onboarding component, code writer, 4 Dec 2026. Headless: no owner could be asked, so every open point
was decided here and is listed below.

## Steps

1. Read the decisions (D1 to D76, E1 to E7, Q1 to Q8), the 132 stories, the decided OpenAPI files, the BP03A
   process, the CDM, `rules.json`, `reuse-catalogue.yaml` and `build.yaml`. Wrote a UI digest
   (`docs/ui-requirements-digest.md`) with the routes and strings of the UI stories.
2. Backend: Spring Boot 4.1.3, Java 21, JdbcClient and Flyway on PostgreSQL 16, Spring Security resource server,
   resilience4j, ShedLock, EU DSS for eIDAS, Tika for the media type list. Route table from the decided contract so
   404 and 405 come before authentication.
3. Test assets: openssl test PKI (CA, localhost certificate for the https stub, eIDAS signer and trust list), a
   realm generator for Keycloak, a DSS based signer for the valid and tampered eIDAS documents, WireMock mappings.
4. Stack: compose project `ob-factory-run3`, health checks on every service, socat sidecars for D60, a second
   backend and UI with the eIDAS switch off, a store-down backend behind a profile.
5. First live run, then fixes (below), then own tests, Schemathesis, Trivy, docs, a clean start, smoke.
6. The UI was built in parallel by a second agent from the same inputs and the digest, then checked with a headless
   browser for applicant1, notary1, manager1, other1 and eidas1.

## Fix iterations (8)

1. Compile and run of the eIDAS check: DSS needed `dss-validation`, `dss-diagnostic-jaxb` and `dss-policy-jaxb`.
2. Stub image: the WireMock alpine image has no arm64 build; switched to the multi-arch tag and a wget health check.
3. First API probe: a null organisation filter crashed the request search (NullPointerException in the LIKE helper),
   and the Keycloak admin API refused the service account (Keycloak 26.8 wants the `kc-admin-api` scope on admin
   tokens, and `view-realm` to list role members for the notary mails).
4. Schemathesis round 1: 17 server errors. A `multipart/form-data` Content-Type without a boundary and query strings
   with an empty parameter name reached the framework parsers. The guard filter now parses query strings itself and
   hides a Content-Type on operations without a body. Blank `sort` values are ignored.
5. Schemathesis round 2: a page number larger than a long answered 400; any page number from 0 is now valid (D64).
6. Smoke test: it picked a template with an automatic approval rule, so the notary never saw the request; it now
   prefers a template without rules. Its status name and a missing document template `name` were fixed too.
7. Trivy: derived images for PostgreSQL, Mailpit, socat and WireMock with package upgrades; `gosu` removed from
   WireMock and PostgreSQL.
8. Formatting: Spotless (Palantir) on the Java code and Prettier on the UI; Prettier's `semi: false` broke a
   two-statement inline handler in a Vue template, so the UI uses semicolons.

## Spec gaps found (new in this run)

1. Keycloak 26.8 requires the `kc-admin-api` client scope and `view-realm` for the calls D71 and D72 need; D72 does
   not list them.
2. The eIDAS document format is not defined anywhere. The build uses a JAdES signed JSON document (flattened
   serialisation) with person type and attribute list, checked against a PEM trust list.
3. The notary must see whether an eIDAS document passed the signature check, but no schema has a field for it. The
   build adds a read-only `signatureVerified` to documents.
4. The Security Attributes Provider catalogue format is not defined. The build accepts an array of codes or of
   objects with `code`, at the top level or under `content` or `items`.
5. D14 says a user with no role may create a request, but `GET /onboardingProcedureTemplates` allows only T2IAA_M
   and APPLICANT, so a new user cannot preview the template before creating. The build follows the contract; the UI
   offers the four participant types without the preview.
6. The contract does not say what a body `id` that differs from the path id means. The build answers 400.
7. `PUT .../validationRules` in the decided OpenAPI has an example array that Schemathesis cannot generate from
   ("Cannot generate an array with 1 demanded elements"): a schema error in the contract, not in the build.
8. A notary mail is also sent when a request is approved automatically; no story says whether the notary wants it.
9. D52 (replace the whole rule set) and SIMPL-24263 (a used rule may be deleted) are both honoured: executions keep
   their snapshot, so deleting a used rule is safe.
10. The order in which `fetchEidasAttributes` should run relative to submit is open; the build allows it while the
    request is IN_PROGRESS.
11. The UI digest's composite rule side menu (SIMPL-8500/AC4) is built inline.

## Assumptions

- Evaluation timeout in the stack is PT30S (production default PT15M, Q3), so the stuck job can be observed.
- The applicant gets the APPLICANT role through the Keycloak group `applicants` (D72); the role reaches the next
  token, so clients refresh the token after the first create.
- Mail subjects are plain text; bodies are HTML escaped.
