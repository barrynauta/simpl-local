# Design review

Scope: Onboarding run 4 build (`work/`), checked against the 153 rules in `input/rules.json` whose `check` is `review` and whose `steps` include 70. I formed each verdict from the code, configuration and docs first. Only then did I read `REUSE.md`, `QUALITY.md`, `DEVIATIONS.md` and `docs/rules-audit.md`.

## 1. In short

**Rules reviewed: 153** (52 MUST, 101 SHOULD).

| Level | met | partly | not met | not applicable |
|---|---|---|---|---|
| MUST | 18 | 17 | 10 | 7 |
| SHOULD | 39 | 18 | 21 | 23 |
| **All** | **57** | **35** | **31** | **30** |

| Prefix | met | partly | not met | n/a |
|---|---|---|---|---|
| DDD (2) | 1 | 1 | 0 | 0 |
| MACH (6) | 5 | 1 | 0 | 0 |
| MSV (5) | 2 | 2 | 0 | 1 |
| OWT / OWA (7) | 1 | 3 | 3 | 0 |
| REUSE (8) | 5 | 3 | 0 | 0 |
| NFR (6) | 1 | 3 | 2 | 0 |
| SOA (1) | 0 | 1 | 0 | 0 |
| API (21) | 11 | 4 | 3 | 3 |
| CODE (25) | 12 | 6 | 7 | 0 |
| ARCH (25) | 11 | 8 | 6 | 0 |
| DATA (28) | 1 | 3 | 7 | 17 |
| SEC (9) | 4 | 0 | 0 | 5 |
| OPS (6) | 2 | 0 | 1 | 3 |
| OWASP (3) | 1 | 0 | 2 | 0 |
| UX (1) | 0 | 0 | 0 | 1 |

**The five most important findings**

1. **Anyone on the host can bypass the gateway.** The backend decodes bearer tokens without checking the signature (`web/Caller.java:48-53`). This was decided (E2). But the full API, not just the actuator, is also published on `127.0.0.1:8397`, and the eIDAS-off backend on `127.0.0.1:8394` (`compose.yml:150,174`). So any local process can send a made-up token with any role. Threat S1 is marked "done" in `docs/architecture.md`, which overstates it. The fuzzer itself ran against 8397 with forged-free but unchecked tokens.
2. **Approval can stop halfway and leave no trace.** `RequestService.approveNow` (`:522-527`) calls the Identity Provider (`createParticipant`) and then the Security Attributes Provider (`assignIdentityAttributes`) inside the database transaction. There is no compensation, retry or circuit breaker (D17 and D23 settled that way). `GlobalExceptionHandler.api` (`:63-66`) does not log `ApiException`, so a failed approval that leaves an orphan participant behind writes no log line with the request id.
3. **Resource use is not fully bounded.** `client/Http.java:25-28` builds a new JDK `HttpClient` (its own connection pool and selector thread) on every outgoing call. `Jobs.expire` loads every IN_PROGRESS request each interval (2 s in the stack) (`Jobs.java:101`), and `deleteAccounts` uses `findAll()` (`:150`). No container has a CPU limit, and Keycloak has no memory limit. `Notifier` sleeps between retries on a pool that falls back to `CallerRunsPolicy`, so request threads can end up blocked.
4. **`REUSE.md` is neither fully accurate nor complete.**
   - It says token claims are "read with Jackson", but `Caller` uses Nimbus `JWTParser`.
   - It lists a "CycloneDX Maven plugin" that is not in `pom.xml`.
   - It does not mention several things the build wrote itself: an OAuth2 client-credentials flow with token cache (`ServiceToken.java`), a Base58 codec, W3C `traceparent` parsing, and a custom JSON log formatter.
5. **Operations and enforcement gaps.**
   - No metrics endpoint, no trace export, no availability, RTO, RPO or backup statement, and no NFR table. These follow the settled decisions (D56, Q1 to Q8 dropped).
   - No Java formatter or linter, no ESLint, Prettier configured but not installed, and no CI pipeline (CODE-54, CODE-55, OPS-37).
   - Client secrets are committed as defaults in `compose.yml:12,15`.

