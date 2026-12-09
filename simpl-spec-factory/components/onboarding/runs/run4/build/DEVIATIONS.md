# Deviations

Everything in this build that does not follow the inputs, 9 Dec 2026. Sources: `docs/rules-audit.md` (all 405
rules classified), `TRACEABILITY.md` (78 decisions, 141 stories), the security section of `docs/architecture.md`
(threat model), `SECURITY-SCAN.md`, and choices made during the build where the inputs left room.

Summary:

| Area | Count |
|---|---|
| Rules not followed (MUST / SHOULD / MAY) | 31 / 77 / 1 |
| Decision overrides rule | 63 |
| Decisions partly implemented or not implementable as written | 2 (D7, D15) |
| Stories partly implemented | 1 (SIMPL-22677) |
| Threat model rows with status gap, owner or partial | 12 of 20 rows (see section 4) |
| Open HIGH/CRITICAL scan findings | 164 (third-party images; SECURITY-SCAN.md) |

## 1. Rules of input/rules.json not followed

| id | level | rule (short) | why not | what would be needed |
|---|---|---|---|---|
| OWT-A03 | MUST | Dependencies are pinned, listed in a software bill of materials, and scanned for known vulnerabilities in... | Dependencies are pinned, SBOMs are in work/sbom and SECURITY-SCAN.md records a Trivy scan, but no pipeline runs the scan and blocks on HIGH findings. | A CI job that runs Trivy and fails on HIGH/CRITICAL. |
| API-08 | MUST | No path ends with a slash. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no path ends with '/' | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-34 | MUST | info.version is present in the OpenAPI definition. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: info.version present in all three files | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-59 | MUST | Every enum value matches the parameter's declared type. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: enum values match types | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-61 | MUST | Every path parameter has 'required: true'. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: path parameters are required | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| CODE-01 | MUST | Java code is formatted with Spotless using the Palantir Java format. | No Spotless plugin in backend/pom.xml. | Add spotless-maven-plugin with palantirJavaFormat. |
| CODE-03 | MUST | Angular code is linted with ESLint through angular-eslint. | No ESLint or angular-eslint in ui/package.json. | Add angular-eslint and a lint script. |
| CODE-04 | MUST | The ESLint configuration for Angular extends the angular-eslint 'all' configuration. | No ESLint configuration in ui/. | eslint.config with @angular-eslint 'all' and template 'all'. |
| CODE-10 | MUST | Code is unit-testable and reaches high unit-test coverage. | Backend: JaCoCo line coverage 79.7% with a 0.70 gate. UI: 79 vitest tests but no coverage report or threshold. | Enable vitest coverage (v8/istanbul) with a threshold for the UI. |
| CODE-11 | MUST | Classes depend on interfaces or abstractions, not on concrete implementations of their collaborators. | Services depend on concrete classes (Clients, Http, KeycloakAdmin, Notifier, ServiceToken, BusinessLog); no interfaces for collaborators other than Spring Data repositories. | Introduce ports (interfaces) for outgoing clients and notifier; inject the interfaces. |
| CODE-12 | MUST | Dependencies are supplied to classes through dependency injection, not created inside them. | No Semgrep or ArchUnit configured in work/ (pom.xml, ui/package.json). Manual check passes: constructor injection throughout; only 'new TransactionTemplate(tm)' inside Jobs. | Add an ArchUnit test for injection rules. |
| CODE-13 | MUST | Code complies with the coding standards of section 1 (formatter and linter for its technology). | Formatter and linter checks of CODE-01 to CODE-05 are not configured. | Configure Spotless and angular-eslint. |
| CODE-18 | MUST | Long statements are broken up. | No formatter line length and no Sonar cognitive complexity check. | Spotless plus Sonar or Checkstyle. |
| CODE-19 | MUST | Whitespace is used to aid readability. | No formatter check (CODE-01, CODE-05). | Spotless and Prettier checks. |
| CODE-22 | MUST | Every log statement uses one of the levels Trace, Debug, Info, Warning, Error or Fatal. | No Semgrep configured in work/ (pom.xml, ui/package.json). Manual check passes: SLF4J standard levels only. | Semgrep rule in the build. |
| CODE-37 | MUST | Resources are released in a finally block or with try-with-resources. | No Sonar configured in work/ (pom.xml, ui/package.json). Manual check passes: JDBC connection in Jobs uses try-with-resources. | Sonar java:S2095 in the build. |
| CODE-39 | MUST | Every exception a public method throws is documented with @throws in its Javadoc. | No @throws tag anywhere in backend/src/main (0 occurrences) and no Checkstyle. | Document thrown exceptions; Checkstyle JavadocMethod validateThrows. |
| CODE-40 | MUST | Catch clauses are ordered from most specific to most general. | No Sonar configured in work/ (pom.xml, ui/package.json). Manual check passes: catch order compiles; broad catch (RuntimeException) used in clients. | Sonar java:S1181. |
| CODE-41 | MUST | No catch block discards an exception without handling, rethrowing or logging it. | No Sonar configured in work/ (pom.xml, ui/package.json). Manual check passes: no empty catch found; IllegalArgumentException in decorate() is handled. | Sonar java:S108, java:S1166. |
| CODE-42 | MUST | No catch block both logs an exception and rethrows it. | No Sonar configured in work/ (pom.xml, ui/package.json). Manual check passes: no log-and-rethrow found. | Sonar java:S2139. |
| CODE-54 | MUST | Every code contribution follows the documented guidelines for formatting, naming, modular design, error... | Formatting and lint parts of the guidelines are not applied (CODE-01 to CODE-04, CODE-39). | Configure the formatter, linters and Javadoc rules. |
| OPS-06 | MUST | Code is merged to main only when the SAST quality gate passes. | No CI pipeline in work/ (no .gitlab-ci.yml), so no blocking SAST gate. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-33 | MUST | The pipeline runs linters, formatter checks and static analysis. | No CI pipeline in work/ (no .gitlab-ci.yml), so no lint, format and static analysis jobs. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-35 | MUST | Guideline violations block the merge automatically (pre-commit hook, CI job or merge gate). | No CI pipeline in work/ (no .gitlab-ci.yml), so no blocking lint and format gate. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-37 | MUST | Guideline enforcement is in the pipeline from the first pipeline version of the component. | No CI pipeline in work/ (no .gitlab-ci.yml), so no guideline enforcement from the first pipeline. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OWASP-01 | MUST | The component complies with the OWASP Top Ten. | Not all of OWASP-02 to OWASP-11 are met (see OWASP-04, -05, -06, -07, -09 below; -02, -08, -10, -11 overridden). | Close the listed gaps. |
| OWASP-03 | MUST | Sensitive data is protected with sound cryptography in transit and at rest (secure data storage). | No Semgrep crypto rules configured in work/ (pom.xml, ui/package.json). Manual check passes: no own crypto or hard-coded keys; TLS outside the component (E5). | Semgrep in the build. |
| OWASP-04 | MUST | All untrusted input is validated and never reaches an interpreter (SQL, LDAP, OS, template) without... | No SAST configured in work/ (pom.xml, ui/package.json). Manual check passes: JPA parameterised queries, manual validation in Checks (no Bean Validation dependency). | SAST job (Semgrep or GitLab SAST). |
| OWASP-06 | MUST | The component ships with secure defaults: no default credentials, no unneeded features, hardened headers... | No Polaris, Trivy config scan or DAST configured in work/ (pom.xml, ui/package.json). Manual check passes: non-root images, healthchecks, nosniff/CSP/X-Frame-Options, actuator limited to health; Keycloak runs start-dev with admin/admin in the test stack. | Trivy config scan and a DAST run (ZAP). |
| OWASP-07 | MUST | No dependency or base image has known vulnerabilities above the agreed threshold. | SECURITY-SCAN.md records the scans: own images and work/ have 0 HIGH/CRITICAL; 164 remain in Keycloak 26.4.7 (9 CRITICAL) and the gateway 3.0.5, both fixed by the build profile, and in Apprise (no Debian fix yet). | IAA upgrades Keycloak and rebuilds the gateway image; a newer Apprise base. |
| OWASP-09 | MUST | Code, dependencies, images and data received are integrity checked; no unsafe deserialisation of untrusted... | No Semgrep (unsafe deserialisation) configured in work/ (pom.xml, ui/package.json). Manual check passes: images pinned by digest, lock files present, Jackson into records only. | Semgrep rule; dependency verification in CI. |
| MSV-11 | SHOULD | Changes to an API stay backward compatible within a major version, checked by contract tests from the... | No consumer-driven contract tests in work/. | Add contract tests (for example Pact or spec-based response validation) from the UI and IdP consumer side. |
| REUSE-02 | SHOULD | Standard formats (JSON, XML, RDF, CSV, dates and times, URIs, multipart) are read and written with... | service/Base58.java is a hand-written Base58 codec for credential ids; traceparent is parsed with a regex. | Use a library Base58 codec (or record why not); consider OpenTelemetry/Micrometer tracing for W3C trace context. |
| REUSE-08 | SHOULD | Reused libraries and images are mainstream and maintained: a release in the last 12 months, a licence... | The vulnerability scan is recorded (SECURITY-SCAN.md), but there is no licence check of the SBOMs; Keycloak 26.4.7 keeps known CRITICAL findings (reason recorded). | A licence check of the SBOMs (for example Trivy --scanners license). |
| NFR-09 | SHOULD | Maintainability is measured: own test line coverage at least the project's target (default 80%), a... | JaCoCo is configured (79.7%, gate 0.70), but there is no mutation testing (PIT), no static analyser and no complexity limit. Q6 dropped the targets, not the measuring. | Add PIT, SpotBugs or Semgrep (and ESLint for the UI) to the build; state a method complexity limit. |
| NFR-10 | SHOULD | The user interface meets WCAG 2.1 level AA (as EN 301 549 asks for public services in the EU). | No accessibility checks (no axe or WCAG checks in ui/e2e, no a11y package). | Add @axe-core/playwright checks per main page and record the manual review. |
| BLG-doc-refdata | SHOULD | `doc` and `refData` resources: [[doc-resource,doc resource]] The OpenAPI description and other API... | The OpenAPI is served at /v1/openapi/onboarding-v1.yaml, not under a 'doc' resource. This is a build choice. | Also serve it under /v1/doc/openapi.yaml (or record the reason). |
| API-04 | SHOULD | The REST API specification uses OpenAPI 3.0.x. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: openapi is 3.0.1 | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-06 | SHOULD | Every literal path segment is lowerCamelCase. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: all literal path segments are lowerCamelCase | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-07 | SHOULD | Every query parameter name is lowerCamelCase. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: query names page, size, sort, filter, label, search | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-09 | SHOULD | No path segment ends with a file extension such as .json or .xml. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no API path has a file extension | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-13 | SHOULD | Every JSON property name is lowerCamelCase. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: all property names are lowerCamelCase | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-14 | SHOULD | Abbreviations inside property names are written with only the first letter capitalised (for example... | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no two consecutive capitals | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-16 | SHOULD | No property name contains an underscore, hyphen or dot. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no '_', '-' or '.' in property names | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-17 | SHOULD | No property name starts with a digit. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no property starts with a digit | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-18 | SHOULD | No property name is or contains a generic term such as 'info', 'information' or 'data'. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no info/information/data property names | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-20 | SHOULD | Property names do not repeat the name of the enclosing object (for example 'name' inside 'Employer', not... | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no repeated parent names found | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-21 | SHOULD | Every request body and response in the OpenAPI file has at least one example under 'examples'. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: every request body and response has an example | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-23 | SHOULD | Every HTTP header name is Kebab-Case with each word capitalised (for example 'Content-Type'). | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no header parameters declared | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-24 | SHOULD | Each API URI follows https://host/pathPrefix/apiName/v{majorVersion}/resources. | No Spectral configured in work/. Manual check also fails: servers.url is https://localhost:8084/v1, no apiName segment before the version (published contract, D65). | Spectral rule in the build; ask the API owners to add the apiName segment. |
| API-26 | SHOULD | The apiName path segments are lowerCamelCase. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: segments are lowerCamelCase | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-27 | SHOULD | The major version in the URI is an integer starting at 1 (v1, v2, ...). | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: v1 and v2 | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-29 | SHOULD | No resource name contains an ownership word such as 'own' or 'my', unless the word is part of a technical... | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: no 'my' or 'own' segments | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-31 | SHOULD | info.version contains a major and a minor number, and optionally a patch number. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: 1.7.2, 2.2.2, 1.0.0 | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-32 | SHOULD | The base URL carries only the major version (v1), never the minor or patch number. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: only /v1 and /tier1/v2 | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-35 | SHOULD | REST client code sends an Accept header on every request. | Only 1 of 8 outgoing RestClient calls sets Accept (Clients.validate). createParticipant, assignIdentityAttributes, eIDAS user info, Keycloak admin, ServiceToken and Notifier do not. | Set a default Accept header in Http.client() for every outgoing call. |
| API-40 | SHOULD | Every security scheme used is defined under components/securitySchemes. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: all used schemes defined | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-41 | SHOULD | Every operation is covered by a 'security' section at root or operation level. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: root security present in all files | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-42 | SHOULD | info.license names 'European Union Public License (EUPL) 1.2' with the EUPL 1.2 URL given in the guideline. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: EUPL 1.2 name and URL present | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-43 | SHOULD | info.contact has name 'Simpl Programme', email 'cnect-simpl@ec.europa.eu' and url... | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: contact name, email and url match | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-45 | SHOULD | Every error response body is an RFC 9457 problem detail (media type application/problem+json). | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: code answers application/problem+json from GlobalExceptionHandler | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-48 | SHOULD | info.description is present and not empty. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: info.description present | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-52 | SHOULD | Identifier path parameters are named 'id' or 'code', prefixed with the resource type only when several... | No Spectral configured in work/. Manual check also fails: path parameters are prefixed (onboardingRequestId, mimeTypeId) even where only one identifier is in the path (published contract, D65). | Spectral rule; owners rename parameters. |
| API-53 | SHOULD | Each search query parameter has the same name as the matching property in the response representation. | No comparison script in work/. Manual check fails: query parameters 'filter', 'search' and 'label' match no response property. | Script in the build; owners align parameter names. |
| API-56 | SHOULD | Every parameter declares name, in, and either schema or content. | No Spectral or OpenAPI linter (openapi-generator runs with --skip-validate-spec) configured in work/ (pom.xml, ui/package.json). Manual check passes: parameters declare name, in and schema | Add Spectral (oas3 ruleset plus the project's custom rules) to the build. |
| API-57 | SHOULD | Every parameter has a description. | No Spectral configured in work/. Manual check also fails: 11 of 49 parameters in onboarding-v1.yaml have no description. | Spectral rule; owners add descriptions. |
| CODE-07 | SHOULD | Methods stay within the maximum line count. | No Sonar or Checkstyle; no method length limit set. RequestService.java is 824 lines. | Checkstyle MethodLength (or Sonar) with an agreed limit. |
| CODE-08 | SHOULD | A block of code repeated in several places is extracted into a method. | No Sonar or PMD CPD configured. | Add PMD CPD or Sonar duplication check. |
| CODE-21 | SHOULD | Logging uses the framework and format described on the Log4J wrapper page. | Logging uses Logback with an own JsonLineFormatter, not the framework of the Log4J wrapper page. | Adopt the Simpl Log4J wrapper, or record why not in REUSE.md. |
| CODE-23 | SHOULD | Trace level is not used; Debug is used instead. | No Semgrep configured in work/ (pom.xml, ui/package.json). Manual check passes: no trace-level calls. | Semgrep rule in the build. |
| CODE-31 | SHOULD | No log statement writes sensitive data such as secrets, tokens or credentials. | No Semgrep configured in work/ (pom.xml, ui/package.json). Manual check passes: no token, password or secret is logged. | Semgrep rule in the build. |
| CODE-33 | SHOULD | Code uses the shared exception-handling framework's base exception hierarchy. | Own ApiException and DependencyException; the shared Simpl exception framework is not used. | Extend the shared base exception, or record why not. |
| CODE-38 | SHOULD | Code throws specific exceptions, not generic ones such as Exception or RuntimeException. | No Sonar configured in work/. Manual check also fails: ServiceToken throws IllegalStateException; Clients throws RestClientException for an invalid answer. | Specific exceptions; Sonar java:S112. |
| CODE-43 | SHOULD | The component uses one system-wide exception class that extends RuntimeException, not a class per... | No ArchUnit configured in work/. Manual check also fails: two application exceptions extend RuntimeException (ApiException, DependencyException). | One system-wide exception class; ArchUnit rule. |
| CODE-44 | SHOULD | The exception type is given by an error code enum, one enum per error category, not by free-text messages. | ApiException carries an HttpStatus and free text, not an error code enum. | Introduce an error code enum per category. |
| CODE-47 | SHOULD | All data source access goes through DAO (repository) classes. | No ArchUnit configured in work/. Manual check also fails: Jobs uses the JDBC DataSource directly for advisory locks, outside the repository package. | Move lock SQL into a repository; ArchUnit rule. |
| CODE-49 | SHOULD | Environment-specific configuration is supplied at runtime, not hard-coded, so the same build runs in every... | No Semgrep or gitleaks configured in work/. Manual check also fails: code reads all hosts from env, but compose.yml carries default client secrets (KEYCLOAK_CLIENT_SECRET, NOTARY_CLIENT_SECRET) as fallbacks. | Remove secret defaults from compose (use an .env not committed); add gitleaks. |
| CODE-55 | SHOULD | Every language and framework used in a component has documented formatting and lint rules. | Java has no formatter or linter config. UI has .editorconfig and .prettierrc but Prettier is not installed and no linter exists. | Add Spotless (Java), Prettier and angular-eslint (UI). |
| ARCH-08 | SHOULD | The component's specification is open and free of proprietary claims. | No LICENSE file in work/ (the OpenAPI info.license names EUPL 1.2). | Add an EUPL 1.2 LICENSE file. |
| ARCH-13 | SHOULD | The component's documentation describes how it interoperates with participants, without assuming a... | docs/architecture.md describes the services Onboarding calls, but not how a participant's own systems interoperate with Onboarding beyond the UI and the tier 1 API. | An integration note for participants (API use without the UI, credential download). |
| ARCH-15 | SHOULD | The component scales horizontally by adding replicas. | No test runs two replicas. The design is stateless and jobs use advisory locks, but this is unproven. | Test with two backend replicas behind the gateway. |
| ARCH-22 | SHOULD | Every deployed service is registered and discoverable in the service registry or catalogue, visible to... | No service registry or catalogue description in work/. | Describe the service for the catalogue. |
| ARCH-24 | SHOULD | Each service can be built and deployed on its own. | Own image and compose service, but no own pipeline (no CI file in work/). | Add a CI pipeline per service. |
| ARCH-29 | SHOULD | Each request is self-contained; the service keeps no session state between requests. | No test sends consecutive requests to different replicas. | Two-replica test. |
| ARCH-35 | SHOULD | When a dependency fails, the component keeps offering the functions that do not need it. | No failure-injection test that stops one dependency and checks unrelated operations (store-down backend tests the store only). | Test with the IdP stub down: reference and template reads still work. |
| DATA-03 | SHOULD | A Physical Data Model (PDM) exists for a component that persists data. | No PDM. | Add a PDM derived from V1__schema.sql. |
| DATA-17 | SHOULD | The LDM is a UML class diagram. | No LDM exists (DATA-02), so its form cannot be checked. | Write the LDM to this rule. |
| DATA-18 | SHOULD | LDM attributes are shown on each class and named in snake_case. | No LDM exists (DATA-02), so its form cannot be checked. | Write the LDM to this rule. |
| DATA-19 | SHOULD | LDM attributes have logical data types and each class declares its candidate keys. | No LDM exists (DATA-02), so its form cannot be checked. | Write the LDM to this rule. |
| DATA-20 | SHOULD | LDM associations show multiplicities. | No LDM exists (DATA-02), so its form cannot be checked. | Write the LDM to this rule. |
| DATA-21 | SHOULD | Many-to-many associations that carry their own data are resolved into association classes. | No LDM exists (DATA-02), so its form cannot be checked. | Write the LDM to this rule. |
| DATA-22 | SHOULD | The PDM is a UML class diagram with one class per table. | No PDM exists (DATA-03), so its form cannot be checked. | Write the PDM to this rule. |
| DATA-23 | SHOULD | PDM columns are attributes with physical database types. | No PDM exists (DATA-03), so its form cannot be checked. | Write the PDM to this rule. |
| DATA-24 | SHOULD | The PDM shows primary and foreign keys. | No PDM exists (DATA-03), so its form cannot be checked. | Write the PDM to this rule. |
| DATA-25 | SHOULD | The PDM declares indexes and other access structures where relevant. | No PDM exists (DATA-03), so its form cannot be checked. | Write the PDM to this rule. |
| OPS-05 | SHOULD | The pipeline runs SAST on every commit and merge. | No CI pipeline in work/ (no .gitlab-ci.yml), so no SAST job. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-07 | SHOULD | The pipeline runs SCA (dependency scanning) on every commit and merge. | No CI pipeline in work/ (no .gitlab-ci.yml), so no SCA job. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-08 | SHOULD | The pipeline scans container images on every branch, commit and merge. | No CI pipeline in work/ (no .gitlab-ci.yml), so no container scanning job. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-11 | SHOULD | Sensitive runtime data is stored in Kubernetes Secrets or Vault, not in plain configuration. | Credentials are passed as environment variables, but compose.yml commits default client secrets; no gitleaks. | Move secrets out of committed files; add gitleaks. |
| OPS-12 | SHOULD | Pipeline secrets are held in an external secret store such as Vault, not in the repository. | No CI pipeline in work/ (no .gitlab-ci.yml), so no pipeline secret handling. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-14 | SHOULD | Container images are scanned before they are deployed. | No CI pipeline in work/ (no .gitlab-ci.yml), so no image scan before deploy. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-15 | SHOULD | Every released artefact (jar, image, Helm chart) has a Semantic Versioning version. | pom version 1.7.2-run4 is SemVer, but images are tagged ':local' and there is no chart. | Tag images with the SemVer version. |
| OPS-23 | SHOULD | The pipeline runs the unit tests on every build. | No CI pipeline in work/ (no .gitlab-ci.yml), so no unit test job. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-24 | SHOULD | The pipeline runs Sonar static code analysis. | No CI pipeline in work/ (no .gitlab-ci.yml), so no Sonar job. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-25 | SHOULD | The pipeline builds the container image and pushes it to the GitLab container registry. | No CI pipeline in work/ (no .gitlab-ci.yml), so no image build and push job. | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OPS-26 | SHOULD | The pipeline produces an SBOM for the image. | No CI pipeline in work/ (no .gitlab-ci.yml), so no SBOM job (SBOMs in work/sbom were made outside a pipeline). | Add a .gitlab-ci.yml with this job, blocking where the rule says so. |
| OWASP-12 | SHOULD | The pipeline runs automated security scanning. | No CI pipeline, so no automated security scanning. | Security scanning job in CI. |
| UX-02 | SHOULD | UI adherence is measured with usability testing, user feedback and evaluations. | No usability test record. | Usability test per UI release. |
| CODE-02 | MAY | The Maven build runs the Spotless check. | No spotless:check bound to a build phase, no CI. | Bind spotless:check to verify; run it in CI. |


## 2. Decision overrides rule

| id | level | decision | how |
|---|---|---|---|
| DDD-06 | MUST | D65 | Build serves the published OpenAPI unchanged; its schema names differ from the CDM (Document vs OnboardingDocument, Comment vs OnboardingComment, OnboardingValidationRule vs ValidationRule, OnboardingApplicant vs ApplicantUser). Fix belongs to the API owners. |
| DDD-09 | MUST | D65 | Published contract names the identity 'id' in schemas and 'onboardingRequestId' / 'onboardingProcedureTemplateId' in paths. Contract kept as published. |
| MSV-06 | MUST | D23 | D23 was dropped in favour of upstream behaviour: framework default timeouts plus explicit connect/read timeouts, no retries; an unreachable dependency answers 503, an HTTP error passes on its own status. Behaviour is defined by the decision, not by the rule's timeout/retry/backoff set. |
| MSV-08 | MUST | D17, D70 | Approval runs status change, IdP create and SAP assign without compensation (D17 settled as upstream, D70 dropped). A failure after IdP create can leave a participant behind. |
| OWT-A04 | MUST | E5 | TLS is terminated outside the component (E5); all stack-internal calls use http. Secrets come from the environment and no own crypto is used. |
| OWT-A05 | MUST | D16, D25, D31 | Input is checked by hand in Checks/services, JPA queries are parameterised and the UI shows text by interpolation. By decision there are no length or array limits beyond the OpenAPI (D16 dropped), free text is stored as sent (D25 amended) and unknown properties are ignored (D31 dropped). |
| OWT-A07 | MUST | E2 (build profile) | The backend decodes the bearer token without checking signature, issuer, audience or expiry; the Tier 1 gateway validates tokens (build profile stack.backend, E2 changed O45). |
| OWT-A08 | MUST | D69 | No signature check of the eIDAS document (D69 dropped). Images are pinned by digest. |
| OWT-A09 | MUST | D29 | Business log carries only the four SIMPL-32181/31516 events; no access-denied or admin-change security events (D29 settled: no extra security events). |
| OWT-A10 | MUST | D17, D70, E2 | No compensation of a half-done approval (D17, D70 dropped). The backend trusts the gateway for authentication (E2), so it does not fail closed on a forged token if reached directly. |
| OWA-API7 | MUST | D22 | validationUri accepts http and https with any host; no allow list, by the amended D22 ('no allow list'). Redirects are not followed (Http.java). |
| NFR-02 | MUST | Q1 to Q8 | All quality targets were dropped ('No quality target: no project NFR gives one'). |
| NFR-04 | MUST | D16, Q3 | Limits only as the OpenAPI and stories give them (D16, Q3 dropped): body 16 MiB and document 10 MiB answer 413; no page-size maximum, no array limits, no rate limit in the component. |
| NFR-06 | MUST | Q4 | Availability, RTO, RPO and backup were dropped by Q4. No backup or restore procedure exists. |
| NFR-13 | MUST | Q1 to Q8 | No NFR with a target remains, so there is nothing to measure. |
| BLG-evo-object | MUST | D65 | Published responses with a bare top-level array: GET /participantTypes, /onboardingStatus, /mimeTypes/supported, validation rule and identity attribute lists. |
| BLG-prf-embed | MUST | D65 | Documents, comments and identity attributes are inline in the request representation, not in an 'embedded' object. |
| BLG-col-repres | MUST | D65 | Page responses use 'content' with full objects, no 'items' with 'href'. |
| BLG-col-embed | MUST | D65 | Full items are returned inline, not under 'embedded'. |
| BLG-lng-task | MUST | D9 | Submit answers 200 with the request (D9); the evaluation is tracked by the request status, not by a task resource with 202. |
| ARCH-17 | MUST | E2, E5 | Encryption in transit is outside the component (E5), access control by the gateway (E2); documents are stored unencrypted in PostgreSQL. |
| ARCH-19 | MUST | Q4 | Availability and backup targets dropped. |
| OWASP-02 | MUST | E2 (build profile) | Ownership is enforced in the backend (404 for another applicant's request); role checks are only in the gateway. |
| OWASP-08 | MUST | E2 (build profile) | No custom password handling; token validation is the gateway's. |
| OWASP-10 | MUST | D29 | No security events in the business log (D29 settled). |
| OWASP-11 | MUST | D22 | validationUri has no allow list by the amended D22. |
| DDD-08 | SHOULD | D65 | Published attribute names differ from the CDM (organization vs OrganisationName, mandatory boolean vs Necessity). Contract kept as published. |
| MSV-07 | SHOULD | D23 | No circuit breaker or bulkhead by decision (D23 dropped). Only the worker pool is bounded. |
| MSV-10 | SHOULD | D56, D30 | Structured JSON logs are written; no metrics endpoint by decision (D56 settled: no metrics, D30 amended). |
| OWA-API8 | SHOULD | D65 | Config is secure (CORS none by default, nosniff, no-store, error details hidden), but the published OpenAPI states no CORS or header rules. Contract kept as published. |
| NFR-03 | SHOULD | Q1, Q2 | Response time and throughput targets dropped, so no load test. |
| NFR-05 | SHOULD | D16, Q3 | No page-size maximum (D16 dropped) and no CPU limits in compose (Q3 dropped). Worker pool and DB pool are bounded; containers have mem_limit. |
| NFR-08 | SHOULD | D56, Q8 | Structured logs with trace id and trace propagation are in place; metrics per operation were dropped (D56: no metrics endpoint). |
| NFR-12 | SHOULD | Q5 | Design load and scaling statement dropped by Q5. The service is stateless and jobs use advisory locks, but nothing states the load. |
| SOA-05 | SHOULD | D23, D65 | Operations without a dependency do not call one; the contract does not say which operations depend on what (published contract, D65) and dependency behaviour is as D23 (dropped). |
| BLG-uri-format | SHOULD | D65 | Published servers are https://localhost:808x/v1 with no apiName segment. Contract kept as published. |
| BLG-oas-doc | SHOULD | D65 | 11 of 49 parameters in onboarding-v1.yaml have no description. Contract kept as published. |
| BLG-oas-comp | SHOULD | D65 | onboarding-tier1-v2.yaml redefines schemas of onboarding-v1.yaml (OnboardingRequest, Document, Comment, MimeType and others). |
| BLG-oas-reuse | SHOULD | D65 | Each published file is self-contained; no shared referenced files. |
| BLG-req-valid | SHOULD | D31 | Unknown body properties are ignored, as upstream (D31 dropped). |
| BLG-prb-defaul | SHOULD | D65 | Most operations declare 401, 403 and 500 without a problem+json content (only 15 error responses carry content). Runtime answers are problem+json. |
| BLG-hlth-res | SHOULD | D30, E5 | Health is the Spring actuator (/actuator/health/...) outside the contract, as D30 settled. |
| BLG-hyp-links | SHOULD | D65 | No href links in the published representations. |
| BLG-col-name | SHOULD | D65 | Collection /onboardingStatus is singular. Contract kept as published. |
| BLG-cod-design | SHOULD | D65 | Code values are UPPER_SNAKE_CASE (IN_PROGRESS, DATA_PROVIDER), as in the published contract and the CDM. |
| BLG-doc-patch | SHOULD | D65 | PATCH operations take application/json bodies, not JSON Merge Patch. |
| API-02 | SHOULD | D65 | Published schemas redefine business types locally rather than referencing the CDM. |
| API-10 | SHOULD | D65 | Collection /onboardingStatus is singular; /mimeTypes/supported is not a plural noun. Contract kept as published. |
| API-25 | SHOULD | E5 | TLS is terminated outside the component (E5); the stack runs plain http internally and on localhost. |
| API-44 | SHOULD | D23, D17 | An HTTP error from a dependency passes on its own status (D23 and D17 as upstream), so a server-side dependency failure can answer 4xx. |
| API-49 | SHOULD | D65 | info.description is technical ('OpenAPI definition for the Onboarding component of the SIMPL project'), not a business purpose. |
| API-51 | SHOULD | D65 | Reference properties are named after the target identifier (participantId, credentialId). |
| API-54 | SHOULD | D65 | No identifier schema types; ids are inline 'string, format uuid'. |
| CODE-46 | SHOULD | D23 | No circuit breaker by decision (D23 dropped). |
| CODE-52 | SHOULD | D56 | Log format as D56 settled (upstream key 'logger', business log fields of D29). |
| ARCH-16 | SHOULD | Q2, Q5 | Load and scaling targets dropped. |
| ARCH-27 | SHOULD | E4, D20 | No broker and no events in this build. |
| ARCH-31 | SHOULD | E2 (build profile) | The backend checks no token and no role; ownership and input are still checked in the service. |
| ARCH-32 | SHOULD | E2 (build profile) | A call that reaches the backend directly is not authenticated; the gateway does it. |
| ARCH-33 | SHOULD | D23 | Only e-mail sending retries with backoff (Notifier); other calls are not retried by decision. |
| ARCH-34 | SHOULD | D23 | No circuit breaker by decision. |
| BLG-col-sort | MAY | D65 | 'sort' uses the Spring 'property,direction' form, not '-property'. |
| BLG-evo-deprec | MAY | D65 | GET /user/onboardingData is deprecated by SIMPL-24271 but not marked 'deprecated' in the published file. |


## 3. Decisions and stories not implemented as written

| Item | What the input says | What the build does | Why |
|---|---|---|---|
| D7 (wording) | The automatic move EVALUATING to IN_PROGRESS is called 'temporarily rejected' in prose, UI and e-mails | The UI and the mail show the status label IN PROGRESS | Not implementable as written: the mail template of SIMPL-19833 puts the status label in the subject (`[New Status]`), and the decided glossary (step 30a) retires 'temporarily reject' in favour of 'returned for correction'. The inputs contradict each other; the build follows the story template and the glossary |
| D15, SIMPL-22677/AC | A new request whose organisation name matches (ignoring case) one of the applicant's other requests answers 409 | Same, but REJECTED requests are not counted | D15 allows reapplication; an applicant cannot delete a final request, so counting REJECTED requests would block reapplication until the retention job purges the old request. Owner decision needed |
| D69 | eIDAS signature verification | Not built | Dropped by decision (beyond upstream); threat S3 below |
| D70 | Outbox for the approval saga | Not built | Dropped by decision; threat E2 below |
| D15, D16 (caps) | Request and submit caps, rule depth caps | Not built | Dropped by decision (beyond upstream); threat D1 below |

The 21 decisions and 14 stories marked "dropped by decision" in TRACEABILITY.md are not deviations: the
decisions themselves remove them.

## 4. Threat model rows with status gap, owner or partial

From `docs/architecture.md` section 6.3.

| # | Status | What is open | Who |
|---|---|---|---|
| S1 | done in the test stack; owner | Network policy so that only the gateway reaches the backend in a real deployment | Platform |
| S2 | done (brute force); owner | MFA and short sessions for realm authority | IAA / realm owner |
| S3 | gap | No verification of eIDAS envelopes or documents, in upstream or in the requirements (D69 dropped). Escalate as a missing requirement | Programme (requirements) |
| T3 | done (content check); gap | No malware scan of uploaded documents (escalated 8 Dec) | Programme (requirements) |
| T4 | partial | Template and rule changes are not written to the business log (SIMPL-32181 lists only request events) | Product owner: extend SIMPL-32181 |
| R2 | owner | Ship the JSON logs to the central log store; stdout only in the build | Operations |
| I2 | owner and gap | No encryption at rest of document content (escalated) | Platform / programme |
| I4 | owner | TLS on every hop in a real deployment; the test stack is plain HTTP (E5) | Platform |
| I6 | ok in the test stack; owner | CORS origin list of the gateway per deployment | IAA (gateway configuration) |
| D1 | owner | Rate limits at the gateway (build caps D15, D16 dropped) | IAA (gateway configuration) |
| E2 | gap (by decision) | Approval is not compensated: if the attribute assignment fails after the participant was created, the request stays IN_REVIEW and the participant exists at the Identity Provider (D17 as upstream, D70 dropped) | Product owner |
| E3 | partial; owner | The Identity Provider must check that a credential belongs to the participant | IAA (Identity Provider) |

Rows T1, T2, R1, I1, I3, I5, D2, E1 are ok or done.

## 5. Build choices where the inputs left room

| Topic | Choice | Reason |
|---|---|---|
| SAP assign path | `SAP_ASSIGN_PATH` configurable; default is an assumption, stubbed in WireMock | The consumed API of the Security Attributes Provider is not in the inputs |
| Identity attribute codes | Checked against a pattern only, not against the Security Attributes Provider catalogue | No catalogue call is specified; the catalogue stub exists for the UI |
| Users and Roles pending-role check | Skipped | No API for it in the inputs |
| Upload content check | A mismatch between the detected and the slot's MIME type answers 400 | R16 asks for the check; the status code is not given |
| evaluateFaultRules outside IN_REVIEW or without FAULT executions | 400 | Read CORRECTIONS.md "as upstream" as covering it |
| Expiration timeframe 0 | No expiry | Range 0 to 1000 allows 0; no meaning given |
| SUCCESS executions on re-evaluation | Re-run when the document content changed since | Avoids stale results; fingerprint is the sum of content versions |
| NOTARY e-mail lookup | Keycloak admin API with the realm's `test-client` service account, which `iaa/setup-extra.py` gives view-users, query-users and view-realm; static `NOTARY_EMAILS` fallback | The upstream realm gives the account no user-read role |
| Brute-force protection | Turned on in both realms by `iaa/setup-extra.py` (threat S2) | The upstream realm files have it off; the files are not changed |
| Role checks in the backend | None, except the business rules (owner, NOTARY) | Build profile E2: the gateway checks roles |
| Accept header | `application/problem+json` alone is accepted for every operation | The generated UI client sends only that type on bodiless calls (DELETE) |
| Malformed query string | 400 | Tomcat 11 rejects a parameter without a name; it was a 500 before |
| WireMock CSR scenario | One global scenario state for the CSR upload (D78 stub) | WireMock scenarios are global; tests that run in parallel can see each other's state |
| Third-party images | Thin derived images with OS patches for postgres, wiremock, mailpit and apprise; gateway and Keycloak unchanged | SECURITY-SCAN.md; the build profile forbids changing the gateway image and fixes Keycloak 26.4.7 |
| Published ports | All bound to 127.0.0.1 | Not reachable from other hosts; tests run on the same host |
| Fuzzing data | The fuzz run writes through the real API (it renamed status labels); the store was reset afterwards with `stack.sh down --volumes` and `stack.sh up` | The stack is left with clean data |

## 6. Known gateway behaviour (not changeable in this build)

- TRACE through the gateway answers 400 (the backend answers 405). Schemathesis reports 25 such cases through the gateway; directly on the backend the fuzz finds none.
- The gateway caches the backend's IP address; `stack.sh up` restarts it when the backend container is newer.

## 7. Implemented but not covered by the build's own tests

- Business log records of deletions (D29, D58, SIMPL-31516). The approval record is checked by smoke.sh.
- The service token for the Document Validation API (D22): the client is mocked in the integration tests; the stub answers 401 without a JWT, so smoke would fail if the token were missing, but no smoke step uses a content rule.
- UI-only stories marked "none" in TRACEABILITY.md (layout and text details) have no e2e or unit test.

## 8. Not implemented

- No CI pipeline (rules OPS-06, OPS-33, OPS-35, OPS-37): formatting, linting, SAST and the scan run by hand.
- No Spotless, ESLint, ArchUnit, PIT or Spectral configuration (CODE-01, CODE-03, CODE-04, API rules); see section 1.
- No UI coverage threshold (CODE-10).
- No licence check of the SBOMs (REUSE-08).
