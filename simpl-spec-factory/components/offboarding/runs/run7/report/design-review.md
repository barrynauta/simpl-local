# Design review

## 1. In short

I reviewed 153 rules (`check: review`, step 70) by reading code, configuration and docs. I ran nothing from the build.

| Level | Rules | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|---|
| MUST | 52 | 27 | 19 | 4 | 2 |
| SHOULD | 101 | 41 | 20 | 20 | 20 |

| Prefix | Rules | Met | Partly | Not met | N/A |
|---|---|---|---|---|---|
| DDD | 2 | 1 | 0 | 1 | 0 |
| MACH | 6 | 5 | 1 | 0 | 0 |
| MSV | 5 | 2 | 2 | 0 | 1 |
| OWT | 6 | 2 | 4 | 0 | 0 |
| OWA | 1 | 0 | 1 | 0 | 0 |
| REUSE | 8 | 4 | 4 | 0 | 0 |
| NFR | 6 | 1 | 1 | 4 | 0 |
| SOA | 1 | 1 | 0 | 0 | 0 |
| API | 21 | 14 | 1 | 3 | 3 |
| CODE | 25 | 13 | 7 | 3 | 2 |
| ARCH | 25 | 16 | 6 | 0 | 3 |
| DATA | 28 | 3 | 7 | 13 | 5 |
| SEC | 9 | 3 | 2 | 0 | 4 |
| OPS | 6 | 2 | 0 | 0 | 4 |
| OWASP | 3 | 1 | 2 | 0 | 0 |
| UX | 1 | 0 | 1 | 0 | 0 |

MUST rules not met: DDD-03, NFR-06, API-01, DATA-29.

The core flow is well built: ports, fail-closed checks, an append-only audit store, an outbox and a guarded mTLS client. The weak points are at the edges.

**Five most important findings**

1. **Security log fields are lost.** `RefusalLog.java:40-51` puts `userId`, `operation`, `problemType` and `method` in the log message map. `offboarding-log-template.json:11-12` reads `userId` and `operation` from the MDC, which never sets them. `problemType` and `method` are not in the template. So a 403 line does not say who was refused. `ObservabilityTest.java:139` checks the Java object, not the JSON output.
2. **Required documents are missing or thin.** No availability target, RTO or RPO appears in `docs/` (D157 asks for them). No design load is stated. The restore is not rehearsed. There is no CDM class diagram (D158). The glossary has no CDM class column and names an outcome `NOT_PERFORMED` that the code calls `NOT_POSSIBLE`.
3. **Token calls and token cache are not bounded.** `tokens.exchange` is called outside the `TimeBox` (`ChangeRunner.java:92`, `CheckRunner.java:108`), and the token clients get no timeout (`ServiceTokens.java:55,65`). A hanging Keycloak can outlast the 60 s deadline and the 120 s lock. Each operator token adds a cache entry that is never removed (`ServiceTokens.java:54,94`). The call executor is unbounded (`ServiceConfig.java:42`), although D124 asks for a bound.
4. **The UI image only works in the compose stack.** `default.conf.template:4,21,37-38` hard-codes Docker's DNS `127.0.0.11`, the hosts `backend` and `stubs`, and the stub path `/idp/tier1/v2`. The Helm chart cannot change them. An absolute `API_BASE` on another origin would be blocked by the CSP.
5. **The stack and reuse rules drifted.** There is a hand-written router and request parser (`Routes.java`, `RequestGuard.java`), although the stack file excludes a hand-written router. Tracing is hand-made and retry is written twice. `simpl-api-iaa`, JPA and MapStruct are declared but unused. No eUI component is used. `REUSE.md` covers only part of this.

## 2. Verdicts

