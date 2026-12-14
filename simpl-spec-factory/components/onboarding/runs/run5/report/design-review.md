# Design review

Build reviewed: `simpl-open-onboarding-run5/build/work`. This is a static read of the code, config and docs. Nothing was run and no file was changed.

## 1. In short

**Rules reviewed:** 153. These are all the rules with `check: review` and step 70.

| Level | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| MUST (52) | 21 | 22 | 5 | 4 |
| SHOULD (101) | 42 | 26 | 16 | 17 |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| API (21) | 12 | 2 | 3 | 4 |
| ARCH (25) | 10 | 10 | 4 | 1 |
| CODE (25) | 10 | 10 | 5 | 0 |
| DATA (28) | 13 | 5 | 2 | 8 |
| DDD (2) | 1 | 1 | 0 | 0 |
| MACH (6) | 5 | 1 | 0 | 0 |
| MSV (5) | 2 | 2 | 0 | 1 |
| NFR (6) | 1 | 1 | 4 | 0 |
| OPS (6) | 2 | 0 | 1 | 3 |
| OWA (1) | 0 | 1 | 0 | 0 |
| OWASP (3) | 1 | 2 | 0 | 0 |
| OWT (6) | 1 | 5 | 0 | 0 |
| REUSE (8) | 3 | 4 | 1 | 0 |
| SEC (9) | 2 | 3 | 1 | 3 |
| SOA (1) | 0 | 1 | 0 | 0 |
| UX (1) | 0 | 0 | 0 | 1 |

**MUST rules not met:** NFR-06, NFR-13, CODE-11, ARCH-19, OPS-37.

**Five most important findings**

1. **One route in the stack skips the gateway, and the backend accepts any token there.** The UI with eIDAS switched off calls the backend on port 8394 directly (`compose.yaml` `ui-eidas-off` `API_URL: http://localhost:8394`). By decision E2 the backend checks no signature. It decodes tokens with `JWTParser.parse` (`web/CallerResolver.java:55`), which also accepts unsigned `alg: none` tokens, and it reads roles from `realm_access` as well. So a home-made token claiming NOTARY or T2IAA_M gets management access on that port. `SECURITY.md` S1 says "only the gateway reaches `backend:8080`", which does not cover this route.
2. **Resource use is not bounded.**
   - Only the gateway has a memory limit in `compose.yaml`. Backend, UI, Postgres and Keycloak have no CPU or memory limits.
   - The jobs load every matching row: `findByStatus(IN_PROGRESS)` (`jobs/Jobs.java:84`), `deletions.findAll()` (`service/AccountService.java:65`), and `findByApplicantId(..).size()` (`Jobs.java:143`).
   - `@Async` evaluation and mail run on Spring's default executor. With virtual threads switched on (`application.yml` `spring.threads.virtual.enabled`), that executor has no limit on concurrency.
3. **No resilience on calls to other services.** Calls have timeouts (`config/ClientConfig.java`) but no retry and no circuit breaker. The only retry is a hand-written `Thread.sleep` loop for mail (`notification/NotificationService.java:101`). Approval makes remote calls inside a database transaction, with no compensation (`service/WorkflowService.java:121`). The build records this as gap E2.
4. **Operational targets are missing.** Every quality target (Q1 to Q8) was dropped by decision. As a result there is no availability, RTO or RPO statement, no backup or restore procedure, no design load, and no NFR table in `QUALITY.md`. There is also no CI pipeline. NFR-06, NFR-12, NFR-13, ARCH-19 and OPS-37 fail as a group.
5. **REUSE.md is not checked against the reuse catalogue, and leaves some own code unlisted.**
   - It does not name the catalogue entries it departs from: `http-client`, `ui-components`, `secrets-and-keys`, `architectural-patterns`.
   - It does not list the hand-written OAuth2 client-credentials token client (`client/ServiceTokenProvider.java`).
   - It does not list the hand-made retry loop or the JSON built in shell (`ui/docker/40-onboarding-config.sh`).
   - No design document names the patterns used.

## 2. Verdicts

