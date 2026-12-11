# Design review

Offboarding service, factory run 5. I reviewed the code, configuration and docs under `build/work/`, read against `rules.json`, the decisions and `reuse-catalogue.yaml`. I formed each verdict before reading `DEVIATIONS.md`, `REUSE.md` and `QUALITY.md`.

## 1. In short

**Rules reviewed:** 153. These are all rules with `check: review` and step 70.

| Level | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| MUST (52) | 29 | 20 | 1 | 2 |
| SHOULD (101) | 62 | 24 | 3 | 12 |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| DDD | 2 | 0 | 0 | 0 |
| MACH | 6 | 0 | 0 | 0 |
| MSV | 3 | 1 | 0 | 1 |
| OWT | 3 | 3 | 0 | 0 |
| OWA | 0 | 1 | 0 | 0 |
| REUSE | 3 | 5 | 0 | 0 |
| NFR | 3 | 3 | 0 | 0 |
| SOA | 1 | 0 | 0 | 0 |
| API | 16 | 3 | 0 | 2 |
| CODE | 9 | 11 | 4 | 1 |
| ARCH | 18 | 5 | 0 | 2 |
| DATA | 20 | 7 | 0 | 1 |
| SEC | 3 | 3 | 0 | 3 |
| OPS | 2 | 0 | 0 | 4 |
| OWASP | 2 | 1 | 0 | 0 |
| UX | 0 | 1 | 0 | 0 |

**The five most important findings**

1. **Security and parsing are partly built by hand, and `REUSE.md` does not say so.**
   - `ServiceTokens.java:67-95` is a hand-written OAuth 2.0 client for client credentials and RFC 8693 token exchange. Spring Security's OAuth2 client does both.
   - `AgentClient.java:255-264` parses PEM keys by hand; Spring Boot SSL bundles do this.
   - `Inputs.java:36-87` is a hand-written percent-decoder and query parser.
   - `Routes.java` is a hand-written router.
   - `REUSE.md` lists none of these as "built instead". This affects REUSE-01, REUSE-02 and REUSE-07.
2. **Resources are not fully bounded (NFR-05).**
   - `CheckRunner.java:39` uses `Executors.newFixedThreadPool(64)`, whose task queue has no limit. `ManagementServer.java:47` has the same pattern.
   - Under concurrent attempts, agent checks wait in the queue past the 30 s deadline and silently become NOT_POSSIBLE.
   - The `ui` container has no CPU or memory limits. Neither do `stubs`, `agents` and `agents-tls`.
   - D124 asked for "the agent executor bounded". Only its thread count is bounded.
3. **Secure defaults are incomplete (OWT-A02, OWT-A07, OWA-API8).**
   - `/metrics` has no authentication and is published on host port 8487.
   - Neither nginx nor the API sends security headers (CSP, X-Frame-Options, X-Content-Type-Options).
   - Repeated 401s are counted but never limited.
   - Tomcat's strict parsing is relaxed: `rejectIllegalHeader=false` and relaxed path and query characters (`OffboardingApplication.java:91-95`).
4. **The correlation id is lost on the check threads (MSV-09, a MUST), and failure causes are dropped.**
   - The MDC is not passed into the `CheckRunner` pool, so the log lines in `AgentClient.java:141,163` carry no `correlationId` (D127 says every line).
   - TLS, timeout and IO failures of agent calls are turned into NOT_POSSIBLE without logging the cause (`AgentClient.java:143-149`), which hurts CODE-20.
5. **Code rules: one MUST is not met, and tooling is missing.**
   - No class depends on an interface. `OffboardingService` takes the concrete `IdentityProviderClient`, `GovernanceNeighbours`, `Store` and `CheckRunner` (CODE-11, MUST).
   - There is no Checkstyle, SpotBugs, PMD or ESLint configuration (CODE-55), so the static-analysis target of Q106 cannot be measured.
   - `QUALITY.md` does not list that target as unmeasured (NFR-13).

**One more design point:** graceful shutdown waits 20 s (`application.properties`), but an off-boarding call may run for 60 s. A stop during a long attempt therefore always leaves the attempt to the recovery job. That is safe, but `operations.md` says calls in flight end within 20 s, and that is not true for these calls.