## 2. Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | `docs/glossary.md` maps terms to CDM classes, but 24 of 53 schemas in `onboarding-v1.yaml` are missing from it (for example `Remark`, `CompositeRuleStrategy`, `EidasAttributeCondition`, `UserOnboardingData`). |
| DDD-14 | MUST | met | Translation to the IdP, SAP and validator models sits only in `client/Clients.java`. The API uses Onboarding terms. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Own Dockerfile and compose service per component. Nothing needs to be deployed together with it. |
| MACH-02 | MUST | met | Other components are reached only over REST (`Clients`, `KeycloakAdmin`, `Notifier`). No foreign store is used. |
| MACH-03 | MUST | met | The controllers' paths match the published OpenAPI one to one. The served YAML is byte-identical to `input/specs/api/onboarding-be/`. |
| MACH-06 | SHOULD | met | No session state. The token cache is per instance and harmless. Evaluation is recovered by the stuck job. Jobs use advisory locks. |
| MACH-07 | MUST | partly | All settings come from environment variables (`application.yml`), but `compose.yml:12,15` commits literal client secrets as defaults, and Keycloak uses `admin/admin` (`:57-58`). |
| MACH-09 | SHOULD | met | `server.shutdown: graceful`, 20 s shutdown phase, executor waits on shutdown, liveness and readiness probes, non-root image. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | Own PostgreSQL schema managed by Flyway. The second backend is the same service, not another one. |
| MSV-04 | MUST | n/a | No events (E4). |
| MSV-06 | MUST | partly | Connect, read and validation timeouts are set, and the caller gets 503 or the dependency's status (`DependencyException`). There are no retries with backoff for IdP, SAP or Keycloak (D23 dropped). |
| MSV-09 | MUST | met | `TraceContext` reads or creates `traceparent`, puts it in MDC on every log line, sends it on every outgoing call (`Http.java:33-36`), and carries it across threads with `wrap`. |
| MSV-10 | SHOULD | partly | Structured JSON logs. The actuator exposes `health` only, with no metrics (D56). |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Actuator exposes `health` only with `show-details: never`. Stack traces and messages are off. CORS is empty by default (`WebConfig.java:32-41`). Problem bodies use fixed texts. |
| OWT-A04 | MUST | partly | No home-made crypto and no secrets in logs. But all traffic is plain HTTP (E5), documents are stored unencrypted, and secrets sit in `compose.yml`. |
| OWT-A07 | MUST | not met | The backend checks no signature, issuer, audience or expiry (`Caller.java:48-53`, E2). The gateway does it, but the backend is also reachable directly on 8397 and 8394. |
| OWT-A08 | MUST | not met | The eIDAS `smssp_response` envelope is used without a signature check (`Clients.eidasAttributes`, D69 dropped, threat S3 gap). Images are pinned by digest. |
| OWT-A09 | MUST | not met | The backend logs no access denials or 401s. The business log covers four request events only (D29). Template and rule changes are not audited (threat T4). |
| OWT-A10 | MUST | partly | Errors map to defined problems and the store being down gives 503. But a half-done approval across systems is possible (threat E2), and the backend does not fail closed on a forged token. |
| OWA-API8 | SHOULD | partly | CORS decision and `nosniff`/`no-store` headers (`RequestFilter.java:37-38`), no verbose errors. The stack runs on http. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | Nimbus parses the JWT and Keycloak issues tokens. But `ServiceToken.java` hand-rolls the client-credentials flow and token cache instead of using Spring Security's OAuth2 client. |
| REUSE-02 | SHOULD | partly | Jackson, Tika and `ProblemDetail` are used. But there is a hand-written `Base58.java`, a regex `traceparent` parser (`TraceContext.java:14`), and the eIDAS envelope is unwrapped by guessing key names (`Clients.unwrap`). |
| REUSE-03 | SHOULD | met | PostgreSQL, Keycloak, Spring `@Scheduled` with advisory locks, Apprise and the gateway are all products. No own queue or token issuer. |
| REUSE-04 | MUST | met | RFC 9457 problems, OIDC, JSON, W3C trace context. No custom auth headers. |
| REUSE-05 | SHOULD | met | Every catalogue entry has a row in `REUSE.md` with a reason. The `simpl-http-client` and `participant-fe-components` departures are justified by E7. |
| REUSE-06 | SHOULD | met | Named patterns in `docs/architecture.md` §4 and `REUSE.md`. Small over-claims: "defence in depth" for authentication, and "no partial state" contradicts threat E2. |
| REUSE-07 | MUST | partly | `REUSE.md` exists but is wrong on token claims (Jackson vs Nimbus) and on the CycloneDX plugin (not in `pom.xml`), and leaves out the own `ServiceToken`, `Base58`, `TraceContext` and `JsonLineFormatter`. |
| REUSE-09 | SHOULD | met | Spring is extended through `StructuredLogFormatter`, `ResponseEntityExceptionHandler` and an argument resolver. No vendored or patched code. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Bounded: Hikari pool of 10, worker pool of 8 with a queue of 1,000, page size capped at 100, body capped at 16 MiB. Unbounded: a new `HttpClient` per call (`Http.java:25`), full scans in `Jobs`, no CPU limits, Keycloak without a memory limit. |
| NFR-06 | MUST | not met | No availability target, RTO, RPO, backup or tested restore (Q4 dropped). |
| NFR-08 | SHOULD | partly | JSON logs with trace id and outgoing trace propagation. No metrics and no trace export. |
| NFR-11 | SHOULD | met | Everything is set through environment variables and the runtime-generated UI config. Nit: the image defaults point at stack hosts (`http://stubs:8080`). |
| NFR-12 | SHOULD | not met | No design load stated (Q5 dropped). The stateless design and advisory locks are described, but the load is not. |
| NFR-13 | MUST | partly | Coverage and fuzzing are measured in `QUALITY.md`. There is no NFR table with target, measured value and verdict. |
| SOA-05 | SHOULD | partly | Reads and template operations work while IdP or SAP is down. The contract does not say which operations depend on which service. |