Paths: `BE` is `offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding`.

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | not met | `docs/glossary.md` has two columns, no CDM class. API schemas are missing. Line 12 has the wrong outcome name. |
| DDD-14 | MUST | met | Translation sits in `BE/client` (`ParticipantMapper`, `Summaries`). The API uses its own terms. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Own Dockerfile and chart for backend and UI. |
| MACH-02 | MUST | met | Neighbours are reached only over HTTP and Kafka (`BE/service/Ports.java`). |
| MACH-03 | MUST | met | `openapi/offboarding-v1.yaml` equals the input spec. AsyncAPI is in `docs/`. |
| MACH-06 | SHOULD | met | Lock, outbox and job locks are in PostgreSQL. Breaker state and token cache are per instance only. |
| MACH-07 | MUST | met | `application.yaml` takes secrets from env with no default. `.env` holds test values only. |
| MACH-09 | SHOULD | partly | Graceful shutdown is 20 s (`application.yaml:19`), but a call may run 60 s. Recovery covers the cut-off. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | Own database with three roles (`001-schema.sql`). |
| MSV-04 | MUST | not applicable | The service consumes no events. It sends an `eventId` for consumers. |
| MSV-06 | MUST | partly | Timeouts, retries and 503 are defined for neighbours. Token exchange has no time limit (finding 3). |
| MSV-09 | MUST | met | `CorrelationFilter`, `HttpJson.exchange`, `AgentClient`, Kafka header, one id per job run. |
| MSV-10 | SHOULD | partly | JSON logs and metrics exist, but fields are dropped (finding 1). |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Actuator access is off by default, Swagger is off, errors are generic. The test clock is off by default. |
| OWT-A04 | MUST | partly | mTLS to agents uses standard libraries. Nothing requires TLS for neighbours, Kafka or the database. Encryption at rest is not stated. |
| OWT-A07 | MUST | partly | Signature, issuer, audience, expiry and `sub` are checked (`SecurityConfig`). Repeated failures are only counted, not limited. |
| OWT-A08 | MUST | met | Strict JSON, bounded bodies, agent certificate bound to the credential id. |
| OWT-A09 | MUST | partly | Refusals are logged and counted, but the user id does not reach the output. |
| OWT-A10 | MUST | partly | Checks fail closed. But `IdentityProviderClient.java:88` stops silently after `MAX_PAGES`, and a token call can hang mid-flow. |
| OWA-API8 | SHOULD | partly | Spring default headers and UI headers exist. The API contract and docs state no TLS, origin or header rules. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | met | Spring Security resource server and OAuth client, JDK TLS and digest. Only the role claim check, base58 and CIDR match are own code. |
| REUSE-02 | SHOULD | partly | Own query parser and percent decoder (`RequestGuard.java:108,128`), own `traceparent` (`TraceHeaders.java:20`), own CIDR parser. |
| REUSE-03 | SHOULD | met | Keycloak, PostgreSQL, Kafka, ShedLock, Resilience4j. |
| REUSE-04 | MUST | met | OpenAPI, OAuth 2.0 and token exchange, problem details, AsyncAPI. The missing CloudEvents envelope is a recorded spec decision. |
| REUSE-05 | SHOULD | partly | Catalogue entries have reasons. The starter's mTLS client is not weighed. D124's adapter named after the library is missing. |
| REUSE-06 | SHOULD | partly | `REUSE.md` names patterns in one line but not where they are used. No over-engineering of note. |
| REUSE-07 | MUST | partly | Missing: retry, request routing and validation, store access without JPA, logging library, MapStruct, ShedLock as a reuse choice. |
| REUSE-09 | SHOULD | met | Spring is extended by beans and exclusions. Nothing is copied. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | not met | Unbounded token cache and executor. Up to 100,000 credentials in one list. Only the backend has a CPU limit (`docker-compose.yml:46`); `ui` and `postgres` have no limits. The UI chart has no CPU limit. |
| NFR-06 | MUST | not met | `docs/operations.md` has backup steps only. No availability, RTO or RPO. `QUALITY.md` says the restore was not rehearsed. |
| NFR-08 | SHOULD | met | Correlation id, per-operation HTTP metrics, `traceparent` on calls. |
| NFR-11 | SHOULD | not met | UI proxy hosts and DNS resolver are fixed in the image (finding 4). The backend is fine. |
| NFR-12 | SHOULD | not met | No users, request rate or volume in the build's docs. Statelessness is stated. |
| NFR-13 | MUST | partly | A table exists. Q102 says "Not measured" with no reason. Several NFR rules are absent. |
| SOA-05 | SHOULD | met | Reading an attempt needs only the store. Operations that need a neighbour declare 503. |

