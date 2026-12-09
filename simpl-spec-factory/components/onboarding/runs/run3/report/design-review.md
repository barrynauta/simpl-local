# Design review

Paths are relative to `work/`. `B/` stands for `backend/src/main/java/eu/simpl/onboarding/`.

## 1. In short

I reviewed 153 rules (every rule with `check: review` and step 70): 52 MUST and 101 SHOULD.

| Level | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| MUST (52) | 21 | 23 | 4 | 4 |
| SHOULD (101) | 55 | 24 | 15 | 7 |

| Prefix | Rules | Met | Partly | Not met | N/A |
|---|---|---|---|---|---|
| DDD | 2 | 1 | 1 | 0 | 0 |
| MACH | 6 | 5 | 1 | 0 | 0 |
| MSV | 5 | 3 | 1 | 0 | 1 |
| OWT | 6 | 1 | 5 | 0 | 0 |
| OWA | 1 | 1 | 0 | 0 | 0 |
| REUSE | 8 | 4 | 4 | 0 | 0 |
| NFR | 6 | 3 | 3 | 0 | 0 |
| SOA | 1 | 1 | 0 | 0 | 0 |
| API | 21 | 9 | 7 | 1 | 4 |
| CODE | 25 | 13 | 9 | 3 | 0 |
| ARCH | 25 | 15 | 8 | 2 | 0 |
| DATA | 28 | 15 | 3 | 10 | 0 |
| SEC | 9 | 3 | 2 | 1 | 3 |
| OPS | 6 | 2 | 1 | 1 | 2 |
| OWASP | 3 | 0 | 2 | 1 | 0 |
| UX | 1 | 0 | 0 | 0 | 1 |

**The five most important findings**

1. **Many things are built in-house and `REUSE.md` does not list them** (REUSE-01, 02, 07 and 09). The build has:
   - its own route table (`B/web/RouteTable.java`) next to the Spring MVC mappings;
   - its own 404, 405, 406 and 415 handling and query-string parser (`B/web/RequestGuardFilter.java:142`);
   - its own JSON validation in `JsonBody` instead of Bean Validation or an OpenAPI request validator;
   - responses built as maps (`B/service/Obj.java`) instead of typed classes;
   - its own W3C trace context code instead of Micrometer Tracing;
   - its own OAuth client-credentials token client for Keycloak (`B/integration/KeycloakAdmin.java:42-62`);
   - its own Base58 code;
   - its own magic-byte file check (`B/domain/ContentSignature.java`), although Apache Tika is already a dependency.

   `REUSE.md` names only the problem-details writer.
2. **There is no threat model or security section** in the design documents (SEC-01, OWASP-05, both MUST). `DEVIATIONS.md` does not mention it.
3. **The correlation id is lost in background evaluation** (MSV-09, MUST). The evaluation pool calls `TraceContext.startNew()` (`B/service/Evaluator.java` `dispatch`). Evaluation logs and the outgoing validation call therefore carry a new trace id, not the id of the submit request.
4. **Several security and failure paths are weak:**
   - Revocation checks (OCSP, CRL, AIA) are switched off in code for eIDAS verification (`B/eidas/EidasVerifier.java:55-58`).
   - If compensation fails, the participant is left behind at the Identity Provider with only an ERROR log line (`B/service/WorkflowService.java:278-287`).
   - Access and refresh tokens are stored in `sessionStorage` (`ui/src/lib/auth.ts`).
   - nginx proxies the SAP identity-attribute catalogue with the `Authorization` header removed (`ui/docker/entrypoint.sh`).
   - Nothing limits repeated authentication failures.
5. **Code quality problems against MUST rules and Q6:**
   - There are no interfaces at all (CODE-11). The build admits this.
   - Seven methods are longer than the 50 lines that Q6 allows, for example `RuleService.parse` (91 lines) and `TemplateService.update` (85 lines). `QUALITY.md` does not report this.
   - `application.yaml:105-118` sets stub host names and a localhost token issuer as defaults inside the image (MACH-07).