## 2. Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | met | `docs/glossary.md` has term, definition, model class and API names. |
| DDD-14 | MUST | met | The Identity Provider model is translated only in `clients/Participant.java` and `clients/IdentityProviderClient.java`. The API keeps its own terms. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | The backend has its own Dockerfile and image. The UI is separate. |
| MACH-02 | MUST | met | Neighbours are reached only over HTTP through `clients/*`. No other component's database is used. |
| MACH-03 | MUST | met | `openapi/offboarding-v1.yaml` and `docs/asyncapi.yaml` are identical to the decided specs (diff is empty). |
| MACH-06 | SHOULD | met | The lock, outbox and attempts live in PostgreSQL (`Store.java`). Jobs run under advisory locks. |
| MACH-07 | MUST | met | `Settings.java` reads everything from the environment. Secrets default to empty. Test values sit in compose (deviation 15). The `jwtIssuer` default contains `localhost:8483`, which is a host-specific value in code. |
| MACH-09 | SHOULD | met | `server.shutdown=graceful`, `stop_grace_period: 25s`, healthchecks. Note: the 20 s shutdown is shorter than the 60 s call deadline. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | The database is owned by the service. The roles are per service (`V1__offboarding.sql` grants). |
| MSV-04 | MUST | not applicable | The service consumes no events. It publishes an `eventId` header for consumers (`Jobs.java:145`). |
| MSV-06 | MUST | met | `NeighbourHttp.java` sets a timeout, retries after PT1S and PT2S, keeps a deadline, and answers 503. The contract documents 503. |
| MSV-09 | MUST | partly | The id goes out in headers and Kafka headers. The MDC is not passed into the `CheckRunner` pool, so `AgentClient` log lines have no `correlationId`. |
| MSV-10 | SHOULD | met | Logstash JSON logs, Micrometer metrics on port 8081. |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | Problem bodies are fine. `/metrics` has no auth on host port 8487. `rejectIllegalHeader=false` and relaxed characters. No security headers. |
| OWT-A04 | MUST | partly | Plain HTTP, JDBC and Kafka inside the stack (deviation 13). The outbox stores the e-mail address in clear until sent. Nothing is encrypted at rest. No secrets in logs. |
| OWT-A07 | MUST | partly | `TokenValidator` checks signature, issuer, audience and expiry with zero skew. There is no limit on repeated failures, only a counter. |
| OWT-A08 | MUST | met | Images are pinned by digest. Jackson is used as a tree only, with duplicate detection. Agent answers are checked strictly (`validSummary`). |
| OWT-A09 | MUST | met | Each refusal gives one structured line and a counter (`ApiGate.refuse`). Alerting sits outside the component (D113). |
| OWT-A10 | MUST | met | Fails closed. Half-done attempts become INTERRUPTED or VOID and the recovery job closes them. Minor: missing TLS material only logs a warning (`AgentClient.java:245`). |
| OWA-API8 | SHOULD | partly | The OpenAPI states an https server. Allowed origins and security headers are not stated or set (`ui/nginx.conf`). |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | JWT validation uses Nimbus through Spring Security. The OAuth2 token client (`ServiceTokens.java`) and PEM key parsing (`AgentClient.java:255`) are own code. |
| REUSE-02 | SHOULD | partly | Own percent-decoder and query parser (`Inputs.java:36-87`) and own router (`Routes.java`). JSON in `ManagementServer` is built by string concatenation. |
| REUSE-03 | SHOULD | partly | The products (Keycloak, PostgreSQL, Kafka) are reused. Actuator is replaced by a JDK `HttpServer`. Spring MVC and the security chain are replaced by one filter. |
| REUSE-04 | MUST | met | OpenAPI, OIDC, RFC 8693, RFC 9457 problem details, AsyncAPI, W3C traceparent. |
| REUSE-05 | SHOULD | met | `REUSE.md` has one line per catalogue entry with a reason. |
| REUSE-06 | SHOULD | partly | Patterns are applied (transactional outbox, front controller, circuit breaker, lease lock, four eyes). No section names them with where they are used. Only three appear by name in `architecture.md`. |
| REUSE-07 | MUST | partly | `REUSE.md` exists, but leaves out the own OAuth2 client, the query and path parsing, and the PEM parsing. |
| REUSE-09 | SHOULD | met | Extension points only: Tomcat valve and connector customisers. No library code is copied. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | SQL is bounded (LIMIT 50, 100, 20) and the pools are sized. The executor queues have no limit (`CheckRunner.java:39`, `ManagementServer.java:47`). The `ui`, `stubs`, `agents` and `agents-tls` containers have no limits. |
| NFR-06 | MUST | partly | `operations.md` states availability, RTO, RPO, backup and the restore steps. The build does not show a restore that was run; the suite covers it (E122). |
| NFR-08 | SHOULD | met | JSON logs with correlationId, traceId and spanId. `http_server_requests` per operation and status. traceparent goes on every call and in the Kafka header. |
| NFR-11 | SHOULD | met | Environment variables plus mounted `/certs` only. |
| NFR-12 | SHOULD | met | `operations.md` has the load statement and says what holds state. |
| NFR-13 | MUST | partly | `QUALITY.md` leaves Q101, Q102 and Q106 as "TBD". Static analysis and complexity are neither measured nor listed as not measured with a reason. |
| SOA-05 | SHOULD | met | `getOffboarding` is served from the store only (`AttemptQueries.java`). Operations that need the Identity Provider declare 503. |

