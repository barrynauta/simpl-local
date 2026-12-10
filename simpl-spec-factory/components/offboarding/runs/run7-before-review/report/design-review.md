# Design review

## 1. In short

I reviewed 153 rules by reading the code, configuration and documents. I ran nothing and changed nothing, so test counts, coverage and scan results are not verified.

| Level | Met | Partly | Not met | Not applicable | Total |
|---|---|---|---|---|---|
| MUST | 31 | 12 | 5 | 4 | 52 |
| SHOULD | 50 | 21 | 18 | 12 | 101 |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| API | 16 | 2 | 1 | 2 |
| ARCH | 16 | 6 | 0 | 3 |
| CODE | 18 | 4 | 2 | 1 |
| DATA | 5 | 5 | 17 | 1 |
| DDD | 1 | 0 | 1 | 0 |
| MACH | 5 | 1 | 0 | 0 |
| MSV | 3 | 1 | 0 | 1 |
| NFR | 0 | 4 | 2 | 0 |
| OPS | 2 | 0 | 0 | 4 |
| OWA | 0 | 1 | 0 | 0 |
| OWASP | 2 | 1 | 0 | 0 |
| OWT | 4 | 2 | 0 | 0 |
| REUSE | 4 | 4 | 0 | 0 |
| SEC | 4 | 2 | 0 | 3 |
| SOA | 1 | 0 | 0 | 0 |
| UX | 0 | 0 | 0 | 1 |

The service core is sound: clear ports, append-only audit, outbox, guarded agent calls and strict token checks. The weak spots are documents, resource bounds and stack conformance.

**Five most important findings**

1. **Required documents are missing or wrong.** There is no conceptual data model, only a mapping table (`docs/data-model.md`). The glossary has no CDM class column. `docs/operations.md` states no availability target, RTO, RPO or design load, although D124 and D157 ask for them. Three documents use an outcome `NOT_PERFORMED` that does not exist (the code and contract say `NOT_POSSIBLE`).
2. **Resources are not bounded.** The call executor is unbounded (`config/ServiceConfig.java:42`), against D124. Exchanged tokens are cached in memory under a new key per operator token and never evicted (`client/ServiceTokens.java:54,94`). Up to 100,000 credentials can be collected per list (`IdentityProviderClient.MAX_PAGES`). The `ui` and `postgres` containers have no limits.
3. **Token calls have no configured timeout.** The token clients are built with defaults (`ServiceTokens.java:55`). `tokens.exchange` is called outside the `TimeBox` (`ChangeRunner.java:92`, `CheckRunner.java:108`). A hanging token endpoint can outlast the 60 s deadline and the 30 s check deadline.
4. **The declared stack is followed on paper more than in code.** There is a hand-written route table and front filter (`web/Routes.java:28`, `RequestGuardFilter`), which the stack file excludes. No main class imports a Simpl library. MapStruct, JPA and springdoc are declared and unused. No eUI component is used and the module federation remote is not built. No decision approves any of this.
5. **The UI image is tied to the test stack.** `offboarding-fe/docker/default.conf.template:21,37` hard-codes `http://backend:8080` and `http://stubs:8080`, including a rewrite to the stub path. The Helm chart cannot change either.

## 2. Verdicts

Paths: `B/` is `offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/`.

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | met | Spring Security validates JWTs and does token exchange; mTLS through Spring `SslBundle`; hashing through JCA. |
| REUSE-02 | SHOULD | partly | Own query string parser and percent decoder (`B/web/RequestGuard.java:89,109`), CIDR parser (`AddressPolicy.java:57`), base58 (`CredentialIdFunction.java:31`), traceparent handling; `config.json` built by unescaped shell heredoc. |
| REUSE-03 | SHOULD | met | PostgreSQL, Keycloak, Kafka, ShedLock, Resilience4j. The participant lock is a small table, which is reasonable. |
| REUSE-04 | MUST | met | OpenAPI, AsyncAPI, OAuth 2.0 token exchange, RFC 9457 shape. No CloudEvents envelope is a recorded decision (AD-13). |
| REUSE-05 | SHOULD | partly | Every catalogue entry has a line. `simpl-http-client` is not used, and the own code is not behind an adapter named after it, as D124 asks. |
| REUSE-06 | SHOULD | partly | Outbox, retry and breaker are named in one `REUSE.md` row without saying where. Retry and time limit are own classes (`Retrier`, `TimeBox`) although Resilience4j is present. No over-engineering of note. |
| REUSE-07 | MUST | partly | `REUSE.md` omits the own router, retry, time box, query parser, CIDR and base58, and the unused MapStruct, JPA and springdoc. |
| REUSE-09 | SHOULD | met | Frameworks are changed through beans and configuration (exclusions, firewall, observation convention). Nothing is copied. |

