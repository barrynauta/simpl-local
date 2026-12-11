# Design review

Build: Onboarding run 6 (`build/work/`). I reviewed 153 rules (`check: review`, step 70). I formed each verdict from the code, configuration and docs, and only then read DEVIATIONS.md, REUSE.md and QUALITY.md to compare. File paths below are relative to `work/`. `B/` stands for `backend/src/main/java/eu/europa/ec/simpl/onboarding/`.

## 1. In short

| Level | Rules | Met | Partly | Not met | N/A |
|---|---|---|---|---|---|
| MUST | 52 | 19 | 19 | 6 | 8 |
| SHOULD | 101 | 41 | 31 | 12 | 17 |
| **Total** | **153** | **60** | **50** | **18** | **25** |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| DDD | 1 | 1 | 0 | 0 |
| MACH | 4 | 2 | 0 | 0 |
| MSV | 2 | 2 | 0 | 1 |
| OWT | 0 | 4 | 2 | 0 |
| OWA | 0 | 1 | 0 | 0 |
| REUSE | 6 | 2 | 0 | 0 |
| NFR | 0 | 5 | 1 | 0 |
| SOA | 0 | 1 | 0 | 0 |
| API | 10 | 4 | 3 | 4 |
| CODE | 10 | 12 | 3 | 0 |
| ARCH | 10 | 10 | 4 | 1 |
| DATA | 10 | 4 | 2 | 12 |
| SEC | 4 | 1 | 1 | 3 |
| OPS | 2 | 0 | 1 | 3 |
| OWASP | 1 | 1 | 1 | 0 |
| UX | 0 | 0 | 0 | 1 |

**The five most important findings**

1. **The backend fails open if anything gets past the gateway.**
   - The backend reads roles from a token whose signature it never checks (`B/security/TokenDecoder.java:26`), as decision E2 requires.
   - `approve` (`B/service/RequestService.java:717`) and the template operations check no role at all. `load()` lets the owner of a request through (`:150`).
   - So on any port that skips the gateway, an applicant can approve their own request. A forged unsigned token can do anything.
   - Ports 8394 (bound to `0.0.0.0`, full API: `docker-compose.yml:160`) and 8397 (loopback) both skip the gateway.
   - Rules affected: ARCH-31, OWT-A10, OWT-A07.
2. **The documents misdescribe port 8397.**
   - `docs/ARCHITECTURE.md` threat S1 says "8397 serves actuator only (smoke.sh checks a 404 there)". `docs/README.md` says the same.
   - In fact 8397 maps to 8080, which serves the full API (`docker-compose.yml:141`), and `smoke.sh:116` is only a comment, with no check.
   - DEVIATIONS.md itself says the suite sends API calls to 8397.
   - S1 is marked "done". It should be "gap".
3. **The component logs no security events.**
   - A 401 is answered silently (`B/security/CallerFilter.java:62-69`). 403 and 400 are not logged. Template and rule changes are not logged.
   - QUALITY.md relies on gateway and Keycloak logs without checking them. There is no alerting.
   - Rules affected: OWT-A09, OWASP-10.
4. **Resilience and recovery requirements were dropped, so the rules are not met.**
   - Dropped decisions: D23 (retries and circuit breaker) and Q1 to Q5 (availability, RTO/RPO, backup, design load).
   - Result: no circuit breaker; retries only for mail, and those are hand-written loops (`B/service/Notifier.java:115`).
   - No backup or restore, and no stated design load.
   - Rules affected: MSV-06, CODE-46, ARCH-33/34, NFR-06, NFR-12, ARCH-19.
5. **Resource limits and observability are thin.**
   - Only the gateway has `mem_limit`. The backend, postgres, keycloak and UI have no CPU or memory limits.
   - The Identity Provider call runs inside the database transaction (`RequestService.java:717-724`), holding a pool connection for up to the 10 s read timeout.
   - No metrics endpoint (D56).
   - Rules affected: NFR-05, NFR-08, MSV-10.

