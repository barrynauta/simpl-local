# Design review

Onboarding, factory run 1, step 70. I formed each verdict from the code, configuration and docs first, and only then compared it with `DEVIATIONS.md`, `REUSE.md` and `QUALITY.md`.

## 1. In short

**Rules reviewed:** 153 (every rule with `check: review` and step 70).

| Level | Met | Partly | Not met | Not applicable | Total |
|---|---|---|---|---|---|
| MUST | 24 | 19 | 5 | 4 | 52 |
| SHOULD | 33 | 21 | 11 | 36 | 101 |
| **All** | **57** | **40** | **16** | **40** | **153** |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| DDD | 2 | 0 | 0 | 0 |
| MACH | 3 | 3 | 0 | 0 |
| MSV | 4 | 0 | 0 | 1 |
| OWT | 0 | 5 | 1 | 0 |
| OWA | 0 | 1 | 0 | 0 |
| REUSE | 3 | 5 | 0 | 0 |
| NFR | 5 | 1 | 0 | 0 |
| SOA | 0 | 1 | 0 | 0 |
| API | 2 | 1 | 0 | 18 |
| CODE | 16 | 5 | 3 | 1 |
| ARCH | 14 | 9 | 2 | 0 |
| DATA | 2 | 5 | 8 | 13 |
| SEC | 3 | 2 | 0 | 4 |
| OPS | 2 | 0 | 2 | 2 |
| OWASP | 1 | 2 | 0 | 0 |
| UX | 0 | 0 | 0 | 1 |

**Five most important findings**

1. **The approval saga can leave an orphaned participant (OWT-A10, ARCH-18).**
   - `ApprovalService.java:74-82`: the participant is created in the Identity Provider and its attributes are assigned. If the final transaction then finds a changed version or status, it throws 409 and nothing undoes the participant.
   - `ApprovalService.java:109-117`: the same happens on automatic approval. If the stuck job or a NOTARY moved the request meanwhile, `finishEvaluation` silently does nothing.
   - On top of that, the non-idempotent `POST /participants` goes through `caller.idempotent` (`IdentityProviderClient.java:39`). It is retried after a read timeout, so it can create duplicate participants unless the Identity Provider deduplicates on `onboardingRequestId`.
2. **E-mails are held only in memory, and the pattern name is wrong (MACH-06, REUSE-06).**
   - `NotificationService.java:30` calls the mechanism "transactional outbox light". It is an after-commit hook feeding an in-memory queue of up to 1,000 items (`AsyncConfig.java:22-25`).
   - A restart or crash loses every queued mail. `architecture.md:52` says an outbox is "not needed", which contradicts the code comment.
   - The retry is a hand-written loop with `Thread.sleep` (`NotificationService.java:124-145`). It resends to every recipient of the list on each retry, so earlier recipients get duplicates.
3. **The token-fetching code is hand-built (REUSE-01).**
   - `KeycloakAdminClient.java:121-149` fetches, caches and refreshes the client-credentials token itself: a form post, expiry arithmetic and double-checked locking.
   - Spring Security's OAuth2 client (client-credentials authorized client manager) does exactly this.
   - `REUSE.md` claims "Nothing in the security ... rows is built by hand".
4. **The exposure defaults are not secure (OWT-A02, OWT-A08, NFR-11).**
   - The management port allows every request (`SecurityConfig.java:53-60`) and is published on host port 8397 (`docker-compose.yml:124`), so `/metrics` can be read without a token.
   - The firewall accepts any HTTP method (`SecurityConfig.java:192-197`).
   - The eIDAS document from the Tier 1 provider is fetched over HTTP and parsed leniently in several accepted shapes (`EidasDocument.java:45-63`). It is never checked for a signature, yet it feeds the rule evaluation that can approve a request automatically.
   - The UI image fixes `http://localhost:8393` in its CSP (`nginx.conf:13`) and the Keycloak URL at build time (`auth.ts:5`).
