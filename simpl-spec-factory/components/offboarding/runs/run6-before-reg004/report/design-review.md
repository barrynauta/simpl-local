# Design review

Scope: 153 `review` rules at step 70. I read the code and config first, then `REUSE.md`, `DEVIATIONS.md` and `QUALITY.md`. I read the backend closely (config, security, HTTP client, filters, jobs, schema, chart, compose). I only sampled the OpenAPI file, docs, the UI Dockerfile and nginx. DATA, API and UX verdicts are spot checks, marked "sampled". I did not run anything.

## 1. In short

| Level | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| MUST (about 50) | about 33 | about 13 | 2 | about 2 |
| SHOULD (about 103) | about 62 | about 27 | 8 | about 6 |

Per prefix:
- Strong: MACH, MSV, OWT, OWASP, NFR, DATA, API.
- Weaker: REUSE, CODE, ARCH, SEC (mostly because of reuse, gateway and registry items).

Five most important findings:
1. **Own infrastructure code where libraries exist (REUSE-01, 02, 03, 09).** The build has its own circuit breaker (`client/CircuitBreakers`) and retry loop (`HttpCaller.call`). It also has a hand-written query-string percent decoder (`web/QueryCheck.decode`), CIDR matching (`AddressGuard.inRange`), PEM key parsing (`AppConfig.key`) and a route table (`web/Routes`). The catalogue offers `simpl-http-client` for outgoing HTTPS and the shared libraries for participant calls. The build did not use them. Its stated reason, "not available in the build environment", is weak: `simpl-parent`, `simpl-api-iaa` and `simpl-spring-boot-starter` do resolve.
2. **Default credentials in code (MACH-07, OWT-A04).** `application.yaml` defaults the DB password to `offboarding-pw` and the owner and retention passwords to `offboarding_owner-pw` and `offboarding_retention-pw`. These are secrets with usable defaults in the image. Only the client secret defaults to empty.
3. **Dead dependencies and a thin REUSE.md (REUSE-07, REUSE-09).** `simpl-api-iaa`, `springdoc`, `mapstruct` and `spring-boot-starter-data-jpa` are on the classpath but unused. `springdoc` is even switched off in config. `REUSE.md` admits only the first one. It does not list Spring's own retry support as an option, and does not mention `springdoc`, `mapstruct` or JPA.
4. **Defaults and edges not fully secure (OWT-A02, OWA-API8).** The UI nginx sets no security headers (CSP, HSTS, X-Content-Type-Options) and sends `Access-Control-Allow-Origin: *` on `remoteEntry.js`. The UI chart `values.yaml` has `resources.limits`, but I did not confirm requests. The backend chart has `replicaCount: 1`, so no redundancy by default.
5. **Notification relay holds a DB transaction open on a blocking Kafka send (`Jobs.relay`).** This is `store.tx().execute(...)` around `kafka.send(rec).get(10s)` in a loop of up to 50 rows. Worst case that is a transaction of up to 500 s, with `FOR UPDATE SKIP LOCKED` held and `lockAtMostFor` at PT2M. The ShedLock lock can expire while the transaction is still running. This can cause duplicate sends, which consumers must tolerate (MSV-04 is only met on the producer side).

Good practice worth naming: the transactional outbox with SKIP LOCKED, ShedLock for jobs, an insert-only DB role with a SECURITY DEFINER purge function, and Spring Security's OAuth2 resource server and client for tokens (no own crypto). The correlation id is end to end. Container limits are set everywhere. The SSRF guard (suffix list, resolved address check, redirects off) is well thought out.

## 2. Verdicts

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | Met (partly in one spot) | Tokens: Nimbus decoder and Spring OAuth2 client (`SecurityConfig`, `AppConfig`). mTLS context built by JDK APIs. Own PEM key parsing (`AppConfig.key`) is small but hand-written. |
| REUSE-02 | SHOULD | Partly | Own percent decoder `QueryCheck.decode`, own Accept check beside Spring's `MediaType`, regex UUID check. JSON uses Jackson. |
| REUSE-03 | SHOULD | Partly | Postgres, Kafka, Keycloak, ShedLock reused. Own circuit breaker, retry and per-participant lock table next to ShedLock. |
| REUSE-04 | MUST | Partly | RFC 9457 problem details, OAuth2/OIDC, OpenAPI: met. Kafka message is not CloudEvents (API-65), a recorded deviation in `asyncapi.yaml` only. |
| REUSE-05 | SHOULD | Partly | Catalogue was read (`REUSE.md` has one row per entry). `http-client` and `participant-shared-code` skipped with a weak reason. |
| REUSE-06 | SHOULD | Met | Outbox, circuit breaker, retry, SSRF guard, four-eyes are named in docs. Patterns fit real problems. |
| REUSE-07 | MUST | Partly | `REUSE.md` exists and is mostly true, but incomplete (see section 3). |
| REUSE-09 | SHOULD | Partly | Starter's autoconfig excluded rather than adapted; `allowTrace` plus firewall `setUnsafeAllowAnyHttpMethod` bend the framework to reach the route table. A hand-rolled route table sits in front of MVC (`Routes`, `ApiGateFilter`). |