## 2. Verdicts

### DDD
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | The glossary exists only as an input (`input/decisions/glossary.md`). The build ships no component glossary. |
| DDD-14 | MUST | met | Translation sits in `B/client/*`. The API uses the Onboarding contract's own terms. |

### MACH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Backend and UI have their own Dockerfile and image. Stubs stand in for the other components. |
| MACH-02 | MUST | met | Other services are reached only through their HTTP APIs (`B/client/*`). No shared store. |
| MACH-03 | MUST | met | The published OpenAPI is served unchanged and was fuzzed (`reports/schemathesis*`). Decided extra status codes (404/409/413) are not in the file (docs/API.md). |
| MACH-06 | SHOULD | partly | State is in PostgreSQL. The mail queue is in memory (`B/config/AppConfig.java:41`), so mails are lost when an instance dies. Evaluations are recovered by the stuck job. |
| MACH-07 | MUST | partly | Secrets come from `.env` (git-ignored). Compose hard-codes the Keycloak bootstrap `admin/admin` (`docker-compose.yml:64-65`). `application.yml:101-123` defaults to stub and docker hostnames. |
| MACH-09 | SHOULD | met | `server.shutdown: graceful` and executors wait 15 s (`AppConfig.java:52`). No fixed instance count. |

### MSV
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | Own PostgreSQL database `onboarding`. |
| MSV-04 | MUST | not applicable | No events (E4). |
| MSV-06 | MUST | partly | Timeouts and the 503 answer are defined (`B/client/Http.java`). Retries exist only for mail. Approve, the validator and Keycloak are not retried (D23 dropped). |
| MSV-09 | MUST | met | W3C traceparent through Micrometer. `traceId` in every log line (`logback-spring.xml:17`). `ContextPropagatingTaskDecorator` carries it into async work. |
| MSV-10 | SHOULD | partly | JSON logs are in place. Metrics are registered (`B/jobs/Jobs.java:39`) but not served (`application.yml:56`: health, info). |

### OWT and OWA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | Errors are sanitised (`GlobalExceptionHandler`). Actuator shows health and info only. But the full API is published without the gateway on 8394 (all interfaces) and 8397. |
| OWT-A04 | MUST | partly | Plain HTTP everywhere and no encryption at rest. Mailpit runs with `mode=insecure`. Secrets come from the environment. |
| OWT-A07 | MUST | partly | The gateway validates tokens. The backend accepts any parseable JWT, including unsigned or expired ones (`TokenDecoder.java:26`), and direct ports exist. |
| OWT-A08 | MUST | partly | Images are pinned by digest. The eIDAS userinfo is not verified (`B/client/EidasClient.java:48`, decision D69 dropped). |
| OWT-A09 | MUST | not met | No log line for 401 (`CallerFilter.java:62`), 403, 400 or admin changes. No alerting. |
| OWT-A10 | MUST | not met | Fails open on role checks (finding 1). The approval can leave a participant orphaned in the Identity Provider (`B/service/Approval.java:29-39`, no compensation). |
| OWA-API8 | SHOULD | partly | The contract uses https server URLs. nosniff, DENY and no-store are set (`B/config/WebConfig.java:50`). No HSTS and no CSP on the API. CORS sits at the gateway. |