## 2. Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | The glossary is only in `input/decisions/glossary.md`, not shipped with the build. Several rows say "to add" for CDM classes, and it does not cover all 62 v1 schemas. |
| DDD-14 | MUST | met | IdP and SAP terms are translated in one place (`B/integration/Dependencies.java`). The API uses onboarding terms. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | One backend image (`backend/Dockerfile`). Its dependencies are stubs, so it deploys on its own. |
| MACH-02 | MUST | met | Only published APIs are called (`Dependencies`, `KeycloakAdmin`). One database. |
| MACH-03 | MUST | met | `RouteTable` mirrors the decided OpenAPI. Two declared operations (setLabel, onboardingData) are not built, by decision (`docs/api-notes.md:23`). |
| MACH-06 | SHOULD | met | No session state; state lives in PostgreSQL. The in-memory evaluation queue is recovered by the stuck job (Q7). |
| MACH-07 | MUST | partly | Values come from the environment, but `application.yaml:105-118` bakes defaults into the image: `http://wiremock:8090/...`, issuer `http://localhost:8393`, `keycloak:8180`. A missing variable falls back silently to stub values. |
| MACH-09 | SHOULD | met | `server.shutdown: graceful`, 20 s phase timeout, non-root container, no fixed replica count. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | Database `onboarding` is used only by this service (`V1__schema.sql`). |
| MSV-04 | MUST | not applicable | There are no event consumers (E4). |
| MSV-06 | MUST | met | `B/integration/Dependency.java`: 2 s / 5 s timeouts, retry with backoff, breaker, 503 or 504. Validation calls follow D22. SMTP has timeouts. |
| MSV-09 | MUST | partly | `traceparent` is read and passed on (`TraceContextFilter`, `Dependency.request`). The async evaluation starts a new trace (`Evaluator.dispatch`), so its logs and its validation calls are not tied to the request. |
| MSV-10 | SHOULD | met | Logstash JSON logs (`application.yaml:79-82`), Prometheus on 8081, job counters. |

### OWT

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Actuator exposes only health and prometheus on a separate port with `show-details: never`. CORS is off unless configured. `ProblemHandler` never returns internals. |
| OWT-A04 | MUST | partly | Plain HTTP everywhere in the stack (E5). Documents are not encrypted at rest. Crypto uses standard libraries (DSS, Nimbus). The build lists this as a deviation. |
| OWT-A07 | MUST | partly | Signature, issuer, audience and expiry are checked (`B/config/SecurityConfig.java:109-120`). There is no failure limit, Keycloak `bruteForceProtected: false`, and the refresh token is in `sessionStorage`. |
| OWT-A08 | MUST | partly | eIDAS documents are verified with DSS against a trust list. Revocation is switched off in code (`EidasVerifier.java:55-58`). Images are pinned by digest. |
| OWT-A09 | MUST | partly | Access denied and admin changes go to the `business` log (`B/logging/BusinessLog.java`). No alerting. Input validation failures are not logged as security events. |
| OWT-A10 | MUST | partly | Fails closed (unknown route is denied, `SecurityConfig.java:155-160`). The saga compensates, but a failed compensation leaves the participant behind with only a log line (`WorkflowService.java:278-287`). |

### OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWA-API8 | SHOULD | met | Contract servers use https. CORS is decided by configuration. Security headers are set in `SecurityHeaders` and in nginx (CSP, frame and nosniff). No verbose errors. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | Token validation uses the Spring resource server and eIDAS uses DSS. The client-credentials token fetch, form encoding and expiry cache are hand-written (`KeycloakAdmin.java:42-62`), where Spring OAuth2 Client or keycloak-admin-client was available. |
| REUSE-02 | SHOULD | partly | Own query parser (`RequestGuardFilter.java:142-160`), hand-written JSON schema checks (`B/web/JsonBody.java`), own Base58, own magic-byte detection although Tika is already used, HTML mail built by string concatenation (escaped, `B/service/Mailer.java`). |
| REUSE-03 | SHOULD | met | Keycloak, PostgreSQL, ShedLock, Mailpit. The bounded in-process pool is a reasonable choice. |
| REUSE-04 | MUST | met | RFC 9457, OAuth2/OIDC, JSON, W3C `traceparent`, `Idempotency-Key`. |
| REUSE-05 | SHOULD | met | Every catalogue entry is addressed in `REUSE.md`, with reasons. |
| REUSE-06 | SHOULD | met | Saga, transactional outbox, circuit breaker, retry, bounded worker pool and state-machine table are named in `REUSE.md` and `docs/architecture.md`. |
| REUSE-07 | MUST | partly | `REUSE.md` exists. It leaves out the own router, guard pipeline, JSON validator, trace context, token client, Base58 and magic bytes. It also leaves out that the JDK HttpClient is used instead of the framework client that E7 names (`spring-boot-starter-restclient` is in `pom.xml:70`). |
| REUSE-09 | SHOULD | partly | Spring MVC is worked around: a second route table (`RouteTable`) runs next to `@*Mapping`, and a request wrapper rewrites parameters and hides headers (`RequestGuardFilter.GuardedRequest`). Two route sources can drift apart. This is over-engineering compared with MVC plus a validator. |

### NFR

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Pool 20, page size 100, batches of 200, evaluation pool 8 / 1,000, limits on every container. Comments per request have no cap and are returned in full in request views. `KeycloakAdmin.usersWithRole` pages without a cap. |
| NFR-06 | MUST | met | Q4 targets are stated, `scripts/backup-restore.sh` exists and the restore test is reported as passed. |
| NFR-08 | SHOULD | partly | JSON logs, `http.server.requests` histograms and outgoing `traceparent` are in place. Trace continuity breaks at the evaluation pool. The tracing is hand-rolled. |
| NFR-11 | SHOULD | met | All configuration comes from env or mounted files (`compose.yaml:8-39`). No host paths. |
| NFR-12 | SHOULD | met | Q5 design load. Statelessness and ShedLock are described in `docs/architecture.md`. |
| NFR-13 | MUST | partly | `QUALITY.md` lists Q1 and Q2 as not measured, with a reason. The Q6 complexity and method-length limits are "not measured", although 7 methods break the 50-line limit. |

### SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SOA-05 | SHOULD | met | Reads use only PostgreSQL. The operations that need a dependency (approve, template identity attributes, eIDAS) answer 503 or 504 as the decided contract says. |