### MACH and MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | Met | Own image, chart, pipeline variables. |
| MACH-02 | MUST | Met | Neighbours called only over HTTP (`Neighbours`, `AgentChecker`). |
| MACH-03 | MUST | Met | `openapi/offboarding-v1.yaml` and `docs/asyncapi.yaml`. |
| MACH-06 | SHOULD | Met | State in Postgres, no sessions (`SessionCreationPolicy.STATELESS`). Token cache in memory only (`InMemoryOAuth2AuthorizedClientService`), acceptable. |
| MACH-07 | MUST | Partly | Config from env, but real-looking default passwords in `application.yaml` (finding 2). TLS key from mounted file: good. |
| MACH-09 | SHOULD | Met | Graceful shutdown (`server.shutdown: graceful`, 20 s, `terminationGracePeriodSeconds: 25`), probes, `ExitOnOutOfMemoryError`, non-root. |
| MSV-02 | MUST | Met | Own DB only. |
| MSV-04 | MUST | Partly | Relay sends `eventId` header and says "at least once". Consumer side lives elsewhere. Participant start is guarded by unique indexes. |
| MSV-06 | MUST | Met | Timeouts, retries 1 s and 2 s, deadline, per-agent breaker, 503 mapping (`HttpCaller`, `CircuitBreakers`, `ApiExceptionHandler`). Retries have no jitter. |
| MSV-09 | MUST | Met | `CorrelationFilter`, header forwarded in `HttpCaller.once`, Kafka header, job ids. |
| MSV-10 | SHOULD | Met | JSON logs, Prometheus on :8081, custom counters. |

### OWT, OWA, OWASP

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | Partly | Error bodies sanitised (`include-message: never`, problem writer). No actuator beyond health and prometheus, on a separate port. Allows TRACE to reach the app on purpose. UI nginx has no security headers. |
| OWT-A04 | MUST | Partly | Standard JDK TLS, no own crypto. Default secrets in config. Cleartext HTTP inside the test stack, DB TLS not configured. |
| OWT-A07 | MUST | Met | Signature, issuer, audience, zero-skew expiry (`SecurityConfig.jwtDecoder`). Auth failure rate limiting not seen, left to the gateway. |
| OWT-A08 | MUST | Met | Strict duplicate-key JSON, UTF-8 checks, no Java deserialisation; agent certs bound to credentials (`AgentChecker`). |
| OWT-A09 | MUST | Partly | `CallLog` logs refused calls and counts them. Only "suggested alerts" in `operations.md`, no alert rules shipped. |
| OWT-A10 | MUST | Met | Fail-closed security chain, store-down maps to 503, start entry before change, recovery job. |
| OWA-API8 | SHOULD | Partly | API side: TLS only and headers are the gateway's; UI nginx lacks headers; `ACAO *` on `remoteEntry.js`. |
| OWASP-01 | MUST | Partly | Covered per OWT rows above; A09 and A02 gaps. |
| OWASP-05 | MUST | Met | `docs/threat-model.md` (STRIDE per boundary). |
| OWASP-10 | MUST | Partly | Same as OWT-A09. |

### NFR

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | Partly | Bounded: pool 10, executor queue 1000 and max 128, body 16 KiB, `LIMIT 100` and `LIMIT :l`, `maxAgents` 20, container limits everywhere. Gaps: the breaker map is keyed by host and never evicted; credential paging allows 10 000 pages x 100 (`Neighbours:131`); `checkExecutor` is rejected-policy default. |
| NFR-06 | MUST | Met | Availability, RTO 4 h, RPO 24 h, backup and restore in `docs/operations.md`. Restore not shown as tested. |
| NFR-08 | SHOULD | Met | JSON logs with correlation id, trace id; Micrometer metrics; W3C trace context. Sampling 1.0 is high for production. |
| NFR-11 | SHOULD | Met | Image plus env/mounted files; chart. |
| NFR-12 | SHOULD | Met | Load statement in `operations.md`. |
| NFR-13 | MUST | Partly | Stack checks and fuzzing exist; no mutation tests; backend line coverage 33.6 % against an 80 % target (DEVIATIONS 1, 2). Targets without measurement should be listed as not measured. |