### API (decided contract, copied unchanged)

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | met | `docs/data-model.md` CDM. |
| API-02 | SHOULD | partly | Schemas are defined locally in the OpenAPI. They do not reference a CDM artefact. |
| API-03 | SHOULD | met | Written by hand as a decided spec (D101). |
| API-10 | SHOULD | met | `participants`, `offboardings`, `forcedOffboardingRequests`. |
| API-11 | SHOULD | met | GET reads. POST creates or triggers `/confirmation` and `/cancellation`. |
| API-15 | SHOULD | met | `organization`. |
| API-19 | SHOULD | met | Business names such as `revokedCredentials` and `failedAccounts`. |
| API-22 | SHOULD | met | Realistic UUIDs and values in the examples. |
| API-28 | SHOULD | met | Collections, documents and controllers. |
| API-30 | SHOULD | met | `/offboardings/{offboardingId}`. |
| API-35 | SHOULD | met | Accept is sent in `NeighbourHttp.java:79`, `AgentClient.java:128` and `ui/src/lib/api.ts:30`. |
| API-49 | SHOULD | partly | `info.description` starts in business terms, then fills up with process history (decision ids, validation rounds). |
| API-50 | SHOULD | met | Resources use `id`. |
| API-51 | SHOULD | partly | `basedOnOffboardingId` is named after the target's id, not the relation. |
| API-54 | SHOULD | met | Parameter types `ParticipantId` and `RequestId`. |
| API-55 | SHOULD | met | No standard business identifier applies. |
| API-58 | SHOULD | met | `states` uses the `ForcedRequestState` enum. |
| API-60 | SHOULD | met | Path parameters and bodies have `required: true`. |
| API-62 | MUST | met | `docs/asyncapi.yaml`. |
| API-79 | SHOULD | not applicable | D158. |
| API-80 | SHOULD | not applicable | D158. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | partly | `ApiGate.doFilterInternal` and `handle`, `OffboardingService.change` and the `Settings` constructor (about 50 lines) each do several things. |
| CODE-09 | MUST | met | No merged look-alike methods found. |
| CODE-11 | MUST | not met | No interfaces for the clients or the store. Services take concrete classes (`OffboardingService.java:108`). |
| CODE-14 | MUST | met | Identifiers are in English. |
| CODE-15 | MUST | met | Comments are in English. |
| CODE-16 | MUST | partly | Advisory lock keys are magic numbers 7001 to 7004 (`Jobs.java`). A 170-character line at `Jobs.java:83`. |
| CODE-17 | MUST | partly | Terse names `Ctx`, `Resp`, `Try`, `Run`. `EmailSafe` cuts problem details and has nothing to do with e-mail (`Inputs.java:152`). |
| CODE-20 | MUST | partly | Agent call failures are not logged with a cause (`AgentClient.java:143-149`). Job failures are logged without a stack. |
| CODE-21 | SHOULD | not met | Uses Logback with the Logstash encoder, not the Log4J wrapper. Not recorded anywhere. |
| CODE-24 | MUST | met | ERROR only for unexpected errors, WARN for degraded states. |
| CODE-25 | SHOULD | met | `LOG.error` appears only on unexpected paths. |
| CODE-30 | SHOULD | partly | Refusal and audit lines are structured with `kv`. 17 other lines are plain text, and the pool-thread lines have no correlationId. |
| CODE-32 | SHOULD | partly | `Audit.java:26` logs the free-text reason, Tier 1 user ids and the operator subject. |
| CODE-33 | SHOULD | not met | Own `ApiException`, `Unavailable` and `StoreUnavailable`, not the shared framework. Recorded only as "participant-common not available". |
| CODE-34 | MUST | met | One mapping point in `ApiGate.handle`. The store wraps errors in `guard`. |
| CODE-35 | MUST | partly | The code covers architecture, Java and third-party exceptions (`Store.guard`, `NeighbourHttp`). No exception strategy is written down in `docs/`. |
| CODE-36 | MUST | met | `ProblemType` gives each exception a status and title. The OpenAPI documents each type. |
| CODE-44 | SHOULD | met | `ProblemType` enum. |
| CODE-45 | SHOULD | not applicable | D124. |
| CODE-46 | SHOULD | partly | Circuit breaker for agents only. D133 keeps the other neighbours without one. |
| CODE-48 | SHOULD | met | Spring constructor injection throughout. |
| CODE-50 | SHOULD | partly | JSON goes to stdout, ready to collect. No collector is configured. |
| CODE-52 | SHOULD | partly | Own JSON field set. The Simpl common format is not referenced. |
| CODE-54 | MUST | partly | Consistent style, but no formatter or lint rules enforce it. |
| CODE-55 | SHOULD | not met | No Checkstyle, SpotBugs or PMD in `pom.xml`. No ESLint or Prettier in `ui/`. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | Agents are reached over mTLS. No central data is held. |
| ARCH-02 | MUST | met | Only through contracts. |
| ARCH-04 | SHOULD | met | Only the neighbours that the decided interfaces require. |
| ARCH-05 | SHOULD | met | Business-level resources. |
| ARCH-07 | MUST | met | Two backend instances share the store. Jobs are locked. |
| ARCH-08 | SHOULD | met | EUPL licence in the OpenAPI. |
| ARCH-09 | SHOULD | met | Standard products. Some PostgreSQL-specific SQL (`jsonb_path_exists`, advisory locks). |
| ARCH-11 | SHOULD | met | REST plus an event. |
| ARCH-13 | SHOULD | met | Agents are reached only through the Contract Manager contract. |
| ARCH-14 | SHOULD | not applicable | D158. |
| ARCH-17 | MUST | partly | Plain transport in the stack. Outbox and dumps are in clear. |
| ARCH-18 | MUST | met | Append-only grants, unique indexes, transactions. |
| ARCH-19 | MUST | met | Targets documented, recovery job, two instances. |
| ARCH-20 | MUST | partly | The reason and user ids are logged, and kept 10 years. The e-mail address is cleared after sending (`Store.markSent`). |
| ARCH-22 | SHOULD | not applicable | D124. |
| ARCH-23 | SHOULD | met | The OpenAPI plus `docs/` describe purpose and interface. |
| ARCH-24 | SHOULD | met | Own image and build. |
| ARCH-25 | SHOULD | met | One capability: off-boarding. |
| ARCH-26 | SHOULD | met | APIs only. |
| ARCH-27 | SHOULD | partly | Only the notice is an event. The rest is synchronous by contract. |
| ARCH-28 | SHOULD | partly | The off-boarding call holds a Tomcat thread for up to 60 s. The notice is asynchronous through the outbox. |
| ARCH-30 | SHOULD | met | Narrow scopes, database grants per role. |
| ARCH-31 | SHOULD | met | Token check in the service, mTLS, database grants, nginx. |
| ARCH-33 | SHOULD | met | Retries after PT1S and PT2S on 502, 503, 504, timeouts and connection errors. |
| ARCH-34 | SHOULD | partly | Agents only (D133). |