### API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM is delivered with the OpenAPI or AsyncAPI. `data-model.md` has a mapping table. |
| API-02 | SHOULD | not met | Schemas are defined locally, with no CDM reference. |
| API-03 | SHOULD | met | The contract is the hand-written input spec. springdoc is off. |
| API-10 | SHOULD | met | `offboardings`, `forcedOffboardingRequests`. |
| API-11 | SHOULD | met | GET reads, POST creates or triggers. |
| API-15 | SHOULD | met | American spelling in property names. |
| API-19 | SHOULD | met | Names such as `failedRevocations`, `requestedBy`. |
| API-22 | SHOULD | met | Realistic examples. |
| API-28 | SHOULD | met | Collections, documents, `confirmation` and `cancellation` controllers. |
| API-30 | SHOULD | met | `/offboardings/{offboardingId}`. |
| API-35 | SHOULD | met | `HttpJson.exchange` and `AgentClient` set Accept. Angular sends its default. |
| API-49 | SHOULD | met | `info.description` starts with the business purpose. |
| API-50 | SHOULD | met | Own identifier is `id`. |
| API-51 | SHOULD | not met | `participantId`, `basedOnOffboardingId`, `offboardingId`. |
| API-54 | SHOULD | partly | Parameters are `ParticipantId` and `RequestId`. Property ids are inline strings. |
| API-55 | SHOULD | not applicable | No standard business identifier exists here. |
| API-58 | SHOULD | met | `states` uses an enum. |
| API-60 | SHOULD | met | Path parameters are required. |
| API-62 | MUST | met | `docs/asyncapi.yaml`, equal to the spec. It sits outside the component folder. |
| API-79 | SHOULD | not applicable | D158. |
| API-80 | SHOULD | not applicable | D158. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | met | Methods are small and focused. `confirm` is the densest. |
| CODE-09 | MUST | met | No forced merging seen. |
| CODE-11 | MUST | partly | Ports and stores are interfaces. Services depend on concrete `CheckRunner`, `ChangeRunner`, `AttemptRecorder`, `OffboardingService`. |
| CODE-14 | MUST | met | English. |
| CODE-15 | MUST | met | English. |
| CODE-16 | MUST | met | Readable. Comments lean on decision ids. |
| CODE-17 | MUST | met | Descriptive names. |
| CODE-20 | MUST | partly | Failures log ids and causes. User, operation and problem type are lost. `Jobs.withJobContext` drops the stack trace. |
| CODE-21 | SHOULD | not met | Own Log4j JSON template. The common logging library is not used and no reason is given. |
| CODE-24 | MUST | met | Levels fit. |
| CODE-25 | SHOULD | partly | `ChangeRunner.run` logs ERROR for any runtime error after the mark, including a failed credential list from a neighbour. |
| CODE-30 | SHOULD | partly | Correlation and trace ids are fields. Entity ids are mostly only in the text. |
| CODE-32 | SHOULD | met | Ids only. No e-mail address or body logged. |
| CODE-33 | SHOULD | not met | `OffboardingException` and `NeighbourException` extend `RuntimeException`. |
| CODE-34 | MUST | met | One advice, one problem writer. |
| CODE-35 | MUST | met | Store, domain and catch-all handlers. Library errors are mapped in `HttpJson`. |
| CODE-36 | MUST | met | `ProblemType` gives status and title. |
| CODE-44 | SHOULD | partly | One enum for all categories. Details are free text. |
| CODE-45 | SHOULD | not applicable | D158. |
| CODE-46 | SHOULD | partly | Breaker for agents only (D133). |
| CODE-48 | SHOULD | met | Spring wiring. |
| CODE-50 | SHOULD | not applicable | No central aggregation in a stack-only build. Logs go to stdout. |
| CODE-52 | SHOULD | not met | Own field set, not the common Simpl-Open format. |
| CODE-54 | MUST | partly | Spotless comes from the parent but is skipped in the Dockerfile. No evidence that lint ran. |
| CODE-55 | SHOULD | met | Spotless, ESLint config, Prettier. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | Asks each participant agent. Holds no participant data as master. |
| ARCH-02 | MUST | met | Neighbours are configured by URL behind ports. |
| ARCH-04 | SHOULD | met | Only the neighbours the process needs. |
| ARCH-05 | SHOULD | met | Business resources only. |
| ARCH-07 | MUST | met | Two replicas share the store. The chart default is 1. |
| ARCH-08 | SHOULD | met | EUPL-1.2. |
| ARCH-09 | SHOULD | met | Open products only. The UI proxy issue is under NFR-11. |
| ARCH-11 | SHOULD | met | Plain REST and one event. |
| ARCH-13 | SHOULD | partly | The agent call is described only briefly (`architecture.md`, `threat-model.md` I10). No participant-facing interoperability text. |
| ARCH-14 | SHOULD | not applicable | D158. |
| ARCH-17 | MUST | partly | Access control is good. Transport encryption is not enforced outside agent calls. |
| ARCH-18 | MUST | met | Insert-only grants, unique indexes, transactions. |
| ARCH-19 | MUST | partly | Replicas possible. No availability target, restore untested, one replica by default. |
| ARCH-20 | MUST | partly | E-mail data is erased after sending. `forced_request` is never purged by `purge_attempts`, so reasons and operator ids stay for good. |
| ARCH-22 | SHOULD | not applicable | D124. |
| ARCH-23 | SHOULD | not applicable | D124. |
| ARCH-24 | SHOULD | met | Own build and chart. |
| ARCH-25 | SHOULD | met | Off-boarding only. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | partly | One published event. The flow is synchronous by decision AD-10. |
| ARCH-28 | SHOULD | met | Outbox and jobs. |
| ARCH-30 | SHOULD | met | One scope per call, three database roles. |
| ARCH-31 | SHOULD | met | Service checks tokens and role. mTLS, address guard, database grants. |
| ARCH-33 | SHOULD | met | `Retrier` and the agent retry loop. |
| ARCH-34 | SHOULD | partly | Agents only. |