5. **The documentation and process rules are mostly not met, and some gaps are not declared (DATA, CODE, OPS).**
   - There is no logical or physical data model diagram (DATA-02, DATA-03, DATA-17 to DATA-25) and no LICENSE file (ARCH-08).
   - The Simpl LogWrapper and common log format are not used (CODE-21, CODE-52), and neither is a shared exception base (CODE-33).
   - Every service depends on concrete client classes (CODE-11).
   - There is no pipeline (OPS-37); this one is declared.
   - CODE-11, CODE-21, CODE-33, CODE-52, DATA-02, DATA-03 and ARCH-08 are missing from `DEVIATIONS.md`.

The core quality is strong:
- One RFC 9457 handler.
- Bounded pools and queries.
- Resilience4j with timeouts per dependency.
- Advisory-lock jobs.
- Strict Jackson.
- Full token validation including audience.
- A short threat model.
- A restore that was actually tested.

## 2. Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | met | `input/decisions/glossary.md` maps each term to its CDM class and API name. The build docs point to it (`docs/README.md:12`). |
| DDD-14 | MUST | met | Translation to other contexts sits in `integration/*Client` and `evaluation/EidasDocument`. The API keeps the published onboarding names. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | The backend and the UI have their own images (`backend/Dockerfile`, `ui/Dockerfile`). No co-deployment is required. |
| MACH-02 | MUST | met | All dependencies are reached over HTTP (`integration/`). The database is used only by the backend. |
| MACH-03 | MUST | partly | Operations follow the input OpenAPI. The D36 changes (405 type, extra status codes, operations not built) live only in code and `api-notes.md`, not in the contract. |
| MACH-06 | SHOULD | partly | Request state is in PostgreSQL. The mail queue and evaluation queue are in memory (`AsyncConfig.java:17-25`). Evaluations are recovered by the stuck job; mails are lost on restart. |
| MACH-07 | MUST | partly | Configuration comes from the environment. `application.yml:10` has a default DB password `onboarding`; the issuer and JWKS default to localhost (`:97-98`). Test secrets sit as defaults in compose (`:8,16,63`). |
| MACH-09 | SHOULD | met | Containers, graceful shutdown (`application.yml:44,51`), `stop_grace_period: 25s`, no fixed replica count in code. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | One database, `onboarding`, owned by the backend. |
| MSV-04 | MUST | n/a | There are no events (D20, E4). |
| MSV-06 | MUST | met | `DependencyCaller.java:35-56`: 2 s connect, 5 s read, retry 200/400 ms, a breaker per dependency, 503/504 to the caller. Validation calls use 10 s with no retry, as D22 says. SMTP timeouts are 5 s. |
| MSV-09 | MUST | met | Brave with W3C propagation (`application.yml:84-88`). `ContextPropagatingTaskDecorator` carries the trace to workers. Jobs run in an observation. `traceId` appears in every line (`JsonLineFormatter.java:31`). |
| MSV-10 | SHOULD | met | JSON logs and Prometheus `/metrics`. |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | CORS is limited and errors are fixed texts. The management port (metrics) needs no token and is published on the host (`SecurityConfig.java:56`, compose `:124`). `setUnsafeAllowAnyHttpMethod(true)` (`:195`). |
| OWT-A04 | MUST | not met (declared) | Plain HTTP everywhere inside the stack. Documents in `bytea` are not encrypted. Standard crypto only, and no secrets in the logs. |
| OWT-A07 | MUST | partly | Signature, issuer, audience, expiry and end-user checks run on every call (`SecurityConfig.java:205-208`). No limit on repeated failures (left to the gateway, E2). |
| OWT-A08 | MUST | partly | Parsing is tree-based and causes no gadget deserialisation. The eIDAS document is used without any signature check (`EidasDocument.java:45`). Uploads get a magic-byte check only (`ContentSignature`). |
| OWT-A09 | MUST | partly | `access_denied`, template, rule and mime-type changes are logged (`BusinessLog.java:17-25`). There is no alerting hook, and 400 validation failures are not logged as security events. |
| OWT-A10 | MUST | partly | The system fails closed: 503/504 and unknown claims are refused. The saga orphans a participant when the version changes (see finding 1). |
| OWA-API8 | SHOULD | partly | CORS comes from the environment, and nosniff, no-store and CSP headers are set. TLS is only stated as "outside" (E5), and the CSP is fixed to localhost. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | Spring Security and Nimbus handle tokens and keycloak-js handles the UI login. The client-credentials token cache is hand-built (`KeycloakAdminClient.java:121-149`). The base58 decoder is justified. |
| REUSE-02 | SHOULD | partly | Jackson is used everywhere. Date filters are parsed with string surgery that turns a space back into `+` (`RequestSearch.java:189-193`), and a URI is rebuilt by concatenation (`ValidationServiceClient.java:85-94`). |
| REUSE-03 | SHOULD | met | Keycloak, PostgreSQL, Mailpit, the Spring scheduler with a Postgres advisory lock, Flyway. No own infrastructure. |
| REUSE-04 | MUST | met | RFC 9457, OIDC bearer, W3C traceparent, JSON. No custom headers. |
| REUSE-05 | SHOULD | partly | The catalogue was checked: http-client, ui-components and secrets-and-keys are not reused, with reasons given. `participant-shared-code` is not addressed. |
| REUSE-06 | SHOULD | partly | Patterns are named in `REUSE.md` and `architecture.md:50-54`. "Transactional outbox light" is wrong (`NotificationService.java:30`). The "Zero trust" claim does not match plain internal HTTP and an open management port. No over-engineering was seen: one exception class and one caller. |
| REUSE-07 | MUST | partly | `REUSE.md` is present and broad. It misses the hand-built token cache, the hand-written mail retry loop and `participant-shared-code`. |
| REUSE-09 | SHOULD | met | `StructuredLogFormatter` extension point, firewall bean, `JwtAuthenticationConverter`. Nothing vendored. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | met | Hikari pool at most 20, executors 8+1000 and 2+1000, page size at most 100, job batches limited (200/`BATCH`/50), Keycloak users at most 500, CPU and memory limits on every container. `templates.findAll()` is bounded by D21 (4 types). |
| NFR-06 | MUST | met | Q4 targets. `scripts/backup.sh` and `restore.sh`. The restore test is recorded in QUALITY.md (only 5 rows). |
| NFR-08 | SHOULD | met | JSON logs with trace id, `http_server_requests_seconds`, trace propagation. |
| NFR-11 | SHOULD | partly | The backend is configured by environment. The UI fixes the Keycloak URL and CSP at build time (`nginx.conf:13`, `auth.ts:5`). The backup scripts assume docker compose. |
| NFR-12 | SHOULD | met | Q5 plus the stateless and advisory-lock design (`QUALITY.md` Q5). |
| NFR-13 | MUST | met | Q1 and Q2 are listed as not measured, with the reason. The others are measured (coverage, PIT, restore, fuzzing). |
| SOA-05 | SHOULD | partly | With the store down, participant types and version still answer. The contract does not say which operations need which dependency. |

