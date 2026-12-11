# Quality rules

The engine rules of `input/rules.json` that apply to the build step (step 50): 399 rules, 132 MUST, the rest SHOULD or MAY. Every MUST rule is assessed below. Status: met, partial, not met, or n/a (does not apply to this component).

Counts for the MUST rules: met 70, partial 27, not met 6, n/a 29.

## MUST rules

| Rule | Rule text (shortened) | Status | Evidence |
|---|---|---|---|
| DDD-03 | A glossary per component lists each term, a one-line definition and its CDM class. | partial | Glossary is an input (decisions/glossary.md); no separate component glossary written in this run |
| DDD-04 | Status and value sets have the same values in the CDM, the API enums and the acceptance criteria. | met | Status values are the API enums (IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED); labels fixed by D28 |
| DDD-06 | Every business object an API exposes maps to a CDM entity or value object with the same name. | met | Entities follow the CDM classes (onboarding request, template, document, rule, comment) |
| DDD-09 | An entity's identity has one name in every API path, schema and event. | met | Ids follow the published OpenAPI |
| DDD-12 | Each entity's states and transitions are defined once, and state-changing operations match them. | met | One state machine in service/Lifecycle |
| DDD-14 | Translation to another context's model sits in one place, and the component's API uses its own language. | met | Translation to other services in client/*; API uses its own model |
| MACH-02 | Components talk to each other only through published APIs or events, never through another component's databas | met | Other services reached through their APIs only |
| MACH-03 | Every capability a component offers is defined as an API contract (OpenAPI or AsyncAPI) before or together wit | met | Published OpenAPI served at /openapi/*.yaml |
| MACH-04 | The user interface uses the same public API as any other client; there is no private back channel between UI a | met | UI uses the same API through the gateway |
| MACH-07 | Configuration and secrets come from the environment, not from the code or the image. | met | All settings and secrets from the environment; .env is generated and git-ignored |
| MACH-08 | Each service exposes health (liveness and readiness) so the platform can restart it and route traffic only whe | met | Actuator liveness and readiness on the management port |
| MACH-10 | The backend has no presentation logic: it returns data, never rendered pages or UI layout, so any client can b | met | Backend returns JSON only |
| MSV-02 | Each service owns its data store; no other service reads or writes it directly. | met | Own PostgreSQL schema |
| MSV-04 | Event consumers are idempotent: receiving the same event twice has the same effect as receiving it once. | n/a | No events consumed (E4) |
| MSV-06 | For each dependency, the behaviour when it is slow or down is defined: timeout, retries with backoff, and what | met | Timeouts per dependency, 503 or the dependency status, mail retries with backoff (docs/ARCHITECTURE.md) |
| MSV-08 | A business flow across services has no distributed transaction; it uses a saga with compensating steps, and ea | partial | No distributed transaction, but no compensating step for the approval (DEVIATIONS E2) |
| MSV-09 | A correlation id travels with every request and event across services and appears in every log line about it. | met | traceparent read and passed on; traceId in every log line and problem body |
| OWT-A02 | Defaults are secure: no debug or admin endpoints exposed, cross-origin access limited, and error responses tha | met | Actuator off the gateway route, CORS only at the gateway, fixed error texts, stack traces off |
| OWT-A03 | Dependencies are pinned, listed in a software bill of materials, and scanned for known vulnerabilities in the  | partial | Versions and digests pinned, SBOM in sbom/, Trivy run; no pipeline gate |
| OWT-A04 | Data in transit uses TLS, sensitive data at rest is encrypted, standard libraries are used for cryptography, a | partial | Secrets from the environment; no TLS in the test stack and no encryption at rest (owner rows) |
| OWT-A05 | All input is validated against a schema with types, formats and limits, queries are parameterised, and content | met | Body checks, typed parameters, JPA and JdbcTemplate with bind parameters |
| OWT-A07 | Tokens are validated on every call (signature, issuer, audience, expiry), credentials never appear in URLs, an | partial | Validated by the gateway, not by the backend (E2); brute-force protection on |
| OWT-A08 | Data and artefacts from outside are verified before use (signatures, checksums), and untrusted data is never d | partial | Images by digest; eIDAS data not verified (gap S3); Jackson binds to plain records only |
| OWT-A09 | Security-relevant events (login failures, access denied, administrative changes) are logged without sensitive  | partial | Business events logged; access denials and login failures logged by gateway and Keycloak; no alerting |
| OWT-A10 | Errors and unexpected states have defined outcomes, the system fails closed (denies when unsure), and no error | partial | Defined outcomes and 503 on store failure; approval can be half done (E2) |
| OWA-API3 | Responses expose only the properties the caller may see, and requests accept only the properties the caller ma | met | Response records per role; request records hold only settable fields |
| OWA-API7 | An operation that makes the server call a URL given by a client restricts the targets (allow list, scheme, no  | met | Validation URI allow list, http(s) only, no redirects (ValidatorTargetTest) |
| OWA-API10 | Data received from other services or third-party APIs is validated like user input, and the behaviour on inval | met | Dependency answers checked; unusable answers become 503 or FAULT |
| REUSE-01 | Security functions (authentication, token validation, cryptography, password and secret handling) use an estab | met | Nimbus JOSE for tokens, Keycloak for identity; no own crypto |
| REUSE-04 | Interfaces use the standard protocol or format where one exists (HTTP with OpenAPI, OAuth 2.0 and OpenID Conne | met | HTTP with OpenAPI, OIDC, JSON, RFC 9457 |
| REUSE-07 | Every build records its reuse decisions in REUSE.md: per capability, the framework, product, protocol or patte | met | REUSE.md |
| NFR-04 | Limits are stated and enforced (request size, file size, page size, number of items, call rate); beyond a limi | partial | File size, page size, timeframe and text limits enforced; no rate limit, no JSON body cap (owner D1) |
| NFR-06 | The component states its availability target, recovery time objective and recovery point objective, and how it | not met | No availability target, RTO or RPO stated in this run |
| BLG-api-matur | Maturity level: All REST services *MUST at least respect level 2* and desirably achieve level 3. | met | Level 2 (resources and verbs), as the published contract |
| BLG-oas-descr | Free-text documentation can be added throughout an OpenAPI: | n/a | Contract is an input, served unchanged |
| BLG-openapi-opid | A unique `operationId` MUST be specified on each operation. | n/a | Contract is an input |
| BLG-opbody-req | Required request payload: Request payloads are optional by default in OpenAPI, even though they usually need t | n/a | Contract is an input |
| BLG-sec-req | Security requirements: The `security` field defined at the root level of the OpenAPI entry document, or on an  | n/a | Contract is an input |
| BLG-oas-defaul | `default` values: [[default-values,default values]] Absent optional properties in a request are set by the API | met | Defaults applied for absent optional fields |
| BLG-prop-req | Required properties: You can declare properties of a JSON object as mandatory by adding them to the `required` | n/a | Contract is an input |
| BLG-err-sanit | Error sanitization: A problem MUST NOT leak sensitive implementation and infrastructure details. | met | No internals in problem bodies (fuzzing checked) |
| BLG-async-ctxt | The context of an Asynchronous Message is represented by attributes that MUST follow strict naming conventions | n/a | No asynchronous messages (E4) |
| BLG-async-size | Implementations handling Asynchronous Messages MUST at least support messages up to 64kB. | n/a | No asynchronous messages |
| BLG-int-conlang | For internationalized content, the `Content-Language` response header MUST be used to indicate the natural lan | n/a | Single language, no negotiation |
| BLG-int-negot | Accept-Language header: When API responses include textual descriptions in a single language, users can indica | n/a | Single language |
| BLG-rep-struct | Representation of structured data: Structured data MUST be made available in JSON format (RFC 8259^) with medi | met | JSON with application/json |
| BLG-evo-object | JSON object as top level structure: In a JSON request or response body, you MUST always return a JSON object ( | partial | As the published contract, which returns top-level arrays on some lists |
| BLG-prf-embed | Embedding subresources: Embedded subresources MUST be put in a JSON object named `embedded` at root level of t | n/a | Contract is an input |
| BLG-hdr-case | Applications MUST treat HTTP header names as case-insensitive as per the HTTP specification. | met | Servlet container treats header names case-insensitively |
| BLG-col-repres | Representation of a collection: The representation of a collection MUST contain a list of links to child resou | partial | As the published contract (no links) |
| BLG-col-embed | Getting full representations of collection items: When the collection items contain few data, you may want to  | n/a | Contract is an input |
| BLG-col-paging | Paging over a large collection: Collection with too many items MUST support pagination. | met | Paging on the request and MIME type lists |
| BLG-lng-task | Long-running tasks MUST be represented as a resource. | partial | Evaluation is visible as the EVALUATING status of the request, not as its own resource (contract) |
| BLG-evo-compat | Compatible extensions: Apply the following rules to evolve RESTful or asynchronous APIs in a backward-compatib | met | Contract unchanged |
| API-01 | Every OpenAPI or AsyncAPI definition has a matching CDM delivered with it. | met | CDM is an input (cdm/onboarding-be-6b7b9d1.md) |
| API-08 | No path ends with a slash. | met | No path ends with a slash |
| API-34 | info.version is present in the OpenAPI definition. | met | info.version present in the served contracts |
| API-36 | Every request or response that has a body carries a Content-Type header. | met | Every body has a Content-Type, including the YAML contracts |
| API-39 | Responses from a resource that negotiates between several content types carry 'Vary: Accept'. | met | Spring adds Vary on negotiated answers |
| API-59 | Every enum value matches the parameter's declared type. | n/a | Contract is an input |
| API-61 | Every path parameter has 'required: true'. | n/a | Contract is an input |
| API-62 | Every microservice that publishes or consumes Kafka events ships an AsyncAPI file. | n/a | No Kafka (E4) |
| API-65 | Every Kafka message exchanged follows CloudEvents 1.0.2. | n/a | No Kafka (E4) |
| API-66 | Messages use Kafka binary content mode: CloudEvents attributes are in Kafka headers ('ce_' prefix), the payloa | n/a | No Kafka (E4) |
| API-67 | Every message carries all required CloudEvents attributes as Kafka headers. | n/a | No Kafka (E4) |
| API-69 | The CloudEvents 'id' of every message is a UUID version 7. | n/a | No Kafka (E4) |
| API-70 | The CloudEvents 'source' identifies the producing application. | n/a | No Kafka (E4) |
| API-71 | The CloudEvents 'type' carries the event type and its version. | n/a | No Kafka (E4) |
| API-72 | Every message carries the CloudEvents 'specversion' attribute. | n/a | No Kafka (E4) |
| API-73 | The CloudEvents 'datacontenttype' of every message is 'application/json'. | n/a | No Kafka (E4) |
| API-74 | The CloudEvents 'time' of every message is the time the occurrence happened. | n/a | No Kafka (E4) |
| CODE-01 | Java code is formatted with Spotless using the Palantir Java format. | met | Spotless with Palantir Java format, checked in mvn verify |
| CODE-03 | Angular code is linted with ESLint through angular-eslint. | not met | No ESLint set up for the UI (DEVIATIONS) |
| CODE-04 | The ESLint configuration for Angular extends the angular-eslint 'all' configuration. | not met | No ESLint set up for the UI |
| CODE-05 | Vue application code is formatted with Prettier using a TypeScript configuration. | n/a | No Vue code |
| CODE-06 | Each method does one thing. | met | Small single-purpose methods; reviewed while building |
| CODE-09 | Blocks that look similar but do different things are not merged into one method. | met | Reviewed while building |
| CODE-10 | Code is unit-testable and reaches high unit-test coverage. | met | JaCoCo line coverage 92 percent backend, about 96 percent UI |
| CODE-11 | Classes depend on interfaces or abstractions, not on concrete implementations of their collaborators. | partial | Spring beans injected by type; most collaborators are concrete classes, no interfaces for single implementations |
| CODE-12 | Dependencies are supplied to classes through dependency injection, not created inside them. | met | Constructor injection throughout |
| CODE-13 | Code complies with the coding standards of section 1 (formatter and linter for its technology). | partial | Java formatted and checked; UI not linted |
| CODE-14 | Identifiers are in English. | met | English identifiers |
| CODE-15 | Comments are in English. | met | English comments |
| CODE-16 | Code is kept as readable as possible. | met | Reviewed while building |
| CODE-17 | All names are clear and descriptive. | met | Reviewed while building |
| CODE-18 | Long statements are broken up. | met | Palantir format |
| CODE-19 | Whitespace is used to aid readability. | met | Palantir format |
| CODE-20 | Logging lets a problem in production be diagnosed from the logs alone. | met | traceId, request id, operation and status in log lines |
| CODE-22 | Every log statement uses one of the levels Trace, Debug, Info, Warning, Error or Fatal. | met | SLF4J levels only |
| CODE-24 | Each log statement uses the level whose 'when to use it' description fits the event. | met | Errors for lost mails and unexpected exceptions, warnings for skipped job items and dependency faults |
| CODE-26 | Log lines are machine-parseable and human-readable. | met | JSON lines with a readable message |
| CODE-27 | Log timestamps use a standard date and time format. | met | ISO 8601 timestamps |
| CODE-28 | Every log line has a timestamp. | met | Every line has a timestamp |
| CODE-29 | When an exception is logged, its stack trace is included. | met | Stack trace in stack_trace for logged exceptions |
| CODE-34 | Exceptions are handled the same way throughout the component. | met | One GlobalExceptionHandler |
| CODE-35 | The exception strategy covers architecture exceptions, Java API exceptions and third-party library exceptions. | met | Handler covers ApiException, Spring, JPA, JDBC and transaction exceptions (docs/ARCHITECTURE.md) |
| CODE-36 | Each base application exception has a defined handling, including the message returned to the user. | met | ApiException types map to fixed problem texts |
| CODE-37 | Resources are released in a finally block or with try-with-resources. | met | try-with-resources for streams |
| CODE-39 | Every exception a public method throws is documented with @throws in its Javadoc. | partial | @throws on the public methods that throw checked or API exceptions; not on every service method |
| CODE-40 | Catch clauses are ordered from most specific to most general. | met | Specific before general |
| CODE-41 | No catch block discards an exception without handling, rethrowing or logging it. | met | Every catch logs, rethrows or maps |
| CODE-42 | No catch block both logs an exception and rethrows it. | met | No log-and-rethrow |
| CODE-54 | Every code contribution follows the documented guidelines for formatting, naming, modular design, error handli | partial | Java checked; UI not linted |
| ARCH-02 | A component can be replaced or added without changes to other components. | met | Dependencies reached by URL from the environment |
| ARCH-06 | A failure of one component has minimal impact on other components. | met | Dependency failures give 503 for that call only; evaluation faults go to review |
| ARCH-07 | The component has no single point of failure (for example it can run with more than one replica). | met | Stateless backend; jobs use a database lock so several replicas can run |
| ARCH-17 | Data confidentiality is guaranteed. | partial | Access control done; no TLS in the stack, no encryption at rest (owner) |
| ARCH-18 | Data integrity is guaranteed. | met | Transactions, optimistic locking (@Version), unique constraints |
| ARCH-19 | Data availability is guaranteed. | partial | Backups are a platform matter; not stated (NFR-06) |
| ARCH-20 | Privacy of data subjects and users is assured. | partial | Account and request deletion jobs (D13); logs keep user names of actors |
| DATA-26 | Every domain change updates the CDM. | n/a | No domain change beyond the input CDM |
| DATA-27 | Every domain change updates the affected API contract. | n/a | No contract change |
| DATA-28 | Every domain change updates the documentation that references the model. | n/a | No domain change |
| DATA-29 | The CDM and the APIs are versioned together from one source of truth. | n/a | CDM and contracts are inputs |
| SEC-01 | Security is addressed in the design, before or during development. | met | Threat model taken over in docs/ARCHITECTURE.md with a status per row |
| SEC-02 | Code follows the coding practices of the Secure Development Guideline document. | partial | OWASP items above; the Secure Development Guideline itself is not an input of this run |
| OPS-06 | Code is merged to main only when the SAST quality gate passes. | not met | No pipeline in this run |
| OPS-33 | The pipeline runs linters, formatter checks and static analysis. | partial | Formatter check in mvn verify; no pipeline |
| OPS-35 | Guideline violations block the merge automatically (pre-commit hook, CI job or merge gate). | not met | No merge gate in this run |
| OPS-37 | Guideline enforcement is in the pipeline from the first pipeline version of the component. | not met | No pipeline in this run |
| OWASP-01 | The component complies with the OWASP Top Ten. | partial | See OWASP-02 to OWASP-11 |
| OWASP-02 | Every operation enforces access control on the server side; users cannot act outside their permissions. | met | Gateway role per path plus owner checks in the backend |
| OWASP-03 | Sensitive data is protected with sound cryptography in transit and at rest (secure data storage). | partial | No TLS in the stack, no encryption at rest (owner) |
| OWASP-04 | All untrusted input is validated and never reaches an interpreter (SQL, LDAP, OS, template) without parameteri | met | Parameterised queries; no interpreter reached by input |
| OWASP-05 | The design addresses threats (threat model, secure design patterns) before implementation. | met | Threat model taken over (SEC-01) |
| OWASP-06 | The component ships with secure defaults: no default credentials, no unneeded features, hardened headers and e | met | No default credentials (random DB password), security headers (nosniff, no-store, DENY), fixed error output |
| OWASP-07 | No dependency or base image has known vulnerabilities above the agreed threshold. | partial | Own images clean; third-party images keep 212 findings with reasons (SECURITY-SCAN.md) |
| OWASP-08 | Authentication is done through the platform identity provider; no custom password handling, and sessions and t | met | Keycloak only; no password handling in the component |
| OWASP-09 | Code, dependencies, images and data received are integrity checked; no unsafe deserialisation of untrusted dat | partial | Images by digest; eIDAS input not verified (S3) |
| OWASP-10 | Security-relevant events (logins, access denials, input validation failures) are logged and monitored. | partial | Business and dependency events logged; no monitoring set up |
| OWASP-11 | Outgoing requests to URLs taken from input are validated against an allow list. | met | Validation URI allow list |
| UX-01 | Every user interface follows the established UX guidelines. | partial | EUI components; accessibility checked with axe in UI tests |

## SHOULD and MAY rules

These were not assessed one by one in this run. They were followed where the MUST work covered them (formatting, logging, error handling, API behaviour). Counts per family: API 62, ARCH 26, BLG 68, CODE 23, DATA 25, DDD 2, MACH 4, MSV 2, NFR 6, OPS 21, OWA 1, OWASP 1, REUSE 6, SEC 18, SOA 1, UX 1.

## Measures

| Measure | Value |
|---|---|
| Backend tests (`mvn verify`) | 40 tests, 0 failures |
| Backend JaCoCo line coverage | 92.0 percent (2343 of 2546 lines); branch 74.1 percent; build fails below 80 percent |
| UI unit tests | 150 of 150, line coverage 95.9 percent |
| UI e2e | 22 of 22 on 4633, 22 of 22 on 4634 |
| smoke.sh | passed |
| Schemathesis | 13882 cases over three users, 0 server errors |
| Trivy HIGH and CRITICAL | 553 before, 212 after; own images and file system 0 |