### DATA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | not met | `data-model.md` "CDM mapping" is a table of owners and columns, not a model. The spec's section 7 diagram was not carried over. |
| DATA-02 | SHOULD | met | Logical class diagram. |
| DATA-03 | SHOULD | partly | Physical diagram omits `organization`, `correlation_id`, `created_at`, `updated_at` and `shedlock` columns in places. |
| DATA-04 | SHOULD | not met | The CDM section describes storage. |
| DATA-05 | SHOULD | not met | It is built around `participant_id` (uuid). |
| DATA-06 | SHOULD | not met | No CDM associations. |
| DATA-07 | SHOULD | not met | No status values in the CDM section. |
| DATA-08 | SHOULD | not met | No CDM associations. |
| DATA-09 | SHOULD | not met | No CDM classes. |
| DATA-10 | SHOULD | not met | No business types. |
| DATA-11 | SHOULD | not applicable | No CDM attributes to judge. |
| DATA-12 | SHOULD | not applicable | Same. |
| DATA-13 | SHOULD | not met | No multiplicities in a CDM. |
| DATA-14 | SHOULD | not applicable | No CDM classes. |
| DATA-15 | SHOULD | not met | Mixes concepts with table and column names. |
| DATA-16 | SHOULD | not applicable | No CDM attributes. |
| DATA-17 | SHOULD | met | Mermaid `classDiagram`. |
| DATA-19 | SHOULD | not met | No candidate keys. Several attributes have no type. |
| DATA-20 | SHOULD | partly | Most have both ends. The lock and outbox links do not all. |
| DATA-21 | SHOULD | not applicable | No many-to-many. |
| DATA-22 | SHOULD | not met | `erDiagram`, but D158 asks for UML. |
| DATA-23 | SHOULD | partly | Types without lengths. |
| DATA-24 | SHOULD | partly | Primary keys marked. Foreign keys only as lines. |
| DATA-25 | SHOULD | partly | Some indexes named in text. Others (for example `attempt_start_participant`) are missing. |
| DATA-26 | MUST | partly | Logical model follows the domain. No CDM to update. |
| DATA-27 | MUST | met | Code and contract agree on the enums read. |
| DATA-28 | MUST | partly | `NOT_PERFORMED` in `glossary.md:12`, `architecture.md:55`, `operations.md:33`. |
| DATA-29 | MUST | not met | No versioned CDM and no single source for CDM and API. The OpenAPI is also kept in two copies. |

### SEC, OPS, OWASP, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | `docs/threat-model.md`, address guard, role design. |
| SEC-02 | MUST | partly | Good practice seen. The guideline document is not in the input, so full compliance cannot be shown. |
| SEC-07 | SHOULD | met | Keycloak OIDC with PKCE (`app.config.ts`). |
| SEC-11 | SHOULD | not applicable | No ELK in this build. |
| SEC-12 | SHOULD | not applicable | D124. |
| SEC-13 | SHOULD | not applicable | D124. |
| SEC-15 | SHOULD | partly | mTLS is used, through an own HttpClient setup, not the Simpl client. |
| SEC-22 | SHOULD | not applicable | No agent administration here. |
| SEC-23 | SHOULD | met | Rights follow role `IATTR_M`. |
| OPS-01 | SHOULD | met | Plain PostgreSQL. |
| OPS-02 | SHOULD | met | Synthetic stubs and data. |
| OPS-03 | SHOULD | not applicable | No production data. |
| OPS-17 | SHOULD | not applicable | D124, D158. |
| OPS-29 | SHOULD | not applicable | D124, D158. |
| OPS-37 | MUST | not applicable | D158. |
| OWASP-01 | MUST | partly | Strong on access control and SSRF. Gaps: logging, no rate limit, open UI dependency findings (`SECURITY-SCAN.md`). |
| OWASP-05 | MUST | met | STRIDE per interface. It names flooding on I1 but lists no rate control. |
| OWASP-10 | MUST | partly | Denials are counted. Who was denied is lost. Alerting is outside (D113). |
| UX-01 | MUST | partly | axe tests and decided texts. No eUI component, own CSS, contrast not measured. |