### REUSE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | met | Nimbus parses tokens and Keycloak handles login. No own crypto or password handling. |
| REUSE-02 | SHOULD | partly | Hand-written base58 codec (`B/util/Base58.java`). Validator URL is joined by string concatenation (`ValidatorClient.java:111`). The rest uses Jackson, Tika and URI templates. |
| REUSE-03 | SHOULD | met | Uses PostgreSQL, Keycloak, the gateway, ShedLock, the Spring scheduler and Apprise. No own infrastructure. |
| REUSE-04 | MUST | met | HTTP with OpenAPI, OIDC, JSON and RFC 9457 `ProblemDetail`. |
| REUSE-05 | SHOULD | met | REUSE.md covers every catalogue capability, with reasons. |
| REUSE-06 | SHOULD | partly | Patterns are used but not named (state machine `Lifecycle`, after-commit hook, ShedLock single runner, anti-corruption clients). The approval saga has no outbox. Retry is hand-written twice (`Notifier.java:115`, `EvaluationService.java:143`). No over-engineering found. |
| REUSE-07 | MUST | met | REUSE.md is present and complete per capability. Small inaccuracy: see section 3. |
| REUSE-09 | SHOULD | met | No vendored or patched framework code. UI clients are generated from the OpenAPI. |

### NFR and SOA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Bounded: paging capped at 100, executor queues of 1000, Hikari 20, paged jobs. Missing: container limits except the gateway. `findByApplicantSubOrderByCreatedAtDesc` loads every row to read one field (`RequestService.java:783`). `mimeTypes.findAll()` scans the table (`:585`). A remote call runs inside a database transaction. |
| NFR-06 | MUST | not met | No availability target, RTO, RPO or backup (Q4 dropped). |
| NFR-08 | SHOULD | partly | JSON logs and trace propagation are in place. No served metrics for rate, errors and duration. |
| NFR-11 | SHOULD | partly | Configured through the environment. The image defaults silently point at `stubs` and `keycloak` hosts (`application.yml:101-110`). |
| NFR-12 | SHOULD | partly | ARCHITECTURE.md covers statelessness and the job lock. No design load (Q5 dropped). |
| NFR-13 | MUST | partly | QUALITY.md lists coverage, fuzzing and Trivy. There is no NFR table of target, measured value and verdict, and no "not measured, because". |
| SOA-05 | SHOULD | partly | Reads come from the database alone (good). The contract does not say which operations need the Identity Provider, the Security Attributes Provider or eIDAS. |

### API (served contract is the upstream file, unchanged)
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | partly | The CDM is an input and not shipped next to the YAML in `static/openapi/`. `applicationinfo-v1` has no CDM. |
| API-02 | SHOULD | partly | Generated-style local types such as `UpdateOnboardingTemplateRequestAllOf...MimeType` redefine CDM types. |
| API-03 | SHOULD | met | The YAML is committed. No springdoc in `pom.xml`. |
| API-10 | SHOULD | partly | `/onboardingStatus` and `/user` are singular collection or document names. |
| API-11 | SHOULD | met | GET reads, POST controllers (`/submit`, `/approve`), PATCH and DELETE fit their actions. |
| API-15 | SHOULD | met | Uses `organization`. No British property names found. |
| API-19 | SHOULD | met | No type-named properties found. |
| API-22 | SHOULD | met | No placeholder examples (scan found 0). |
| API-28 | SHOULD | met | Paths are documents, collections or verb controllers. |
| API-30 | SHOULD | met | `/onboardingRequests/{onboardingRequestId}` and similar. |
| API-35 | SHOULD | not met | No outgoing call sets Accept (`ValidatorClient.java:80`, `IdentityProviderClient.java:51`, `EidasClient.java:36`, `AppriseClient`). |
| API-49 | SHOULD | not met | `info.description` is "OpenAPI definition for the Onboarding component of the SIMPL project", which states no business purpose. |
| API-50 | SHOULD | met | Resources use `id`. |
| API-51 | SHOULD | partly | Mostly nested relation objects (`participantType`, `mimeType`). Not checked exhaustively. |
| API-54 | SHOULD | not met | No identifier schema types with an `Id` suffix. Ids are inline uuid strings. |
| API-55 | SHOULD | not applicable | No standard business identifier applies. |
| API-58 | SHOULD | met | Status and type sets are enums. |
| API-60 | SHOULD | met | Path parameters are required. The fuzzer found no mismatch. |
| API-62 | MUST | not applicable | No Kafka (E4). |
| API-79, API-80 | SHOULD | not applicable | No Kafka. |