### API

Rules marked "(contract)" judge the published OpenAPI, which the build serves unchanged (D65). Those findings belong to the API owners, not to the code writer.

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | partly | The CDM exists only as `input/cdm/onboarding-be-6b7b9d1.md`. It is not shipped next to the API in `work/`. |
| API-02 | SHOULD | not met | (contract) Schemas are defined locally with no reference to the CDM. |
| API-03 | SHOULD | met | The OpenAPI is committed source (identical to the published file). No springdoc. |
| API-10 | SHOULD | partly | (contract) `/onboardingStatus` is a singular collection. The other collections are plural. |
| API-11 | SHOULD | met | GET reads. POST is used for create and for the controllers (`submit`, `approve`). PUT, PATCH and DELETE fit. No GET has a body. |
| API-15 | SHOULD | met | No British spellings found in property names. |
| API-19 | SHOULD | met | No type-style names found (no `stringValue`-style properties). |
| API-22 | SHOULD | met | No `string`, `foo` or `test` placeholder examples found. |
| API-28 | SHOULD | met | Documents, collections and verb controllers on documents. |
| API-30 | SHOULD | met | `/onboardingRequests/{onboardingRequestId}` and similar. |
| API-35 | SHOULD | partly | Only `Clients.validate` sets `Accept`. The UI's generated clients do set it. |
| API-49 | SHOULD | not met | (contract) `info.description` is technical: "OpenAPI definition for the Onboarding component...". |
| API-50 | SHOULD | met | Resource identifiers are named `id`. |
| API-51 | SHOULD | partly | (contract) `participantType` is named after the relation, but `participantId` and `credentialId` are named after the target's id. |
| API-54 | SHOULD | not met | (contract) No identifier schema types ending in `Id`. |
| API-55 | SHOULD | met | No standard business identifier applies. |
| API-58 | SHOULD | met | Spot check: closed lists such as status and time unit are enums. |
| API-60 | SHOULD | met | Spot check: required parameters are flagged. |
| API-62 | MUST | n/a | No Kafka. |
| API-79 | SHOULD | n/a | No topics. |
| API-80 | SHOULD | n/a | No topics. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | partly | `RequestService.changeStatus` (`:468-493`) changes state, writes the business log and sends mail. `RequestService` has 20 collaborators. |
| CODE-09 | MUST | met | No flag-driven merged methods found. `load`, `loadAsOwner` and `loadAsNotary` are kept separate. |
| CODE-11 | MUST | not met | Services depend on concrete classes (`Clients`, `Mails`, `EvaluationService`). There is a cycle between `RequestService` and `EvaluationService`, broken with `@Lazy`. |
| CODE-14 | MUST | met | English identifiers. |
| CODE-15 | MUST | met | English comments. |
| CODE-16 | MUST | partly | Readable overall, but `RequestService` is 828 lines and the class names are generic. |
| CODE-17 | MUST | partly | Classes named `Checks`, `Mails`, `Jobs`, `Http`, `Clients`, `Dtos`. Single-letter names (`r`, `c`, `x`, `s`, `p`, `tq`) are used well beyond loops. |
| CODE-20 | MUST | partly | Jobs and evaluation log with ids. Dependency failures on approve, create or eIDAS fetch become an `ApiException` that is never logged (`GlobalExceptionHandler.java:63-66`). |
| CODE-21 | SHOULD | not met | Logback with an own formatter, not the Log4J wrapper. |
| CODE-24 | MUST | met | Levels fit the event: warn for retries and job items, error for gave-up, store down and unexpected errors. |
| CODE-25 | SHOULD | met | Error level is used only for investigation-worthy cases. |
| CODE-30 | SHOULD | met | MDC `traceId` and `spanId`, plus key-value `onboardingRequestId` and `job`. |
| CODE-32 | SHOULD | met | E-mail addresses and tokens are not logged. The business log carries `user_id` (sub) and the organisation name. |
| CODE-33 | SHOULD | not met | Own `ApiException`. No shared base exception. |
| CODE-34 | MUST | met | One `@RestControllerAdvice` (`GlobalExceptionHandler`). |
| CODE-35 | MUST | met | The handler covers application exceptions, Spring MVC, JPA/JDBC and Tomcat exceptions. |
| CODE-36 | MUST | met | Status, type, title and detail per status (`ProblemTypes.java`). |
| CODE-44 | SHOULD | not met | `HttpStatus` plus free text. No error-code enum. |
| CODE-45 | SHOULD | partly | The gateway is the path in compose, but the backend API is published directly on 8397 and 8394. |
| CODE-46 | SHOULD | not met | No circuit breaker (D23 dropped). |
| CODE-48 | SHOULD | met | Constructor injection throughout. |
| CODE-50 | SHOULD | met | JSON logs to stdout. |
| CODE-52 | SHOULD | partly | Follows the D56 format (key `logger`), not the Simpl common log format. |
| CODE-54 | MUST | not met | No formatter or linter configuration (see CODE-55). |
| CODE-55 | SHOULD | not met | Java: none. UI: `.prettierrc` exists but Prettier is not installed, and there is no ESLint. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | No hidden central dependency beyond governance. |
| ARCH-02 | MUST | met | Others depend only on the published API. |
| ARCH-04 | SHOULD | met | Every dependency (IdP, SAP, validator, eIDAS, Keycloak admin, Apprise) has a use case. |
| ARCH-05 | SHOULD | met | No database or framework detail in the schemas. |
| ARCH-07 | MUST | met | Stateless design. Advisory locks let several replicas run (`Jobs.locked`). |
| ARCH-08 | SHOULD | not met | No LICENSE file in `work/`. |
| ARCH-09 | SHOULD | met | No cloud-vendor SDK. |
| ARCH-11 | SHOULD | met | Generic REST resources. |
| ARCH-13 | SHOULD | partly | `docs/architecture.md` §1 and §3 describe the contracts with IdP, SAP and the validator, but briefly. |
| ARCH-14 | SHOULD | partly | `mem_limit` set and `MaxRAMPercentage=70`. No CPU limits, no Helm resources. |
| ARCH-17 | MUST | partly | Access control at the gateway plus owner checks in the service. No TLS and no encryption at rest. |
| ARCH-18 | MUST | partly | Transactions, input checks and optimistic-lock handling. Cross-system approval is not atomic (threat E2). |
| ARCH-19 | MUST | not met | No backup or recovery (Q4 dropped). One replica in compose. |
| ARCH-20 | MUST | partly | Retention job, no PII in logs. Documents are not encrypted. |
| ARCH-22 | SHOULD | not met | No catalogue or registry entry. |
| ARCH-23 | SHOULD | met | `docs/README.md`, `docs/api-notes.md`, `info.description`. |
| ARCH-24 | SHOULD | partly | Own image, but no own pipeline. |
| ARCH-25 | SHOULD | met | One capability: onboarding. |
| ARCH-26 | SHOULD | met | The database is used by this service only. |
| ARCH-27 | SHOULD | not met | No events (E4, by decision). |
| ARCH-28 | SHOULD | met | Evaluation and mail run after commit on the worker pool. |
| ARCH-30 | SHOULD | partly | `test-client` gets only view and query rights (`iaa/setup-extra.py:37`). `onboarding-sa` needs realm-wide manage-users (D72 dropped). |
| ARCH-31 | SHOULD | partly | The service checks ownership and input (`RequestService.load`). It checks no token and no role (E2). |
| ARCH-33 | SHOULD | not met | Retries exist only in `Notifier`. |
| ARCH-34 | SHOULD | not met | No circuit breaker. |