### CODE and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SOA-05 | SHOULD | Met | `NOT_POSSIBLE` outcomes and 503 contract. |
| CODE-06 | MUST | Partly | `OffboardingService.changes` is 93 lines, `ForcedRequestService.create` 47 lines. |
| CODE-09 | MUST | Met | No merged look-alikes seen. |
| CODE-11 | MUST | Partly | Services depend on concrete classes (`Neighbours`, `AgentChecker`, `Store`); no interfaces for the clients, so tests use a `StubServer`. |
| CODE-14, 15 | MUST | Met | English. |
| CODE-16, 17 | MUST | Met | Readable. Comments cite decision ids (D153, E107) that mean nothing outside the factory. |
| CODE-20, 24, 25, 30 | MUST / SHOULD | Met | Structured, levelled logs with context (`CallLog`). |
| CODE-21, 52 | SHOULD | Partly | JSON via log4j2 template; not shown to match the Simpl wrapper's format. |
| CODE-32 | SHOULD | Partly | `userId` (JWT subject) logged. Probably acceptable, but is personal data. |
| CODE-33, 34, 35, 36, 44 | MUST / SHOULD | Partly | One `ApiException` plus `ProblemType` enum, one handler: consistent. Not the shared Simpl exception hierarchy. |
| CODE-45 | SHOULD | Not applicable | Gateway not in a stack-only build (D124). |
| CODE-46 | SHOULD | Partly | Own breaker, agent calls only; Neighbours calls have retry but no breaker. |
| CODE-48 | SHOULD | Met | Spring DI via `@Bean`. |
| CODE-50 | SHOULD | Partly | stdout JSON, collection is the platform's job. |
| CODE-54, 55 | MUST / SHOULD | Met | Spotless, ESLint, Sonar config. |

### ARCH and SEC

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01, 02, 04, 05, 08, 09, 11, 13, 24, 25, 26 | mixed | Met | Own API, own data, HTTP only, standard stack. |
| ARCH-07 | MUST | Partly | Design allows replicas (ShedLock, DB locks) but chart has `replicaCount: 1`, no PDB. |
| ARCH-14 | SHOULD | Met | Resources configurable in the chart. |
| ARCH-17, 18, 19, 20 | MUST | Partly | Confidentiality and integrity are good (insert-only role, auth). Availability rests on one replica. Privacy: reasons and e-mail addresses stored, retention job exists. |
| ARCH-22, 23 | SHOULD | Not met / Partly | No registration in a service catalogue; `docs/` has a service description. |
| ARCH-27, 28 | SHOULD | Met | Outbox and Kafka for the notice; recovery job asynchronous. |
| ARCH-30, 31 | SHOULD | Met | Insert-only role, scoped scopes, token plus role plus guard. |
| ARCH-33, 34 | SHOULD | Met | Retries and per-agent breaker. |
| SEC-01 | MUST | Met | Threat model. |
| SEC-02 | MUST | Partly | Secure Development Guideline not mapped in any doc. |
| SEC-07 | SHOULD | Met | OIDC with Keycloak. |
| SEC-11 | SHOULD | Partly | JSON logs; ELK collection is the platform's. |
| SEC-12, 13 | SHOULD | Not applicable | No gateway in the build; service checks tokens and role itself. |
| SEC-15 | SHOULD | Partly | mTLS client is a JDK client, not the Simpl one (catalogue: `simpl-http-client`). |
| SEC-22, 23 | SHOULD | Partly | One role, `IATTR_M`. No admin account concept needed. |