### NFR

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | not met | Finding 2. Also no CPU limit and no liveness probe in the UI chart. Good: Hikari 10, paged jobs, body and response size caps, backend container limits. |
| NFR-06 | MUST | not met | `docs/operations.md` has a backup procedure but no availability, RTO or RPO. `QUALITY.md` says the restore was not rehearsed. |
| NFR-08 | SHOULD | partly | JSON logs, correlation id, inbound metrics per operation. No metrics for outgoing calls. Trace context is hand-made and the relay does not carry the request's trace (`OutboxRelay.publish`). |
| NFR-11 | SHOULD | partly | Backend is env-only. UI upstreams are baked into the image (finding 5). |
| NFR-12 | SHOULD | partly | Statelessness is described (`documents/deployment.md`). No design load in any shipped document. |
| NFR-13 | MUST | partly | The table exists. Q102 says "Not measured" with no reason. Restore and crash are not measured. |

### MACH, MSV, SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Own Dockerfile and chart per component. |
| MACH-02 | MUST | met | Neighbours only over HTTP and Kafka. |
| MACH-03 | MUST | met | Five operations match the contract. Only test clock and spec download are outside it. |
| MACH-06 | SHOULD | met | State in PostgreSQL. Breaker and token cache are per instance and safe to lose. |
| MACH-07 | MUST | partly | Backend: no secret defaults (`application.yaml`). UI: hosts hard-coded in the image. |
| MACH-09 | SHOULD | met | Non-root containers, `server.shutdown: graceful`, 20 s phase, replica count in chart. |
| MSV-02 | MUST | met | Own database and roles. |
| MSV-04 | MUST | n/a | No event consumer. |
| MSV-06 | MUST | partly | Timeouts, retries and 503 for neighbours and agents. Token calls (finding 3) and JDBC statements have none configured. |
| MSV-09 | MUST | met | `CorrelationFilter`, `TraceHeaders`, Kafka header, log template field, job ids. |
| MSV-10 | SHOULD | met | `offboarding-log-template.json`, `/metrics`, job counters. |
| SOA-05 | SHOULD | met | Reading an attempt needs only the store. Operations that need the Identity Provider answer 503. |