### API
The served OpenAPI is the published upstream file, unchanged (`cmp` gives an identical file). So most API findings are upstream findings that the build carries over by decision D65.

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | met | CDM `input/cdm/onboarding-be-6b7b9d1.md` covers the business entities of onboarding-v1 and tier1-v2. |
| API-02 | SHOULD | not met | The schemas (`OnboardingRequest`, `Document`, `UpdateOnboardingTemplateRequestAllOf...`) are defined locally, with no link to the CDM. |
| API-03 | SHOULD | met | The OpenAPI is committed source served from `static/openapi`, and there is no springdoc in `pom.xml`. Upstream names such as `...InnerAllOfMimeType` suggest it was once generated from code. |
| API-10 | SHOULD | partly | `/onboardingStatus` is a collection with a singular name. |
| API-11 | SHOULD | met | GET reads, POST for controller actions (`submit`, `approve`, `reject`), PUT replaces, PATCH updates. |
| API-15 | SHOULD | met | No British spellings in property names (`organization`). |
| API-19 | SHOULD | met | No property names that describe a type, in a spot check. |
| API-22 | SHOULD | met | No `example: string`, `foo` or `test` placeholders found. |
| API-28 | SHOULD | met | Paths are documents, collections, or controllers (`/submit`, `/approve`). |
| API-30 | SHOULD | met | Details are at `/onboardingRequests/{onboardingRequestId}`. |
| API-35 | SHOULD | partly | Accept is set only in `SecurityAttributesClient.enabledCodes` and `EidasUserInfoClient`. It is missing on calls to IdP create, Keycloak admin, the token endpoint, Apprise and the validator. |
| API-49 | SHOULD | not met | `info.description` reads "OpenAPI definition for the Onboarding component of the SIMPL project", which states no business purpose. |
| API-50 | SHOULD | met | Resources use `id`. |
| API-51 | SHOULD | met | References are named after the relation (`participantType: {id}`, `mimeType: {id}`). |
| API-54 | SHOULD | not met | No identifier schema types with an `Id` suffix; identifiers are plain uuid strings. |
| API-55 | SHOULD | not applicable | No standard business identifier applies. |
| API-58 | SHOULD | met | Closed sets are declared as enums (`ExpirationTimeframeTimeUnit`, `CompositeRuleStrategy`, `ValidationRuleType`). |
| API-60 | SHOULD | met | Path parameters are required; optional paging parameters are `required: false`. |
| API-62 | MUST | not applicable | No Kafka (decision E4). |
| API-79 | SHOULD | not applicable | No topics. |
| API-80 | SHOULD | not applicable | No topics. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | The only central dependency is the governance authority's Keycloak and IAA services. |
| ARCH-02 | MUST | met | Other services are reached only through their APIs (`client/*`). |
| ARCH-04 | SHOULD | met | Six runtime dependencies (IdP, SAP, validator, eIDAS, Keycloak admin, Apprise), each used by a story. |
| ARCH-05 | SHOULD | met | The API exposes no database or framework fields. |
| ARCH-07 | MUST | partly | The app can run as several replicas (ShedLock `config/SchedulingConfig.java`, no session state). There is no chart to show this, and Postgres is a single instance. |
| ARCH-08 | SHOULD | partly | EUPL is named in the OpenAPI `info.license`, but there is no LICENSE file in `work/`. |
| ARCH-09 | SHOULD | met | No cloud-vendor SDKs. |
| ARCH-11 | SHOULD | met | The API is generic (templates, rules). |
| ARCH-13 | SHOULD | met | `docs/ARCHITECTURE.md` describes protocols and contracts, not participant internals. |
| ARCH-14 | SHOULD | not met | No resource requests or limits anywhere for the backend or UI, and no chart. |
| ARCH-17 | MUST | partly | Plain HTTP on every hop, documents not encrypted at rest (I2, I4 "owner"), and the backend trusts tokens without a signature check. |
| ARCH-18 | MUST | partly | Transactions, optimistic locking (`GlobalExceptionHandler.java:62`) and input validation are in place. The eIDAS envelope is not signed (S3), and approval can be left half done (E2). |
| ARCH-19 | MUST | not met | No backup, restore or replica plan (Q4 dropped). |
| ARCH-20 | MUST | partly | No e-mail addresses in logs, and retention and account deletion jobs exist. The audit log writes `preferred_username`, which can be an e-mail address, and documents are not encrypted. |
| ARCH-22 | SHOULD | not applicable | No service registry in scope or in the decisions. |
| ARCH-23 | SHOULD | partly | The README exists, but `info.description` is technical. |
| ARCH-24 | SHOULD | partly | Separate Dockerfiles and images, but no pipeline and no chart. |
| ARCH-25 | SHOULD | met | One capability: onboarding. |
| ARCH-26 | SHOULD | met | The service has its own database. |
| ARCH-27 | SHOULD | not met | Approval reaches the IdP and SAP by synchronous calls, and no events are published (E4, by decision). |
| ARCH-28 | SHOULD | met | Evaluation and mail run after commit and asynchronously (`EvaluationEngine.java:88`, `NotificationService.java:45`). |
| ARCH-30 | SHOULD | partly | `onboarding-notifier` also gets `view-realm` with no stated reason (`scripts/setup-onboarding-extras.py:78`). One database user owns both the schema and the runtime. |
| ARCH-31 | SHOULD | partly | The service checks ownership and input. Authentication and roles exist only at the gateway (E2), and the backend accepts unsigned tokens. |
| ARCH-33 | SHOULD | partly | Retry with backoff for mail only. |
| ARCH-34 | SHOULD | not met | No circuit breaker (D23 dropped). |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | partly | `ApprovalService.createParticipant` also assigns attributes. `Jobs.applyRetention` deletes the account and the request. `RequestService` is 647 lines covering nine concerns. |
| CODE-09 | MUST | met | No methods driven by flags. |
| CODE-11 | MUST | not met | Every service and client is injected as a concrete class (for example `WorkflowService` takes `ApprovalService` and `RequestService`). There are no interfaces. |
| CODE-14 | MUST | met | Identifiers are in English. |
| CODE-15 | MUST | met | Comments are in English. |
| CODE-16 | MUST | met | Code is generally clear and documented. |
| CODE-17 | MUST | partly | Single-letter names outside loops: `p`, `s` (`Paging.java:26`); `f`, `b` (`BusinessLog.java`); `r` throughout the services. |
| CODE-20 | MUST | partly | `Jobs.guarded` and the retention job log only `e.getMessage()` with no stack trace. `DocumentValidationClient:77` logs only the exception class name. |
| CODE-21 | SHOULD | not met | Logback with an own formatter, not the Log4J wrapper. |
| CODE-24 | MUST | met | Levels are mostly suitable (business events at INFO, job failures at WARN). |
| CODE-25 | SHOULD | partly | `handleStoreDown` logs ERROR on every request while the store is down. |
| CODE-30 | SHOULD | partly | traceId and spanId come from the MDC. Request ids are often inside the message text rather than as fields (`NotificationService.java:71`, `Jobs.java:156`). |
| CODE-32 | SHOULD | partly | The audit log writes `preferred_username` (`AdminAuditInterceptor.java:63`). |
| CODE-33 | SHOULD | not met | No shared base exception; there is a local `ApiException`. |
| CODE-34 | MUST | met | One `@RestControllerAdvice` (`GlobalExceptionHandler`); `ProblemWriter` mirrors it for filters. |
| CODE-35 | MUST | met | Covers application errors (`ApiException`), Java errors (fallback `Exception`) and third-party errors (DataAccess and RestClient, mapped to `DependencyException`). |
| CODE-36 | MUST | met | Each exception has a mapped status and a fixed message. |
| CODE-44 | SHOULD | not met | No error-code enum; the status code plus free text sets the type. |
| CODE-45 | SHOULD | partly | The gateway sits in front of 8397, but `ui-eidas-off` calls backend 8394 directly. |
| CODE-46 | SHOULD | not met | No circuit breaker. |
| CODE-48 | SHOULD | met | Constructor injection throughout. |
| CODE-50 | SHOULD | met | JSON on stdout. |
| CODE-52 | SHOULD | partly | The own JSON format follows D29, and the match with the common Simpl format is not shown. |
| CODE-54 | MUST | partly | See CODE-06, CODE-11 and CODE-17. |
| CODE-55 | SHOULD | partly | Spotless for Java and eslint plus prettier for TypeScript. No linting for shell, Python or YAML. |