### API (the decided contract, mostly an input)

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | met | `input/cdm/onboarding-be-6b7b9d1.md` covers v1 and tier1. applicationinfo has no business entities. |
| API-02 | SHOULD | partly | The 62 v1 schemas define types locally with no link to the CDM. |
| API-03 | SHOULD | met | No springdoc in `pom.xml`. The spec is a decided input. |
| API-10 | SHOULD | partly | `/onboardingStatus` is a singular collection name. |
| API-11 | SHOULD | partly | `PATCH .../documents` uploads into a slot of the collection. |
| API-15 | SHOULD | met | Property names use US spelling (`organization`). |
| API-19 | SHOULD | met | No type-style property names found. |
| API-22 | SHOULD | met | No placeholder examples (scripted check). |
| API-28 | SHOULD | met | Documents, collections and controllers (`submit`, `approve`, `reject`). |
| API-30 | SHOULD | met | `/resources/{id}` form. |
| API-35 | SHOULD | partly | Accept is set on dependency and validation calls. The Keycloak token request sends only Content-Type (`KeycloakAdmin.java:48-51`). |
| API-49 | SHOULD | not met | `info.description` is technical ("OpenAPI definition for the Onboarding component"). |
| API-50 | SHOULD | met | Resources use `id`. |
| API-51 | SHOULD | partly | Reference properties are `participantId` and `credentialId`, not named after the relation. |
| API-54 | SHOULD | partly | No identifier schema types; ids are inline uuid strings. |
| API-55 | SHOULD | not applicable | No standard business identifier applies. |
| API-58 | SHOULD | partly | `sort` takes a closed list of values but declares no enum (scripted check). |
| API-60 | SHOULD | met | Path parameters are required. |
| API-62 | MUST | not applicable | No Kafka (E4). |
| API-79 | SHOULD | not applicable | No topics. |
| API-80 | SHOULD | not applicable | No topics. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | partly | `TemplateService.update` (85 lines) mixes validation, persistence and logging. `RuleService.parse` is 91 lines. |
| CODE-09 | MUST | met | Boolean parameters (`compensate(..., resetAttributes)`) switch closely related behaviour only. |
| CODE-11 | MUST | not met | There are no interfaces in `B/`. Services depend on concrete stores and clients. The build admits this. |
| CODE-14 | MUST | met | Identifiers are in English. |
| CODE-15 | MUST | met | Comments are in English. |
| CODE-16 | MUST | partly | Map-based responses (`Obj`) and seven methods over 50 lines make the code harder to read. Elsewhere it is clean. |
| CODE-17 | MUST | met | Names are clear. Nits: `Obj`, `rid`, `did`. |
| CODE-20 | MUST | partly | Most error logs carry ids. `Jobs.java:158` "Account deletion failed" has no subject id, and `Jobs.run` logs only `e.getMessage()` without a stack trace. |
| CODE-21 | SHOULD | not met | Uses Logback with the logstash format, not the Log4J wrapper. Not in DEVIATIONS. |
| CODE-24 | MUST | met | The levels fit the events. |
| CODE-25 | SHOULD | partly | A Keycloak deletion failure that is retried next run is logged at ERROR (`Jobs.java:128`). |
| CODE-30 | SHOULD | met | `traceId` in the MDC, plus structured fields in the business log. |
| CODE-32 | SHOULD | met | No e-mail or content in logs. Username and `sub` are logged by decision (D29, D58). |
| CODE-33 | SHOULD | not met | Own `ApiException`; the shared exception framework is not used. Not in DEVIATIONS. |
| CODE-34 | MUST | met | One `@RestControllerAdvice`, plus `ProblemErrorController` and `ProblemWriter`. |
| CODE-35 | MUST | met | Handles application, Java, Spring/JDBC and DSS exceptions (`ProblemHandler.java:34-113`). |
| CODE-36 | MUST | met | The `ProblemType` enum maps each error to a status and title. |
| CODE-44 | SHOULD | met | The `ProblemType` enum is the error code. |
| CODE-45 | SHOULD | partly | No gateway in the build (E2). The API port is published directly. |
| CODE-46 | SHOULD | met | A circuit breaker per dependency (`Dependency.java:48-57`). |
| CODE-48 | SHOULD | partly | `Dependency`, `HttpClient` and `ThreadPoolExecutor` are created with `new` inside beans (`Dependencies.java:37-40`, `Evaluator.java:51`). |
| CODE-50 | SHOULD | met | JSON logs go to stdout. |
| CODE-52 | SHOULD | partly | Logstash JSON is used, but it is not shown to match the Simpl log format. |
| CODE-54 | MUST | partly | Fails CODE-11 and the Q6 method length. |
| CODE-55 | SHOULD | partly | Spotless and Prettier format the code. There is no Java linter (Checkstyle, PMD) and no ESLint. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | No hidden central dependency. |
| ARCH-02 | MUST | met | Other components reach it only through the published API. |
| ARCH-04 | SHOULD | met | Each dependency is needed by a story. |
| ARCH-05 | SHOULD | met | No database or framework details leak into the API. |
| ARCH-07 | MUST | partly | Stateless with ShedLock, but no Helm chart and only one replica has been run. Self-declared. |
| ARCH-08 | SHOULD | not met | No licence (EUPL) file in `work/`. |
| ARCH-09 | SHOULD | met | No cloud vendor SDK. |
| ARCH-11 | SHOULD | met | Generic resource API. |
| ARCH-13 | SHOULD | met | `docs/architecture.md` describes the protocols per dependency. |
| ARCH-14 | SHOULD | partly | Compose limits and `MaxRAMPercentage`, but no chart with resources. |
| ARCH-17 | MUST | partly | HTTP everywhere and no encryption at rest. Tokens are in `sessionStorage`. nginx exposes the SAP catalogue without authentication. |
| ARCH-18 | MUST | met | Strict input checks, transactions, optimistic `version`, content hashes. |
| ARCH-19 | MUST | partly | Backup is scripted and tested. Single replica, no proof of a second one. |
| ARCH-20 | MUST | partly | Logs are minimised and the retention job runs. Identity documents are stored unencrypted. |
| ARCH-22 | SHOULD | not met | Not addressed and not in DEVIATIONS. |
| ARCH-23 | SHOULD | met | `docs/README.md` and `info.description`. |
| ARCH-24 | SHOULD | partly | Own image, but no pipeline and no chart. |
| ARCH-25 | SHOULD | met | One capability: onboarding. |
| ARCH-26 | SHOULD | met | One database, one service. |
| ARCH-27 | SHOULD | partly | No events, by decision E4 and D20. Participant creation is synchronous. |
| ARCH-28 | SHOULD | met | Evaluation runs on a pool, mail goes through the outbox, account deletion is asynchronous. |
| ARCH-30 | SHOULD | partly | The service account has realm-wide `manage-users` and `view-realm` (self-declared under D72). Containers run as non-root. |
| ARCH-31 | SHOULD | met | The service validates tokens, roles and input. nginx adds headers. |
| ARCH-33 | SHOULD | met | Retry with backoff on idempotent calls. |
| ARCH-34 | SHOULD | met | Same breaker as CODE-46. |