### API (the contract is an input to this build)

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | met | `input/cdm/onboarding-be-6b7b9d1.md` sits next to `input/specs/api`. |
| API-03 | SHOULD | met | Hand-written input. No springdoc in `pom.xml`. |
| API-35 | SHOULD | partly | An explicit Accept is set only in `ValidationServiceClient.java:64`. The five other clients rely on framework defaults. |
| API-02, 10, 11, 15, 19, 22, 28, 30, 49, 50, 51, 54, 55, 58, 60 | SHOULD | n/a | Style rules on an OpenAPI that the build does not author (D1). |
| API-62 | MUST | n/a | No Kafka. |
| API-79, API-80 | SHOULD | n/a | No topics. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | met | PMD caps size and complexity. Methods are single-purpose. |
| CODE-09 | MUST | met | No flag-driven merged methods seen. |
| CODE-11 | MUST | not met | Services take concrete classes (`ApprovalService` takes `IdentityProviderClient` and `SecurityAttributesClient`). Only the repositories are interfaces. |
| CODE-14 | MUST | met | English. |
| CODE-15 | MUST | met | English. |
| CODE-16 | MUST | met | Readable and documented. |
| CODE-17 | MUST | met | Minor terse names (`REQ`, `TPL`, `T2`) in `SecurityConfig`. |
| CODE-20 | MUST | partly | Several lines lack the item id: `ApprovalService.java:102`, `LifecycleJobs.java:237`, `JobRunner.java:65`. |
| CODE-21 | SHOULD | not met | Logback with an own formatter. The Log4J wrapper is not used. |
| CODE-24 | MUST | met | Levels fit the events. |
| CODE-25 | SHOULD | met | Error is used for store down, unexpected errors, failed compensation and mail given up. |
| CODE-30 | SHOULD | met | MDC trace and span, plus business key-values. |
| CODE-32 | SHOULD | partly | `actorUsername` and `applicantUsername` are logged (`LifecycleJobs.java:226`), as D29 requires. They are personal data. |
| CODE-33 | SHOULD | not met | No shared exception base. One local `ApiException`. |
| CODE-34 | MUST | met | One `@RestControllerAdvice`. |
| CODE-35 | MUST | met | Spring, JDBC, Hibernate, Tomcat and Jackson exceptions are all mapped (`GlobalExceptionHandler.java:88-180`). |
| CODE-36 | MUST | met | `ProblemType` enum gives the status and title. The message is the detail. |
| CODE-44 | SHOULD | met | Enum `ProblemType` (one enum, not one per category). |
| CODE-45 | SHOULD | n/a | No gateway in the build (E2). |
| CODE-46 | SHOULD | met | Resilience4j breaker per dependency. |
| CODE-48 | SHOULD | met | Constructor injection throughout. |
| CODE-50 | SHOULD | met | JSON to stdout. |
| CODE-52 | SHOULD | partly | JSON, but not compared with the Simpl common format. |
| CODE-54 | MUST | partly | Undermined by CODE-11, CODE-21 and CODE-33. |
| CODE-55 | SHOULD | partly | Spotless and PMD for Java, Prettier and vue-tsc for the UI. No linter for TS/Vue. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | No hidden central dependency. |
| ARCH-02 | MUST | met | Dependencies are reached only through APIs. |
| ARCH-04 | SHOULD | met | Six runtime dependencies, each needed. |
| ARCH-05 | SHOULD | met | DTOs separate from the entities. |
| ARCH-07 | MUST | partly | The service is stateless and jobs are locked. Single PostgreSQL, no chart, and the mail queue is in memory. |
| ARCH-08 | SHOULD | partly | Open specs. No LICENSE (EUPL) file in `work/`. |
| ARCH-09 | SHOULD | met | No vendor SDKs. |
| ARCH-11 | SHOULD | met | Generic API. |
| ARCH-13 | SHOULD | met | `architecture.md` describes the protocols. |
| ARCH-14 | SHOULD | partly | Limits are fixed in compose. No chart values. |
| ARCH-17 | MUST | partly | Access control is strong. No TLS and no encryption at rest (declared). |
| ARCH-18 | MUST | partly | Validation, transactions and `@Version` are in place. The saga orphan gap breaks it. |
| ARCH-19 | MUST | partly | Backup and restore are tested. Single database instance. |
| ARCH-20 | MUST | partly | Retention job and no e-mail in logs. Usernames are logged, and documents (personal data) are stored unencrypted. |
| ARCH-22 | SHOULD | not met (declared) | No registry. |
| ARCH-23 | SHOULD | met | `docs/README.md` and the API `info`. |
| ARCH-24 | SHOULD | partly | Own image. No pipeline or chart. |
| ARCH-25 | SHOULD | met | One capability. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | not met | D20: status changes are not published as events. Decision-driven, but not listed in DEVIATIONS. |
| ARCH-28 | SHOULD | met | Evaluation and mail run asynchronously. |
| ARCH-30 | SHOULD | partly | The `onboarding-be` service account has realm `manage-users` (`realm-simpl.json:332-333`), which is broad. The app uses the database owner account. |
| ARCH-31 | SHOULD | met | Gateway plus in-service authorisation and validation. |
| ARCH-33 | SHOULD | met | Retry with backoff. |
| ARCH-34 | SHOULD | met | Circuit breaker. |