### DATA
The CDM is an input. The build added no domain concept.

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | Mermaid class diagram in the CDM file. |
| DATA-02 | SHOULD | not met | No LDM, although the component persists data. |
| DATA-03 | SHOULD | not met | No PDM; only `V1__schema.sql`. |
| DATA-04 | SHOULD | met | Business terms. |
| DATA-05 | SHOULD | met | No uuids or audit fields. |
| DATA-06 | SHOULD | partly | `OnboardingDocument.MimeType` and `Type` repeat what the association to `OnboardingDocumentTemplate` already gives. |
| DATA-07 | SHOULD | met | Status and type attributes list their values. |
| DATA-08 | SHOULD | met | Association labels are verbs ("includes", "manages", "produces"). |
| DATA-09 | SHOULD | met | UML classes with noun names. |
| DATA-10 | SHOULD | partly | Most attributes have no type at all. |
| DATA-11 | SHOULD | met | No boolean flags. |
| DATA-12 | SHOULD | met | No generic timestamps. The glossary marks the request and status-change dates as "to add". |
| DATA-13 | SHOULD | met | Multiplicities at both ends. |
| DATA-14 | SHOULD | met | No DTO classes. |
| DATA-15 | SHOULD | met | Business concepts only. |
| DATA-16 | SHOULD | partly | `ExpirationTimeframe` and `ParticipantType` appear on both request and template. This is copy semantics, but not marked as such. |
| DATA-17 | SHOULD | not applicable | No LDM (see DATA-02). |
| DATA-19 | SHOULD | not applicable | No LDM. |
| DATA-20 | SHOULD | not applicable | No LDM. |
| DATA-21 | SHOULD | not applicable | No LDM. |
| DATA-22 | SHOULD | not applicable | No PDM (see DATA-03). |
| DATA-23 | SHOULD | not applicable | No PDM. |
| DATA-24 | SHOULD | not applicable | No PDM. |
| DATA-25 | SHOULD | not applicable | No PDM. |
| DATA-26 | MUST | met | No domain change in the build. |
| DATA-27 | MUST | met | Same reason. |
| DATA-28 | MUST | partly | `ARCHITECTURE.md` says "a non-final request past its timeframe" expires, but the code expires only IN_PROGRESS (`Jobs.java:84`). It places the JPA entities in a `domain` package; they are in `persistence`. |
| DATA-29 | MUST | partly | The CDM (commit 6b7b9d1) and the API (1.7.2) are versioned separately, and the build ships no CDM next to its served API. |

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | `input/decisions/glossary.md` has a CDM column, but some terms map to "none" or "to add", and the build has no glossary of its own. |
| DDD-14 | MUST | met | IdP and SAP translation sits in `client/IdentityProviderClient.java` and `SecurityAttributesClient.java`; the API uses its own terms. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Separate images and builds for backend and UI. |
| MACH-02 | MUST | met | APIs only. |
| MACH-03 | MUST | met | The published OpenAPI is served. Schemathesis ran 5,826 cases against it. |
| MACH-06 | SHOULD | met | No state between requests. The token cache (`ServiceTokenProvider`) holds two entries per instance and is harmless. |
| MACH-07 | MUST | partly | Configuration comes from the environment. However, `.env` with client secrets is in the build tree, `compose.yaml` has `KC_BOOTSTRAP_ADMIN_PASSWORD: admin`, and `application.yml` defaults point at `stubs` and `keycloak` hosts. |
| MACH-09 | SHOULD | met | Containers, `server.shutdown: graceful`, 20 s phase timeout, health checks. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | Own Postgres database. |
| MSV-04 | MUST | not applicable | No event consumers. |
| MSV-06 | MUST | partly | Timeouts are defined (2 s connect, 10 s read) and the caller sees 503 or the dependency's status. There is no retry or backoff except for mail (D23 dropped). |
| MSV-09 | MUST | met | traceparent goes out through the RestClient builder (`ClientConfig.java`). `ContextPropagatingTaskDecorator` carries it into async work. traceId is in every log line. |
| MSV-10 | SHOULD | partly | Structured logs, but no metrics endpoint (D56). |