### CODE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | met | Methods are short and single-purpose. Class size is under CODE-16. |
| CODE-09 | MUST | met | No flag-driven merged methods found. |
| CODE-11 | MUST | partly | All collaborators are concrete classes. Interfaces exist only for repositories. |
| CODE-14, CODE-15 | MUST | met | English throughout. |
| CODE-16 | MUST | partly | `RequestService` is 804 lines and `TemplateService` 608. Inline fully qualified names appear (`Http.java:26`, `ValidatorClient.java:48`). |
| CODE-17 | MUST | partly | Single-letter names outside loops are common: `var d`, `Checked c`, `TemplateEntity t`, `RequestEntity r`, `ProblemDetail p` (`TemplateService.java:120-127`, `Http.java:25`). |
| CODE-20 | MUST | partly | `Http.call` drops the cause and logs nothing (`Http.java:37-41`). `CallerFilter` swallows decode failures. `EvaluationService:121` logs the class name only. |
| CODE-21 | SHOULD | not met | Uses Logback with the logstash encoder, not the LogWrapper/Log4J framework. |
| CODE-24 | MUST | met | Levels fit: errors for lost mail, store down and unexpected failures; warnings for skipped job items. |
| CODE-25 | SHOULD | partly | `storeDown` logs ERROR with a stack trace on every request while the store is down (`GlobalExceptionHandler.java:126`), which floods the log. |
| CODE-30 | SHOULD | partly | Only traceId and spanId are in the MDC. No request id or entity id in the MDC. |
| CODE-32 | SHOULD | partly | The business log writes `actorUsername` and `organization` (`B/service/BusinessLog.java:62-92`). |
| CODE-33 | SHOULD | not met | Own `ApiException`. The shared Simpl exception framework is not used. |
| CODE-34, CODE-35, CODE-36 | MUST | met | One `GlobalExceptionHandler` covers ApiException, Spring, JPA, JDBC and transaction exceptions, with fixed texts. |
| CODE-44 | SHOULD | partly | The `ProblemType` enum is per HTTP category. Messages are free-text constants (`Messages.java`). |
| CODE-45 | SHOULD | partly | The gateway is in front, but the API is also published directly on 8394 and 8397. |
| CODE-46 | SHOULD | not met | No circuit breaker. |
| CODE-48 | SHOULD | met | Constructor injection throughout. |
| CODE-50 | SHOULD | met | JSON on stdout. |
| CODE-52 | SHOULD | partly | The format follows D29/D56. One concept has two key spellings: `applicant_account_id` (`BusinessLog.java:56`) and `applicantAccountId` (`:73`). |
| CODE-54 | MUST | partly | Java is checked by Spotless. The UI has no lint. |
| CODE-55 | SHOULD | partly | Java uses Spotless. TypeScript has no ESLint or Prettier (only `.editorconfig`). Shell and Python scripts have no linter. |