### DATA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | CDM in `data-model.md`, Part 1. |
| DATA-02 | SHOULD | met | Logical model, Part 2. |
| DATA-03 | SHOULD | met | Physical model, Part 3. |
| DATA-04 | SHOULD | met | Business classes. |
| DATA-05 | SHOULD | partly | `disabledUserIds` and `requestedBy` are ids in the CDM. |
| DATA-06 | SHOULD | met | Associations are drawn as lines. |
| DATA-07 | SHOULD | partly | Status attributes in the CDM list no values. The values are only in the glossary and the logical model. |
| DATA-08 | SHOULD | met | Verb labels: holds, runs, records. |
| DATA-09 | SHOULD | met | UML classes with business nouns. |
| DATA-10 | SHOULD | partly | CDM attributes have no types at all. |
| DATA-11 | SHOULD | partly | `isAuthority` and `recovered` are boolean flags. |
| DATA-12 | SHOULD | partly | `statusChangeTimestamp` and `registrationTimestamp` are generic names. |
| DATA-13 | SHOULD | met | Multiplicity at both ends. |
| DATA-14 | SHOULD | met | No DTOs. |
| DATA-15 | SHOULD | met | Mostly business concepts. |
| DATA-16 | SHOULD | partly | `ParticipantAgent.credentialStatus` repeats `Credential.status` through the "latest credential" association. |
| DATA-17 | SHOULD | met | Mermaid class diagram. |
| DATA-19 | SHOULD | met | Logical types and keys. |
| DATA-20 | SHOULD | met | Multiplicities shown. |
| DATA-21 | SHOULD | not applicable | No many-to-many with own data. |
| DATA-22 | SHOULD | met | One class per table. |
| DATA-23 | SHOULD | met | Physical types; matches `V1__offboarding.sql`. |
| DATA-24 | SHOULD | met | PK and FK shown. |
| DATA-25 | SHOULD | met | Indexes section. |
| DATA-26 | MUST | met | No domain change in this build; the CDM matches. |
| DATA-27 | MUST | met | Contract unchanged. |
| DATA-28 | MUST | met | Docs match the migration. |
| DATA-29 | MUST | partly | The CDM is hand-written markdown with no version link to the OpenAPI. |