### NFR

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | not met | No container limits. Job queries load everything. The async executor has no limit. |
| NFR-06 | MUST | not met | No availability target, RTO, RPO or backup procedure. |
| NFR-08 | SHOULD | partly | JSON logs with traceId and trace propagation. No metrics; export is switched off. |
| NFR-11 | SHOULD | met | Configuration by environment and the runtime `config.json`. No host-specific paths. |
| NFR-12 | SHOULD | not met | No design load stated (Q5 dropped). |
| NFR-13 | MUST | not met | `QUALITY.md` has no NFR table, and the dropped targets are not listed as "not measured". |

### OPS

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | WireMock stubs and seeded test users only. |
| OPS-03 | SHOULD | not applicable | No production data. |
| OPS-17 | SHOULD | not applicable | Cannot be seen from the build tree. |
| OPS-29 | SHOULD | not applicable | No chart. |
| OPS-37 | MUST | not met | No CI pipeline file. Spotless and eslint exist but are not wired into a pipeline. |

### OWA / OWASP / OWT

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWA-API8 | SHOULD | partly | nosniff and no-store on every answer (`ResponseHeadersFilter.java`), CORS empty by default. The spec states no TLS or CORS rule, and the UI sends no CSP. |
| OWASP-01 | MUST | partly | See the OWT rows. |
| OWASP-05 | MUST | met | Threat model with a status column in `docs/SECURITY.md`. |
| OWASP-10 | MUST | partly | Admin changes are audited (`AdminAuditInterceptor`). 401, 403 and validation failures are not logged as security events, and there is no monitoring. |
| OWT-A02 | MUST | met | Actuator exposes `health,info` only with `show-details: never`. `include-stacktrace: never`. Errors are sanitised. |
| OWT-A04 | MUST | partly | Standard libraries for crypto. No TLS in the stack, no encryption at rest, test secrets in `.env`. |
| OWT-A07 | MUST | partly | By decision (E2) the backend does not validate tokens, and `JWTParser.parse` accepts unsigned tokens. Brute-force protection is on in the authority realm. No credentials in URLs. |
| OWT-A08 | MUST | partly | Images pinned by digest and Jackson tree parsing only. The eIDAS envelope is used with no signature check (S3, D69 dropped). |
| OWT-A09 | MUST | partly | Audit and business logs exist. No alerting, and 403s are not logged. |
| OWT-A10 | MUST | partly | Defined problem outcomes, and the "not notary means own requests only" check fails closed (`RequestService.java:122`). Approval can leave a remote participant with no local change (E2). |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | Nimbus decodes tokens. The OAuth2 client-credentials grant and token cache are hand-written (`client/ServiceTokenProvider.java`) instead of using Spring Security's OAuth2 client. |
| REUSE-02 | SHOULD | partly | Own base58 decoder (`service/Base58.java`). JSON is built by heredoc and `sed` escaping in `ui/docker/40-onboarding-config.sh`. JWT claims are decoded twice (`CallerResolver` and `AdminAuditInterceptor`). |
| REUSE-03 | SHOULD | met | Postgres, Keycloak, ShedLock on the framework scheduler, Apprise, and the gateway. |
| REUSE-04 | MUST | met | RFC 9457 problem+json, OAuth2/OIDC, OpenAPI, no custom headers. |
| REUSE-05 | SHOULD | partly | E7 covers the choices, but `REUSE.md` does not refer to the catalogue: `simpl-http-client`, `participant-fe-components` and OpenBao are not used and no reason is given there. |
| REUSE-06 | SHOULD | not met | No design note names a pattern. The patterns in the code (transactional events after commit, a distributed lock for jobs, snapshotting the template, translators per dependency) are not named, and retry and circuit breaker are absent. |
| REUSE-07 | MUST | partly | `REUSE.md` is a list of libraries and licences, not a decision per capability. |
| REUSE-09 | SHOULD | met | No vendored or patched code. The log formatter uses Boot's `StructuredLogFormatter` extension point. |