### API, DATA, DDD, OPS, UX (sampled)

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | Met | `docs/glossary.md` has term, definition, model class. |
| DDD-14 | MUST | Partly | Translation sits in `Neighbours`; API uses its own language. No named ACL. |
| API-01, 02 | MUST / SHOULD | Partly | CDM in `docs/data-model.md`; schema objects redefined locally, not referencing the CDM. |
| API-03 | SHOULD | Met | OpenAPI hand-written and served from `/v1/openapi.yaml`. Two identical copies in the repo (`openapi/` and `src/main/resources/openapi/`). |
| API-10, 11, 28, 30, 50 to 60 | SHOULD | Met (sampled) | Plural collections, controller sub-resources (`confirmation`, `cancellation`), enums, `required: true`. |
| API-35 | SHOULD | Met | `Accept` sent in `Neighbours` and `AgentChecker`. |
| API-49 | SHOULD | Partly | `info.description` mixes business purpose with project history ("Step 2", "round 2 of the validation", decision ids). |
| API-62 | MUST | Met | `docs/asyncapi.yaml`. |
| API-79, 80 | SHOULD | Partly | Topic is plain `notifications`; no owner prefix or namespace prefix. |
| DATA-01 to 29 | mixed | Met (sampled) | CDM in Mermaid class diagram with business types; LDM and PDM present and checked against `001-schema.sql`. Not checked line by line. |
| OPS-01 | SHOULD | Met | No OVH services. |
| OPS-02, 03 | SHOULD | Met | Synthetic data in the stack. |
| OPS-17, 29, 37 | SHOULD / MUST | Not verified | Not visible in the build (`pipeline.variables.sh` only). |
| UX-01 | MUST | Partly | Angular with eUI as the technology stack fixes; UX guidelines not mapped. |

## 3. Disagreements with the build's own documents

- **`REUSE.md` is not complete.** It lists `simpl-api-iaa` as declared but unused, but is silent on `springdoc` (disabled in config, still in `pom.xml`), `mapstruct`, `spring-boot-starter-data-jpa` (mentioned only in DEVIATIONS 4), and `lombok`. It also omits the own query decoder, PEM parser and CIDR matcher.
- **"Not available in the build environment" for `simpl-http-client` and `participant-common` (REUSE.md) is unproven.** The other Simpl artifacts in the same `pom.xml` resolve. I rate REUSE-05 partly met, not met-with-reason.
- **DEVIATIONS 3 ("the technology stack has no resilience library") is true but beside the point.** REUSE-03 and the catalogue name circuit breakers and retries as patterns to reuse, and Spring Framework ships core retry support. Own code is defensible only if that is argued; it is not.
- **DEVIATIONS.md misses the API-65 CloudEvents deviation.** It is recorded in `asyncapi.yaml` only. It also misses the `info.servers` deviation from API-24 (stated in OpenAPI), and the `ACAO *` header on the UI.
- **QUALITY.md says "Known minor issues" with two items and no mention of the relay transaction.** The blocking Kafka send inside a DB transaction is not recorded.
- **Backend line coverage of 33.6 % is reported honestly** in both documents. I agree with that. NFR-13 as a MUST is partly met, not met.
- **No rule that the build reports as met do I find not met outright.** The nearest is ARCH-07 (MUST): a single-replica default is hard to call "no single point of failure".
- The other way round: the build gives MACH-06 and ARCH-14 no caveat and I rate both met. I rate CODE-11 and CODE-34 to 36 partly where the build may report met (not stated in its documents).

## 4. Findings for the next run

1. **State reuse as a test, not a reason.** Require that "not available in the build environment" be shown by a failed resolution (command and output), because the same repo resolved other Simpl artifacts.
2. **Add a library-first list per concern** (retry and breaker, URL and query parsing, CIDR, PEM, rate limiting) to the reuse catalogue, so own code needs a named reason.
3. **Ban credential defaults in `application.yaml`.** Rule: any key containing `password`, `secret` or `key` has an empty default and a startup check.
4. **Dependency hygiene check at step 70:** every `pom.xml` dependency must be used or removed. Ask `REUSE.md` to list unused ones.
5. **Define a "long method" threshold** (for example 40 lines) so CODE-06 can be checked mechanically.
6. **Pattern brief for scheduled outbox relays:** never hold a DB transaction across a network call. Send, then mark, with the lock held by ShedLock or a lease.
7. **Edge defaults for the UI image:** require a header block (CSP, X-Content-Type-Options, HSTS) in the nginx config, and ban `ACAO *` unless the decision names why.
8. **Default `replicaCount` of 2 and a PodDisruptionBudget** where the service is stateless, to satisfy ARCH-07.
9. **Keep process history out of `info.description`** (API-49). Put history in a changelog.
10. **DEVIATIONS.md must list every deviation recorded elsewhere** (asyncapi, OpenAPI), as a checked cross-reference.
11. **Registry rules ARCH-22 and ARCH-23, plus API-79 and API-80,** need a decision about whether they apply to a stack-only build, so they are not left open.