### DATA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | The CDM exists, as an input. |
| DATA-02 | SHOULD | partly | The LDM is a mermaid ER diagram in `docs/architecture.md` §3a. |
| DATA-03 | SHOULD | not met | No PDM. |
| DATA-04 to DATA-16 (13 rules) | SHOULD | n/a | These judge the input CDM, which the build neither authored nor changed. Belongs to step 23. |
| DATA-17 | SHOULD | not met | The LDM is ER notation, not UML. |
| DATA-19 | SHOULD | not met | No types or keys in the LDM. |
| DATA-20 | SHOULD | partly | The ER crow's-foot notation shows cardinality. |
| DATA-21 | SHOULD | n/a | No many-to-many association with its own data. |
| DATA-22 to DATA-25 (4 rules) | SHOULD | not met | No PDM. Indexes and keys exist only in `V1__schema.sql`. |
| DATA-26 to DATA-28 (3 rules) | MUST | n/a | No domain change in this build. |
| DATA-29 | MUST | partly | The CDM stays in `input/`; only the API is in `work/`. They are not versioned together. |

### SEC

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | `docs/architecture.md` §6, with a status per threat. |
| SEC-02 | MUST | n/a | The guideline is not available. |
| SEC-07 | SHOULD | met | Keycloak OIDC through the gateway. The OpenAPI declares OAuth2 schemes. |
| SEC-11 | SHOULD | n/a | No ELK in the stack. Logs go to stdout. |
| SEC-12 | SHOULD | met | The upstream route table is used unchanged. |
| SEC-13 | SHOULD | n/a | Tier 1 component. |
| SEC-15 | SHOULD | n/a | No agent-to-agent calls. |
| SEC-22 | SHOULD | n/a | No agent administration. |
| SEC-23 | SHOULD | met | Rights come from realm and client roles. |