### SEC

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | `docs/SECURITY.md`. |
| SEC-02 | MUST | not applicable | The guideline document is not available. |
| SEC-07 | SHOULD | partly | Keycloak OIDC at the gateway and in the UI (PKCE, `auth.service.ts:108`). The service itself does not validate tokens. |
| SEC-11 | SHOULD | not met | No log shipping (R2, "owner"). |
| SEC-12 | SHOULD | partly | The upstream route table is used unchanged. DELETE `/onboardingRequests/{id}` has no route (D26). |
| SEC-13 | SHOULD | not applicable | No Tier 2. |
| SEC-15 | SHOULD | not applicable | No agent-to-agent calls. |
| SEC-22 | SHOULD | partly | Service accounts `onboarding-sa` and `onboarding-notifier`. Keycloak bootstraps with `admin/admin`. |
| SEC-23 | SHOULD | met | Rights are given through realm and client roles. |

### SOA / UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SOA-05 | SHOULD | partly | Reads and local writes need only Postgres. The contract does not say which operations depend on the IdP, SAP or the validator. |
| UX-01 | MUST | not applicable | The UX guidelines are not available. |

## 3. Disagreements with the build's own documents

1. **SECURITY.md S1, "done (test stack)".** It says only the gateway reaches the backend inside compose. But `ui-eidas-off` sends browser traffic straight to `backend-eidas-off:8394`. In that path nothing checks a token signature, and an unsigned token with `realm_access.roles: [NOTARY]` works. I rate this partly, not done.
2. **SECURITY.md D1, "done (limits)".** Body and page limits are there. Job queries, the async executor and container resources have no limits. QUALITY.md does not mention these either.
3. **REUSE.md "Written for this build".** It lists "clients" in general, but not that the OAuth2 client-credentials flow and the token cache are own code (a security function under REUSE-01). It does not mention the hand-written retry loop or the shell JSON writer.
4. **REUSE.md / DEVIATIONS.md on Base58.** The decoder is justified only against a GPL library. Permissively licensed Base58 code exists (for example in bitcoinj, Apache-2.0), so the reason is incomplete.
5. **REUSE.md as a whole.** It is a library and licence inventory and is never compared with `reuse-catalogue.yaml`. The build does not say why `simpl-http-client`, `participant-fe-components` and OpenBao were not used, although the E7 decision covers most of this.
6. **QUALITY.md** reports test and fuzz results as the quality evidence. It has no NFR table and does not say that the availability, load and backup targets were dropped. I rate NFR-13 not met. The build presents its quality as covered.
7. **QUALITY.md "Code conventions: clients wrap every outbound call"** is accurate. It leaves out that there is no retry or circuit breaker for calls other than mail (MSV-06, CODE-46).
8. **ARCHITECTURE.md** has two errors: the expiry rule ("a non-final request") differs from the code (IN_PROGRESS only), and the package table names a `domain` package for the entities, which are in `persistence`.