## 3. Disagreements with the build's own documents

**Reported as fine, but I find otherwise**

| Document says | What the code shows |
|---|---|
| `QUALITY.md` Q103: limits "Met in tests" | Token cache and executor are unbounded. Only the backend has full container limits. |
| `QUALITY.md` Q108 and `operations.md:13`: refused calls log the problem type | `problemType` is not in the log template. `userId` and `operation` are read from the wrong place. |
| `QUALITY.md` Q104: procedure in `operations.md` | The procedure is there. The availability target, RTO and RPO that D157 requires are not. |
| `QUALITY.md` NFR-13: "Present" | One entry has no reason. Rules are missing from the table. |
| `QUALITY.md` line 3: "Rules D124 and D158 do not apply" | D124 and D158 are decisions that apply. They list rules that do not, ask `QUALITY.md` to list them, and require documents. |
| `operations.md:27`: calls in flight finish or time out within shutdown | Shutdown is 20 s. A call may take 60 s. |
| `operations.md:34`: job label `outbox` | The label is `relay`. An alert built on this would never fire. |
| `REUSE.md`: one line per catalogue entry and Simpl library | True for those. It is not complete for REUSE-07 (see the table above). |

**Missing from `DEVIATIONS.md`:** the hand-written router, JPA and MapStruct unused, the common logging library unused, Resilience4j added without a decision, no CDM diagram, no RTO and RPO text, unbounded executor against D124, UI proxy tied to compose. The stack file also says a deviation needs a decision and that `DEVIATIONS.md` alone is not enough. Items 2 to 5 there have no decision.

**The other way round**

- `REUSE.md` calls env-based secrets a deviation from OpenBao. MACH-07 is met, and E110 allows environment variables in this build.
- `REUSE.md` and `DEVIATIONS.md` are honest about eUI, tracing, `simpl-api-iaa` and the excluded autoconfigurations. I did not check the claim that `simpl-api-iaa` lacks the needed operations. Users and Roles read and update look like published operations, so that part deserves a second look.

## 4. Findings for the next run

**Briefs**
1. Require a test that reads the real JSON log line of a refused call and asserts `userId`, `operation` and `problemType`.
2. Give a fixed checklist for `operations.md`: availability, RTO, RPO, backup, restore rehearsal with its result, design load.
3. Require the UI image to take proxy upstreams and resolver from env, and add a check that renders the Helm chart values into it.
4. Ask for a "bounds" table: every cache, pool, executor, list and container, with its limit.

**Decisions**
5. Settle the request-handling conflict. D153, D143 and D161 ask for a strict order that pushed the writer to a hand-written filter, while the stack file forbids a hand-written router. Say which wins, or name the Spring extension points to use.
6. Decide on tracing (Micrometer or own), eUI components, `simpl-api-iaa`, JPA versus JDBC, common logging and Resilience4j. The writer cannot get these approved during a run.
7. State a timeout for token calls and a rule for the exchanged-token cache.
8. Say whether `forced_request` rows fall under audit retention.

**Rules and checks**
9. Make these automatic: glossary has a CDM class column; enum names in docs exist in the contract; `data-model.md` has three `classDiagram` blocks; every compose service has CPU and memory limits; declared dependencies are used; metric names in docs exist in code.
10. DATA-04 to DATA-16 all fail together when the CDM is missing. Gate them behind DATA-01, and ship the spec's section 7 diagram as the starting file.
11. NFR-06 mixes "states targets" and "restore is tested". Split it, so each half gets its own verdict.
12. Put the Secure Development Guideline in the input, or drop SEC-02 from the review set.

*Method note: I made one temporary rule list in `/tmp` and removed it. I changed nothing in the run folder.*