### ARCH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01, ARCH-02 | SHOULD, MUST | met | No hidden central dependency beyond the authority. Dependencies are found by URL from the environment. |
| ARCH-04, ARCH-05 | SHOULD | met | Every dependency is needed. Schemas hide internals. |
| ARCH-07 | MUST | partly | Stateless with a ShedLock job lock. In-memory mail queue. Single PostgreSQL with no high availability. |
| ARCH-08 | SHOULD | partly | No LICENCE (EUPL) file in the build. |
| ARCH-09, ARCH-11, ARCH-13 | SHOULD | met | No vendor SDKs. The API is generic. docs/API.md describes the protocols. |
| ARCH-14 | SHOULD | partly | `-XX:MaxRAMPercentage=75` (`backend/Dockerfile:18`). No resource requests or limits, and no Helm. |
| ARCH-17 | MUST | partly | Access control works through the gateway only. No TLS and no encryption at rest. |
| ARCH-18 | MUST | partly | Has transactions, `@Version` and constraints. The cross-system approval is not atomic. |
| ARCH-19 | MUST | not met | No backup or restore, and a single database. |
| ARCH-20 | MUST | partly | Deletion jobs exist (D13). User names appear in the logs. |
| ARCH-22 | SHOULD | not applicable | No registry in the local build scope. |
| ARCH-23 | SHOULD | partly | README and docs exist. `info.description` is weak. |
| ARCH-24 | SHOULD | partly | Own image per service. No pipeline and no chart. |
| ARCH-25, ARCH-26, ARCH-28 | SHOULD | met | One capability. No shared database. Evaluation and mail are async. |
| ARCH-27 | SHOULD | not met | No events by decision (E4). Participant creation is a synchronous call. |
| ARCH-30 | SHOULD | partly | The notary-list client may list all users. Flyway and the runtime share one database user. Keycloak `admin/admin`. |
| ARCH-31 | SHOULD | not met | One layer only. The service trusts unsigned roles and checks no role on approve or templates. |
| ARCH-33 | SHOULD | partly | Only mail is retried. |
| ARCH-34 | SHOULD | not met | No circuit breaker. |

### DATA (DATA-04 to DATA-16 judge the input CDM `input/cdm/onboarding-be-6b7b9d1.md`)
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | partly | The CDM exists as an input only. Not in the build. |
| DATA-02, DATA-03 | SHOULD | not met | No LDM and no PDM. Only `V1__schema.sql`. |
| DATA-04 to DATA-07, DATA-09, DATA-11 to DATA-15 | SHOULD | met | Business terms. No ids, audit fields or booleans. Enums listed. Multiplicities on every association. No DTOs. |
| DATA-08 | SHOULD | partly | Some labels are not verbs ("template for", "includes"). |
| DATA-10 | SHOULD | partly | Attributes carry no types at all. |
| DATA-16 | SHOULD | partly | `ExpirationTimeframe` and `ParticipantType` appear on both Request and Template. Document `Type` repeats its template's type. |
| DATA-17, DATA-19 to DATA-25 | SHOULD | not applicable | No LDM or PDM exists (counted under DATA-02 and DATA-03). |
| DATA-26 to DATA-29 | MUST | not applicable | The build changed no domain model or contract. |

### SEC, OPS, OWASP, UX
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | ARCHITECTURE.md has a security section with a status per threat (one status is wrong: S1). |
| SEC-02 | MUST | not applicable | The guideline document is not available. |
| SEC-07 | SHOULD | met | oauth2 schemes in the contract. Keycloak tokens are validated at the gateway. |
| SEC-11 | SHOULD | not met | No ELK shipping (owner R2). |
| SEC-12 | SHOULD | met | Real tier-1 gateway with the unchanged route table. |
| SEC-13, SEC-15 | SHOULD | not applicable | No agent-to-agent operations or calls. |
| SEC-22 | SHOULD | partly | `onboarding-sa` is a technical account. Bootstrap `admin/admin` and `test-client` are used for the notary list. |
| SEC-23 | SHOULD | met | Roles NOTARY and T2IAA_M are assigned to users. |
| OPS-01, OPS-02 | SHOULD | met | No OVH services. Synthetic users and data. |
| OPS-03, OPS-17, OPS-29 | SHOULD | not applicable | No production data, no GitLab project, no chart. |
| OPS-37 | MUST | not met | No pipeline. |
| OWASP-01 | MUST | partly | Follows from the OWT and OWASP rows. |
| OWASP-05 | MUST | met | The threat model was taken over. |
| OWASP-10 | MUST | not met | Same evidence as OWT-A09. |
| UX-01 | MUST | not applicable | The UX guidelines are not available. |

## 3. Disagreements with the build's own documents