### DATA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | Input CDM. |
| DATA-02 | SHOULD | not met | No LDM. Only prose in `architecture.md:38-46`. |
| DATA-03 | SHOULD | partly | `V1__schema.sql` calls itself the physical model. No diagram. |
| DATA-04 to DATA-16 | SHOULD | n/a | They judge the CDM, which is an input. |
| DATA-17, 19, 20, 21 | SHOULD | not met | No LDM. |
| DATA-22 | SHOULD | not met | No UML PDM. |
| DATA-23, 24, 25 | SHOULD | partly | Types, primary keys, foreign keys and 12 indexes exist in SQL only. |
| DATA-26 | MUST | not met (declared) | MimeType and EidasAttribute are not in the CDM. Needs owner action. |
| DATA-27 | MUST | not met (declared) | The D36 changes are not in the OpenAPI. |
| DATA-28 | MUST | partly | `api-notes.md` lists the D36 changes. |
| DATA-29 | MUST | met | The CDM and the APIs come from one pinned input set. |

### SEC, OPS, OWASP, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | Threat model in `architecture.md:56-72`. |
| SEC-02 | MUST | n/a | The guideline document is not available. |
| SEC-07 | SHOULD | met | OIDC through Keycloak. JWKS validation. |
| SEC-11 | SHOULD | partly | Stdout JSON is ready for collection. No ELK shipping. |
| SEC-12, SEC-13, SEC-15 | SHOULD | n/a | No gateway (E2). No Tier 2 or agent calls. |
| SEC-22 | SHOULD | partly | The app uses a technical service account. The Keycloak bootstrap `admin` uses a default password. |
| SEC-23 | SHOULD | met | Rights go to realm roles, roles to users. |
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic test users and data. |
| OPS-03, OPS-17 | SHOULD | n/a | No production data. No GitLab project. |
| OPS-29 | SHOULD | not met (declared) | No chart. |
| OPS-37 | MUST | not met (declared) | No pipeline. Spotless and PMD run only in local `mvn verify`. |
| OWASP-01 | MUST | partly | Follows from the OWT-A partly verdicts. |
| OWASP-05 | MUST | met | Threat model written before the build. |
| OWASP-10 | MUST | partly | Denials are logged. Input validation failures are not logged. No monitoring hook. |
| UX-01 | MUST | n/a | The UX guidelines are not available (declared in DEVIATIONS). |