### Security: OWT, OWASP, OWA, SEC

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Actuator access defaults to none; test clock off by default; no stack traces in problems; UI security headers. |
| OWT-A04 | MUST | partly | mTLS to agents. Nothing requires TLS to neighbours, database or Kafka; the chart has no setting for Kafka security. |
| OWT-A07 | MUST | partly | Signature, issuer, audience, expiry and subject checked (`SecurityConfig.jwtDecoder`). No limit on repeated failures. |
| OWT-A08 | MUST | met | Agent certificate bound to the credential id; DNS answers checked; images pinned by digest; strict JSON. |
| OWT-A09 | MUST | met | `RefusalLog` logs and counts every refusal, without tokens. |
| OWT-A10 | MUST | met | Start entry before any change, recovery job, fail-closed checks, unique completion index. |
| OWASP-01 | MUST | partly | Follows from the A04 and A07 gaps. |
| OWASP-05 | MUST | met | `docs/threat-model.md`, STRIDE per interface. It lists "flood" as a threat with no flood control. |
| OWASP-10 | MUST | met | As OWT-A09. |
| OWA-API8 | SHOULD | partly | HTTPS server URL and safe errors. No stated CORS or HSTS rule. |
| SEC-01 | MUST | met | Threat model and controls in code. |
| SEC-02 | MUST | n/a | Guideline document not available. |
| SEC-07 | SHOULD | met | OAuth2 scheme in the contract; Keycloak tokens validated. |
| SEC-11 | SHOULD | met | JSON on stdout. |
| SEC-12, SEC-13 | SHOULD | n/a | D124. |
| SEC-15 | SHOULD | partly | Own mTLS client (`ClientConfig.agentHttpClient`), not the shared one. The reason is given in `REUSE.md`. |
| SEC-22 | SHOULD | partly | `documents/installation.md` lists technical database roles and a service client, but not how operator accounts are first created. |
| SEC-23 | SHOULD | met | Rights hang on role `IATTR_M`. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | Only governance authority services are central. |
| ARCH-02 | MUST | met | Dependencies are behind `Ports` and published APIs. |
| ARCH-04 | SHOULD | met | Each dependency maps to a step of the flow. |
| ARCH-05 | SHOULD | met | Schemas are business terms. |
| ARCH-07 | MUST | met | DB lock, ShedLock, outbox; `replicaCount` is a value (default 1). |
| ARCH-08, 09 | SHOULD | met | EUPL `LICENSE`; no vendor SDK. |
| ARCH-11, 13 | SHOULD | met | Generic API; docs describe contracts. |
| ARCH-14 | SHOULD | n/a | D158. |
| ARCH-17 | MUST | partly | Access control is good; transport encryption not enforced (OWT-A04). |
| ARCH-18 | MUST | met | Validation, transactions, insert-only grants (`001-schema.sql`). |
| ARCH-19 | MUST | partly | Replicas possible; backup only described; no backup job; one replica by default. |
| ARCH-20 | MUST | met | Recipient and body erased after sending; e-mail address not logged. |
| ARCH-22, 23 | SHOULD | n/a | D124. |
| ARCH-24, 25, 26 | SHOULD | met | Own build and chart; one capability; own database. |
| ARCH-27 | SHOULD | partly | Only the e-mail is published; no state-change event (decided, A23). |
| ARCH-28 | SHOULD | partly | E-mail is asynchronous; the off-boarding holds the request up to 60 s (decided). |
| ARCH-30 | SHOULD | partly | Narrow scopes and DB roles, but the running service also holds the schema owner password (`application.yaml:54`). |
| ARCH-31 | SHOULD | met | Service validates token, role and input itself. |
| ARCH-33 | SHOULD | met | `Retrier` and agent retry loop. Token exchange is not retried. |
| ARCH-34 | SHOULD | partly | Breaker for agents only (D133). |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06, 09 | MUST | met | Small, single-purpose methods; no flag-driven merges. |
| CODE-11 | MUST | partly | Neighbours and store are interfaces. Services depend on concrete `CheckRunner`, `ChangeRunner`, `AttemptRecorder`, and `ForcedRequestService` on `OffboardingService`. `observability` imports `web.Routes`. |
| CODE-14, 15, 16, 17 | MUST | met | English, readable, well named. The `Refusal[]` out-parameter is the one awkward spot. |
| CODE-20 | MUST | met | Failures logged with attempt and item id. Job-level failures drop the stack trace (`Jobs.withJobContext`). |
| CODE-21 | SHOULD | partly | Log4j2, but an own template, not the wrapper. |
| CODE-24 | MUST | met | Info, warn and error used sensibly. |
| CODE-25, 30, 32 | SHOULD | met | Error only for unexpected cases; MDC context; no personal contact data logged. |
| CODE-33 | SHOULD | not met | Own `RuntimeException` types; shared handler excluded. |
| CODE-34, 35, 36 | MUST | met | `ApiExceptionHandler`, `ProblemWriter`, `ProblemType` give one mapping for all sources. |
| CODE-44 | SHOULD | met | `ProblemType` enum. |
| CODE-45 | SHOULD | n/a | D124, D158. |
| CODE-46 | SHOULD | partly | Breaker on agent calls only. |
| CODE-48, 50 | SHOULD | met | Spring wiring; stdout logs. |
| CODE-52 | SHOULD | not met | `offboarding-log-template.json` is an own format; Simpl logging auto-configuration partly excluded. |
| CODE-54 | MUST | partly | Spotless via parent. Stack rules broken (finding 4). |
| CODE-55 | SHOULD | met | Spotless, Prettier, ESLint config. Shell scripts have no linter. |

### API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM file ships with the OpenAPI or AsyncAPI. |
| API-02 | SHOULD | partly | Contract is internally consistent, but there is no CDM in the build to reference. |
| API-03 | SHOULD | met | Contract is identical to the input; generation disabled. |
| API-10, 11, 15, 19, 22 | SHOULD | met | `offboardings`, `forcedOffboardingRequests`; fitting methods; US spelling; realistic examples. |
| API-28, 30, 35, 49, 50 | SHOULD | met | Documents, collections, controllers; `/{id}` paths; `Accept` set on calls; business description; `id`. |
| API-51 | SHOULD | partly | `basedOnOffboardingId`, `offboardingId` are named after the identifier. |
| API-54, 55, 58, 60 | SHOULD | met | `ParticipantId`, `RequestId`; `states` enum; required flags set. |
| API-62 | MUST | met | `docs/asyncapi.yaml`. |
| API-79, 80 | SHOULD | n/a | D158. |