| Rule or claim | Build says | Review says | Why |
|---|---|---|---|
| ARCHITECTURE S1, docs/README port table | done; 8397 is actuator only, smoke checks a 404 | gap | 8397 serves the full API (`docker-compose.yml:141`, and DEVIATIONS says so). smoke.sh has no such check. 8394 publishes the API on all interfaces. |
| OWT-A10 | partial | not met | Fails open: the service checks no role on approve or templates, and trusts unsigned tokens. |
| OWT-A09, OWASP-10 | partial | not met | The component logs no 401, 403, 400 or admin change. The gateway and Keycloak logging it relies on was not checked. |
| OWT-A02 | met | partly | The API is reachable without the gateway on two published ports. |
| ARCH-07 | met | partly | In-memory mail queue and a single database. |
| ARCH-18 | met | partly | The approval is not atomic across systems (the build lists this as gap E2 itself). |
| ARCH-19 | partial | not met | Nothing for backup, restore or redundancy. |
| API-01 | met | partly | The CDM is not delivered with the API, and `applicationinfo-v1` has none. |
| MSV-06 | met | partly | Retries with backoff exist only for mail. |
| CODE-17, CODE-20 | met | partly | Many single-letter names. `Http.call` and `CallerFilter` drop causes without logging. |
| CODE-16 | met | partly | Two service classes are over 600 lines. |
| NFR-13 | not listed | partly | QUALITY.md has no NFR table or "not measured" list. |
| MACH-08 (outside this set) | "liveness and readiness on the management port" | inaccurate | There is no separate management port since fix round 1. |
| REUSE.md, architectural-patterns row | "retries, circuit breaking ... reused" | inaccurate | No circuit breaker. Retries are hand-written loops, not a library or a named pattern. |
| UX-01 | partial | not applicable | The rule's hint says it cannot be checked without the guidelines. |

Where the build and I agree on a gap (NFR-06, OPS-37, OWT-A07 partly, CODE-11 partly, ARCH-17 and ARCH-20 partly), its own reasons are accurate.

## 4. Findings for the next run

1. **Settle the conflict between MUST rules and dropped decisions.**
   - D23 and Q1 to Q5 were dropped, yet MSV-06, NFR-06, NFR-13 and ARCH-19 are MUST.
   - Either mark those rules `not applicable by decision` in rules.json, or restore a minimal decision: one retry policy, a backup statement, and a design load line.
   - Today the build is bound to fail MUST rules by design.
2. **Make E2 fail closed.**
   - Add a decision that the backend checks the role per operation (NOTARY for approve, reject and revision; T2IAA_M for templates, rules and MIME types), even without signature checks. That gives defence in depth at no contract cost.
   - Bind every test variant port (8394, 8399) to 127.0.0.1 in the build profile.
3. **Add a doc truth check.**
   - The brief should require that each "done" threat row names the test that proves it. Step 70 should run that test.
   - S1 claimed a smoke check that does not exist.
4. **Name the security events in a decision.** D29 has four business events. Add log lines for 401, 403, validation failures and admin changes to templates, rules and MIME types, without personal data.
5. **Put resource limits in the brief.** CPU and memory limits for every compose service, and no remote calls inside a database transaction (make approval call the Identity Provider before or after the commit, with an outbox or a compensation decision).
6. **Add the missing deliverables to the brief.** A component glossary, LDM and PDM (or say they are not expected), a LICENCE file, and ESLint for the UI. They recur as partly or not met in every run.
7. **Fix the logging field names.** One key style for business log fields. Today `applicant_account_id` and `applicantAccountId` both appear.
8. **Give the code writer naming and size limits** (no single-letter locals outside lambdas and loops, service classes under about 400 lines), because CODE-16 and CODE-17 are self-assessed as met while the code does not show it.
9. **REUSE.md template:** list the patterns used by name and file (state machine, after-commit hook, single-runner lock, anti-corruption layer), and list where the build wrote its own retry instead of using a library.