## 3. Disagreements with the build's own documents

**The build reports it as met or does not mention it; I find it not met or only partly met:**

1. **REUSE.md: "Nothing in the security, format or infrastructure rows is built by hand".**
   - The client-credentials token fetch and cache is hand-built (`KeycloakAdminClient.java:121-149`).
   - The mail retry is a hand-written loop (`NotificationService.java:124-145`), not Resilience4j. Yet the "Resilience" row says "Configuration only", and the patterns table lists it under "Retries with exponential backoff".
2. **QUALITY.md Q7 ("no job run leaves a half-done change") and the threat model ("Lost or half-done approval: compensation").**
   - The compensation does not cover a failure of the final transaction (`ApprovalService.java:75-82`).
   - It does not cover the silent version mismatch either (`:109-117`).
   - The POST that creates a participant is retried as if it were idempotent.
3. **QUALITY.md Q5 and REUSE "Stateless design".** Mail lives in an in-memory queue of 1,000 and is lost on restart. Neither document mentions this.
4. **The pattern naming contradicts itself.** `NotificationService.java:30` says "transactional outbox light"; `architecture.md:52` says no outbox is needed. The code comment is the wrong one.
5. **"Zero trust" (REUSE.md).** The management port has no authentication and is published on the host. Internal calls use plain HTTP.
6. **Missing from DEVIATIONS.md although not followed:**
   - CODE-11, CODE-21, CODE-33, CODE-52.
   - DATA-02, DATA-03 and DATA-17 to DATA-25.
   - ARCH-08 (no licence).
   - ARCH-27 (D20 causes it, but it is not listed).
   - ARCH-30 (broad `manage-users`).
   - OWT-A02 (open metrics, any-method firewall).
   - NFR-11 (UI URLs fixed at build time).
   - REUSE-05 for `participant-shared-code`.