Where I agree with the build: it lists `enable_lazy_load_no_trans`, the in-memory mail retry and gap E2 openly in QUALITY.md and DEVIATIONS.md.

## 4. Findings for the next run

1. **E2 / build profile.** If the backend relies on the gateway, the profile should forbid any compose service that reaches the backend without it. It should either route the eIDAS-off UI through a second gateway prefix, or have the backend refuse `alg: none` (`SignedJWT.parse`) even without a signature check. That costs nothing and stays close to upstream.
2. **Dropped Q decisions.** Dropping Q1 to Q8 left the MUST rules NFR-06, NFR-13 and ARCH-19 with nothing to check against. Either keep a minimal Q4 and Q5, or add a decision telling the writer to list every NFR as "not measured, reason: dropped by Q-x" in QUALITY.md.
3. **Brief for container limits.** Add a profile line: every service in compose has `mem_limit` and `cpus`, and the `@Async` executor gets a bounded pool even when virtual threads are on.
4. **Brief for unbounded queries.** Ask that job queries are paged or batched (for example `findTop100ByStatus...` in a loop) and that QUALITY.md says it checked this.
5. **REUSE.md template.** Give the writer a fixed table with one row per `reuse-catalogue.yaml` capability (reused / not reused + reason / not applicable), plus a section "own code in security, parsing or infrastructure". This makes REUSE-05 and REUSE-07 checkable.
6. **Patterns (REUSE-06).** Ask `ARCHITECTURE.md` to name the patterns it uses (transactional outbox or not, distributed lock, anti-corruption layer per dependency, retry, circuit breaker) and where each one is used.
7. **D23 dropped.** The project rules ARCH-33, ARCH-34 and CODE-46 still expect retry and circuit breakers. Either restore a minimal D23 (Resilience4j, idempotent GETs only) or state in the decisions that these rules are waived for this component.
8. **Pipeline (OPS-37).** Ask for a `.gitlab-ci.yml` with lint, format, test and scan jobs, even if the factory does not run it.
9. **Data models.** DATA-02/03 expect an LDM and a PDM for a component with a database. Ask step 50 for a Mermaid PDM generated from `V1__schema.sql`, or record a waiver.
10. **Exceptions (CODE-33, CODE-44).** If a shared Simpl exception library exists, put it in the reuse catalogue. Otherwise ask for an error-code enum per category.
11. **Upstream OpenAPI findings (API-02, API-49, API-54).** These should go to the spec owners as a finding list, since D65 keeps the build on the published file.