### OPS, OWASP, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic users and fixtures. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17 | SHOULD | n/a | No repository hosting in the build. |
| OPS-29 | SHOULD | n/a | No Helm. |
| OPS-37 | MUST | not met | No pipeline. |
| OWASP-01 | MUST | not met | Follows from OWT-A07, OWT-A08 and OWT-A09. |
| OWASP-05 | MUST | met | Threat table in `docs/architecture.md` §6.3. |
| OWASP-10 | MUST | not met | No logging of access denials or validation failures. |
| UX-01 | MUST | n/a | The UX guidelines are not available. |

## 3. Disagreements with the build's own documents

**The build reports these as met; I find them partly met:**

- **REUSE-01:** `ServiceToken.java` is an own OAuth2 client-credentials client with its own token cache.
- **REUSE-07:** `REUSE.md` says claims are read "with Jackson", but `Caller.java:50` uses Nimbus. It lists a CycloneDX Maven plugin that `pom.xml` does not have. It leaves out `Base58`, `ServiceToken`, `TraceContext` and `JsonLineFormatter` as own builds.
- **MACH-07:** literal client secrets are committed as defaults in `compose.yml:12,15`.
- **DDD-03:** 24 of 53 API schemas are missing from the glossary.
- **CODE-06, CODE-16, CODE-17:** an 828-line service class with 20 collaborators, generic class names and single-letter variables.
- **CODE-20:** dependency failures that become `ApiException` are never logged.
- **CODE-45:** the full API is published directly on 8397 and 8394.
- **ARCH-14, ARCH-18, ARCH-20, ARCH-30:** see the evidence in the ARCH table.
- **API-01:** no CDM in `work/`.
- **DATA-29:** the build counts it as not applicable; I find it partly met, because the CDM and the API do not live together.