7. **OWT-A08 is understated.** DEVIATIONS frames it as stub answers and supply chain. The real gap is that an unsigned eIDAS document drives rule outcomes, including automatic approval.

**The build reports it as not followed; I find it met:**

8. **API-03.** DEVIATIONS lists it as not followed because "the OpenAPI is an input". The rule asks for a hand-written spec that is not generated from code, and that holds. There is no springdoc in the build.

**Where I agree with the build:** OWT-A04, OWT-A07 (rate limit), OPS-37, OPS-29, ARCH-22, DATA-26 and DATA-27, and Q1 and Q2 not proven. All of these are declared honestly. The QUALITY.md claims on limits, container limits, health, metrics, coverage and the restore test match the code and configuration.

## 4. Findings for the next run

1. **Decision D17, D23.** Require every saga step after a remote side effect to compensate, including a lost optimistic-lock race. Calls with side effects (POST create participant) should either carry an idempotency key or use `once`, not `idempotent`. Add an acceptance check: "concurrent status change during approval leaves no participant".
2. **Decision D20.** Decide whether losing mail on restart is acceptable. If not, ask for a database outbox table polled by a job, which can reuse the advisory-lock runner. If it is acceptable, say so, so the build does not invent "outbox light".
3. **Reuse catalogue.** Add Spring Security OAuth2 Client (client-credentials manager) for service-to-service tokens and say "do not hand-roll token caching". Give `participant-shared-code`, `simpl-http-client` and `participant-fe-components` a status "not available to factory runs", so the builder does not have to argue each one.
4. **Rules applicability.** Tag the rules that judge artefacts the build only receives (API style rules, DATA-04 to DATA-16, CDM rules) with `applies_to: authored-by-build`. Leave them out of step 70 when the contract and CDM are inputs. That removes 31 n/a rows of noise.
5. **Missing inputs.** Supply the LogWrapper and common log format page (CODE-21, CODE-52), the shared exception base (CODE-33), the Secure Development Guideline (SEC-02) and the UX guidelines (UX-01). Otherwise mark these rules as not checkable in the factory.
6. **Builder brief.** Require:
   - an EUPL LICENSE file;
   - LDM and PDM diagrams (they can be generated from the Flyway schema);
   - the management port not published on the host, or protected;
   - UI runtime configuration (Keycloak URL and CSP) injected at container start, not build time;
   - an explicit `Accept` on every outgoing client;
   - item ids in every warn and error line.
7. **Decision on CODE-11.** Either relax it to "depend on interfaces at context boundaries" or have the brief demand ports for the integration clients. As it stands, the MUST is ignored silently.
8. **eIDAS trust (D18, D24).** Decide whether the eIDAS document must be signed and verified, and with which library, before automatic approval may use it.
9. **DEVIATIONS completeness.** Have the builder fill a self-verdict for every review rule (a generated checklist), not only the ones it remembers. Then omissions such as CODE-11 and the DATA rules show up in its own file.
10. **Least privilege (E1).** Name the exact Keycloak admin rights for `onboarding-be` (for example a fine-grained admin permission on role mapping and deleting users), instead of realm-wide `manage-users`.