### SEC, OPS, OWASP, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | `threat-model.md` covers STRIDE for each interface. |
| SEC-02 | MUST | partly | The gaps of OWT-A02 and OWT-A07. No OCSP (deviation 12). |
| SEC-07 | SHOULD | met | keycloak-js with PKCE S256 (`ui/src/lib/auth.ts`). |
| SEC-11 | SHOULD | partly | JSON stdout, no ELK shipping. |
| SEC-12 | SHOULD | not applicable | D124. |
| SEC-13 | SHOULD | not applicable | D124. |
| SEC-15 | SHOULD | partly | Own mTLS client on HttpClient 5 instead of simpl-http-client (recorded). |
| SEC-22 | SHOULD | not applicable | No agent administration in scope. |
| SEC-23 | SHOULD | met | Realm and client roles; users get roles. |
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Example names and synthetic ids. |
| OPS-03 | SHOULD | not applicable | No production data. |
| OPS-17 | SHOULD | not applicable | D124. |
| OPS-29 | SHOULD | not applicable | D124. |
| OPS-37 | MUST | not applicable | D158. |
| OWASP-01 | MUST | partly | The A02, A04 and A07 gaps above. |
| OWASP-05 | MUST | met | Threat model with controls per interface. |
| OWASP-10 | MUST | met | Refusals and input failures are logged and counted. |
| UX-01 | MUST | partly | Own components. Only PrimeVue `ProgressBar` is used. The Simpl Figma components are not used. axe tests are present. |

## 3. Disagreements with the build's own documents