**Claims in the build's documents that the code does not support:**

- **Threat S1 "done"** (`docs/architecture.md` §6.3). The loopback binding stops LAN access, but on the host the full API still accepts unsigned tokens, and the fuzzer used that route.
- **The pattern table says "no partial state (D2)"** for dependencies, while threat row E2 in the same document admits a half-done approval.
- **NFR-05 note in `rules-audit.md`:** it says there is "no page-size maximum (D16 dropped)", but the code caps the page size at 100 (`RequestService.java:297`). It also misses the per-call `HttpClient` and the unbounded job scans.
- **Coverage:** `QUALITY.md` says 80.2% line coverage, while `rules-audit.md` and `DEVIATIONS.md` say 79.7%.

**The other way round:**

- **ARCH-13:** the build says not met; I find it partly met (`docs/architecture.md` describes the contracts).
- **DATA-21:** the build says not met; I find it not applicable.
- **DATA-04 to DATA-16:** the build counts these as followed. They are not applicable to the build, since they judge an input it did not write.

**On wording:** for about 25 rules (for example OWT-A07, NFR-06, MSV-06) the build says "decision overrides rule". I agree the decisions explain them, and I score them as not met or partly met on the facts.

## 4. Findings for the next run

1. **Waived MUST rules.** O42 and E2 dropped Q1 to Q8, D23 and token validation, so several MUST rules (NFR-06, NFR-13, OWT-A07, OWT-A10, MSV-06) now fail by design. Either `rules.json` should mark them as waived per decision, so review reports a waiver rather than a failure, or the decisions should keep a minimum: per-dependency retry with backoff, an RTO and RPO sentence, and an NFR table even if every row says "not measured".
2. **E5 "one port" exposes the API.** The brief should separate the management port (`management.server.port`) and publish only that. The eIDAS-off and store-down backends should be reached through a second gateway route or a fake token checker, so no host port accepts unsigned tokens.
3. **Ban per-call client construction.** Name it in the brief or as a rule hint: one shared `RestClient` or `HttpClient` bean per dependency. Also bound the job queries (paged or limited scans) and set `cpus` on every compose service.
4. **Client-credentials reuse.** Add Spring Security's OAuth2 client to the catalogue, or name it in E7, so `ServiceToken` is not rebuilt by hand. Also have step 50 list every own-written utility in `REUSE.md`, and check that every library it names is present in `pom.xml` or `package.json`.
5. **Cheap enforcement.** Ask the brief for Spotless, ESLint and installed Prettier, plus a minimal `.gitlab-ci.yml` with lint, test and Trivy jobs. This closes CODE-54, CODE-55, OPS-37 and parts of OWT-A03 at low cost.
6. **Secrets.** Generate a `.env` at `stack.sh up` instead of committing literal defaults in `compose.yml`.
7. **Logging.** Decide CODE-21 and CODE-52 (Simpl LogWrapper or Logback) and give the format to the build. Require that a failed dependency call (`ApiException` from `DependencyException`) is logged with the request id.
8. **Scope of rules at step 70.** Move DATA-04 to DATA-16 and the contract-shape API rules (API-02, API-10, API-49, API-54) to the steps that own the CDM and the contract, or mark them as owner items under D65, so step 70 stops scoring inputs.
9. **Data model deliverables.** Ask for UML LDM and PDM generated from the Flyway schema, and ship a copy of the CDM next to the OpenAPI in `work/`.
10. **Glossary check.** Have step 50 check the glossary against every schema name in the OpenAPI, not only the CDM classes.