### DATA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | Mermaid CDM in `input/cdm`. |
| DATA-02 | SHOULD | not met | No LDM, although the component persists data. |
| DATA-03 | SHOULD | not met | No PDM. Only `V1__schema.sql`. |
| DATA-04 to DATA-15 | SHOULD | met (12 rules) | Business terms; enums for status and type; verb labels; multiplicities on both ends; no DTOs, ids or booleans (`Necessity: MANDATORY, OPTIONAL`). |
| DATA-16 | SHOULD | partly | `MimeType`, `ParticipantType` and the timeframe are repeated on template and request; the document type is modelled twice. |
| DATA-17, 19, 20, 21 | SHOULD | not met | No LDM. |
| DATA-22 to DATA-25 | SHOULD | not met | No PDM. |
| DATA-26 | MUST | partly | The decided contract changed 46 operations (D65), but the CDM was not updated. The glossary still says "to add: request date / last status change date". |
| DATA-27 | MUST | met | The decided contract carries every domain change (`CHANGES.md`). |
| DATA-28 | MUST | met | `docs/api-notes.md` and the architecture document follow the decisions. |
| DATA-29 | MUST | partly | CDM `6b7b9d1` and the "-decided" API are versioned separately. |

### SEC

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | not met | No threat or control section in `docs/`. A grep for "threat" finds nothing. |
| SEC-02 | MUST | not applicable | The guideline document is not available. |
| SEC-07 | SHOULD | met | Contract root security is `oauth2AuthCode` (D26). Keycloak tokens are validated. |
| SEC-11 | SHOULD | partly | JSON on stdout, but no shipping to ELK. |
| SEC-12 | SHOULD | partly | No gateway (E2). Authorization runs in the service instead. |
| SEC-13 | SHOULD | not applicable | No Tier 2 operations under D26. |
| SEC-15 | SHOULD | not applicable | No calls to other agents. |
| SEC-22 | SHOULD | met | Technical service account `onboarding-be`. |
| SEC-23 | SHOULD | met | APPLICANT is given through the `applicants` group (D72). |

### OPS

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic users and fixtures. |
| OPS-03 | SHOULD | not applicable | No production data. |
| OPS-17 | SHOULD | not applicable | No repository settings in scope. |
| OPS-29 | SHOULD | partly | Configuration is env-driven, but there is no chart. |
| OPS-37 | MUST | not met | No pipeline. Self-declared. |

### OWASP and UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWASP-01 | MUST | partly | Follows from the partly verdicts on OWT-A04, A07, A08 and A10. |
| OWASP-05 | MUST | not met | No threat model. |
| OWASP-10 | MUST | partly | Logged, but not monitored. 400 validation failures are not logged as security events. |
| UX-01 | MUST | not applicable | The UX guidelines are not available. The build reports this as a deviation. |

## 3. Disagreements with the build's own documents