1. **`REUSE.md`, "Architectural patterns: named in architecture.md".** Partly true. Front controller, outbox relay and circuit breaker appear by name. Transactional outbox, lease lock, stateless design, least privilege and defence in depth are not named with their places.
2. **`REUSE.md` claims to be complete. It is not.** It omits these "built instead" items:
   - the OAuth2 client credentials and token exchange client (`ServiceTokens`);
   - the URL decoder and router (`Inputs`, `Routes`);
   - the PEM key loader.

   The writer treats REUSE-07 as met. I find it partly met.
3. **D124 and `QUALITY.md` Q103, "the agent executor bounded".** The thread count is bounded, the queue is not. This is not recorded.
4. **`QUALITY.md` Q106.** Static analysis without HIGH is one of the targets. No analyser is configured, and the document does not list this as not measured. NFR-13 is reported as covered; I find it partly met.
5. **`operations.md` and `QUALITY.md` Q107, "graceful shutdown ends calls in flight within 20 s".** An off-boarding call can last 60 s, so a stop cuts it off and leaves it to the recovery job. The outcome is safe, but the claim is wrong.
6. **`threat-model.md` I1, column D.** It lists Tomcat's 50 threads as a DoS control. There is no rate limiting or throttling of failed tokens, so OWT-A07 is partly met, not met in full.
7. **`DEVIATIONS.md` leaves out these departures:**
   - CODE-11: no abstractions;
   - CODE-21 and CODE-52: Logback instead of the Log4J wrapper;
   - CODE-33: own exception base;
   - CODE-55: no lint or format rules;
   - the unauthenticated `/metrics` on a host port;
   - missing security headers;
   - the relaxed Tomcat header and character settings;
   - the `ui` container without limits.
8. **The opposite direction: `QUALITY.md` marks ARCH-23 not applicable.** I find it met. The OpenAPI and `docs/` give a business purpose and the technical interface; only the registry entry is missing, and ARCH-22 covers that.

## 4. Findings for the next run

**Executor and limits**
- Require a `ThreadPoolExecutor` with a bounded queue and a rejection policy that ends as NOT_POSSIBLE.
- Require a context-propagating executor (MDC and trace) for the check pool. Add a build note: "every log line on worker threads carries correlationId".
- Require limits for every container in compose, including `ui`. Alternatively, decide that test doubles are exempt.

**Security**
- Decide on security headers for nginx and the API.
- Decide whether the management port may be published to the host without auth. If the tests need it, record that as a test-only deviation.
- Decide that limiting repeated 401s belongs to the gateway and is not applicable here, or ask for a simple per-client limiter.

**Reuse**
- Name in the build notes: Spring Security OAuth2 client for client credentials and token exchange, Spring Boot SSL bundles for PEM, and `UriComponentsBuilder` or the servlet container for query parsing. When the writer does not use them, `REUSE.md` must say why.
- Add a `REUSE.md` check: each class in `support/` and `clients/` that does security, parsing or transport appears as a row.

**Code rules**
- Decide how CODE-11 applies, for example "client and store ports as interfaces, one adapter each". It fails silently every run.
- Decide CODE-21, CODE-33 and CODE-52: either the libraries are unavailable (record that in `DEVIATIONS.md`) or not applicable to a stack-only build.

**Quality**
- Add Checkstyle or SpotBugs and ESLint to the build, so Q106 can be measured.
- Require `QUALITY.md` to list each Q target as measured (with the value) or not measured (with a reason). "TBD" should not pass.
- Align `spring.lifecycle.timeout-per-shutdown-phase` with the call deadline, or decide that the recovery job is the accepted path, and correct the docs.

**Data and API**
- CDM style: add business types and value lists, avoid boolean flags and generic timestamps (DATA-07, 10, 11, 12).
- Move the process history out of `info.description` into an `x-history` note in the decided spec.
- Mark the API-* rules that judge the decided contract as spec-owned, so step 70 does not re-review an unchanged copy.

**Rules file**
- Merge the overlaps that inflate the review: ARCH-34 and CODE-46, SEC-11 and CODE-50, OWASP-10 and OWT-A09, ARCH-26 and MACH-02.