### DATA and DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | not met | "CDM mapping" is a table, not the UML class diagram D158 asks for. |
| DATA-04 to DATA-16 (13 rules) | SHOULD | not met | One cause: there is no CDM diagram to satisfy them. |
| DATA-02, 03 | SHOULD | met | Logical and physical diagrams exist. |
| DATA-17, 20 | SHOULD | met | Logical model is a `classDiagram` with multiplicities. |
| DATA-19 | SHOULD | partly | Types given; candidate keys not declared. `disabledUserIds: uuid[]` while code holds strings. |
| DATA-21 | SHOULD | n/a | No many-to-many. |
| DATA-22 | SHOULD | not met | `erDiagram`, not a UML class diagram. |
| DATA-23 | SHOULD | partly | Several columns missing (`created_at`, `updated_at`, `organization`, outbox `correlation_id`). |
| DATA-24 | SHOULD | partly | Primary keys shown; foreign keys only as relation lines. |
| DATA-25 | SHOULD | partly | Unique and queue indexes listed; four others in the SQL are not. |
| DATA-26 | MUST | not met | No CDM carries the domain. |
| DATA-27 | MUST | met | API contract matches the code's domain. |
| DATA-28 | MUST | partly | Documents are stale on `NOT_PERFORMED`. |
| DATA-29 | MUST | not met | CDM is not versioned with the API in the build. |
| DDD-03 | MUST | not met | `docs/glossary.md` has no CDM class, misses most API schemas, and has a wrong value (line 12). |
| DDD-14 | MUST | met | `ParticipantMapper`, `Summaries`, `UserUpdate` translate at the edge. |

### OPS and UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OPS-01, 02 | SHOULD | met | No OVH services; synthetic fixtures. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17, 29 | SHOULD | n/a | D124, D158. |
| OPS-37 | MUST | n/a | D158. |
| UX-01 | MUST | n/a | UX guidelines not available. No eUI components are used, which is a likely future failure. |

## 3. Disagreements with the build's own documents

The build's documents do not judge rule by rule, so these are disagreements with their claims.

| Document says | I find |
|---|---|
| `QUALITY.md:3`: "Rules D124 and D158 do not apply to this build" | Wrong. D124 and D158 are decisions that apply. They ask `QUALITY.md` to list the rules that do not apply. It lists none. |
| `QUALITY.md`: Q103 limits (NFR-04, NFR-05) "Met in tests" | NFR-05 is not met: unbounded executor and token cache, two containers without limits. |
| `QUALITY.md`: Q104 "Procedure in docs/operations.md" | The procedure is there. The targets are not. |
| `QUALITY.md`: Q105 covered by two backends | The design load is not stated in the shipped documents. |
| `REUSE.md`: starter "Kept: ObjectMapper, InstantSource, ..." | The auto-configurations are active, but the code builds its own `JsonMapper` in several classes and its own clock. |
| `REUSE.md`: `simpl-api-iaa` "No, deviation"; `simpl-test-lib` "Available to the tests" | `simpl-api-iaa` is still a dependency and unused. I found no use of the test library in a quick search. |
| `REUSE.md`: OpenBao and EJBCA are deviations | Stricter than needed. E110 already decides both for this build. |
| `DEVIATIONS.md` 2 to 5 | Honest, but the stack file says a deviation needs an approved decision and `DEVIATIONS.md` alone is not enough. The hand-written router is not listed at all. |
| `DEVIATIONS.md` 2 and `UI-NOTES.md` 10 | They give different reasons for not using eUI components. |
| `docs/operations.md:34` | Names metric label `job="outbox"`. The code uses `relay`, so an alert built on this would never fire. |
| `docs/data-model.md` | Presents the mapping table as the CDM part that D141 and D158 ask for. It is not one. |

I did not check the claim that `simpl-api-iaa` lacks the needed operations.

## 4. Findings for the next run

1. **Make required document contents machine-checked.** Check for a `classDiagram` CDM, a glossary column "CDM class", the strings for availability, RTO, RPO and design load, and enum values in docs that exist in the contract. D124 and D141 have been missed in several runs.
2. **Give the CDM as an input file.** D114 points to section 7 of the architecture. Ship it as a diagram the build must copy and map to.
3. **State bounds as testable items.** No `newVirtualThreadPerTaskExecutor` without a semaphore, every cache has a size and expiry, every compose service has limits.
4. **Name token calls as a dependency.** Add the token endpoint and JWKS to the per-dependency timeout decision, with a test where the token endpoint hangs.
5. **Settle the stack conflicts before the build.** Decide on: own request guard against "no hand-written router" (D153 ordering seems to push the writer there), excluded starter parts, `simpl-api-iaa`, tracing, eUI components, module federation. Without a decision the writer deviates silently or adds unused dependencies.
6. **Extend `check_stack.py`.** A declared dependency should be imported. The UI should import eUI. The federation remote should build.
7. **Add a UI portability rule.** Proxy upstreams come from environment variables, and no stub path appears in the product image.
8. **Refresh D124 and D158.** They exempt rules because there is "no Helm chart or pipeline". Since D160 there is a chart and `pipeline.variables.sh`, so ARCH-14 and OPS-29 can be reviewed again.
9. **Give `QUALITY.md` a fixed template** with one row per NFR rule id and per not-applicable rule.
10. **Group dependent rules.** One missing CDM produces 17 DATA, API and DDD verdicts. A rule "depends on DATA-01" would keep counts readable across runs.