**Where the build reports met, or says nothing, and I find a gap**

- **REUSE-07, REUSE-02, REUSE-09.** `REUSE.md` lists only one own implementation, the problem writer. The build also has its own router and method table, guard filter and query parser, JSON schema checks, trace context, Keycloak token client, Base58 and magic-byte check (with Tika already on the classpath).
- **REUSE-01.** "No own crypto" is true. But the OAuth client-credentials flow is hand-written.
- **E7 is not followed and not recorded.** E7 says "framework client" when simpl-http-client is not available. The build uses the JDK `HttpClient`; Spring `RestClient` is on the classpath.
- **MSV-09 and Q8.** "Trace id on every line" is true line by line. Correlation still breaks at the evaluation pool.
- **Q6 and CODE-06.** `QUALITY.md` says complexity was "not measured". The 50-line limit is broken by 7 methods, and this is not reported.
- **MACH-07.** "Secrets come from the environment" is true. The image still carries stub host names and a test issuer as defaults.
- **Q3 and NFR-05.** "Q3 limits enforced" is true for the decided limits. Comments per request and the Keycloak role paging have no cap.
- **Missing from `DEVIATIONS.md`:** SEC-01 and OWASP-05 (MUST), revocation off in OWT-A08, the orphaned participant in OWT-A10, the anonymous SAP proxy in nginx, CODE-21, CODE-33, ARCH-08, ARCH-22 and DATA-02/03 (with their LDM and PDM rules).
- **Mislabel.** `DEVIATIONS.md` files the catalogue libraries under REUSE-02. REUSE-02 is about formats; the right rule is REUSE-05.

**Where the build reports a deviation and I find the rule met or not applicable**

- **NFR-06.** Listed as a deviation. Targets, the mechanism and a passed restore test are all there, so I find it met.
- **UX-01.** Listed as a deviation. Without the guidelines it cannot be checked, so I mark it not applicable.

## 4. Findings for the next run

1. **Request pipeline.** Add a decision on how to meet D5 and D62 (the order of checks, 404, 405, 406, 415): Spring MVC plus an OpenAPI request validator (for example swagger-request-validator) and Bean Validation, with typed DTOs. Otherwise the factory gets a second route table and a hand-written validator again.
2. **REUSE.md template.** Add a required "own implementations" section. Give the code writer a checklist to grep for (`Pattern.compile`, `split(`, `SecureRandom`, `HttpClient.newBuilder`, `new ThreadPoolExecutor`, `grant_type=`) and require one line per hit.
3. **Tracing.** Decide on Micrometer Tracing with the OTel bridge and context propagation into executors. Add a check that evaluation logs carry the submit's trace id.
4. **Security design.** Make the step 23 or step 50 brief produce a security section with threats and controls (SEC-01, OWASP-05). Decide the eIDAS revocation policy: on in production, switchable off only in test. Decide how a failed compensation is retried (an outbox row, not a log line). Decide where the UI keeps its tokens (memory only). Decide whether the SAP catalogue may be proxied without authentication.
5. **Configuration defaults.** Add a rule or brief line: no environment-specific defaults in `application.yaml`; required variables fail fast at startup.
6. **Q6 measurement.** Add PMD or Checkstyle method-length and complexity checks to `mvn verify` and to the finish line, so `QUALITY.md` reports numbers instead of "not measured".
7. **Data models.** Say in the build brief whether the code writer must deliver an LDM and a PDM (for example as Mermaid documents generated from the Flyway schema). If not, mark DATA-17 to DATA-25 not applicable for factory builds. Have step 30 update the CDM when D65 changes the contract.
8. **Limits.** Extend D16 with a cap on comments per request and on documents requested by the notary.
9. **Rule hygiene:**
   - Mark MSV-04 and API-62/79/80 not applicable automatically when E4 applies.
   - Give the Helm-based rules (ARCH-07, ARCH-14, CODE-45, OPS-29) a compose equivalent, or mark them not applicable for compose builds.
   - Judge the spec-only API rules at step 30, where the contract is decided, not at step 70.
10. **Licence.** Add an EUPL licence file to the build template (ARCH-08).
