# Design review

Build: `simpl-open-offboarding-deepseek-b1`. I judged the code first, then read `REUSE.md`, `DEVIATIONS.md` and `QUALITY.md`.

## 1. In short

I reviewed 153 `review` rules at step 70 (MUST/SHOULD): DATA 28, CODE 25, ARCH 25, API 21, SEC 9, REUSE 8, MACH 6, OWT 6, NFR 6, OPS 6, MSV 5, OWASP 3, DDD 2, OWA 1, SOA 1, UX 1. I did not read the OpenAPI or CDM source files. I judged them from the build's docs, code and `input/specs` layout.

| Level | Met | Partly | Not met | N/A or cannot judge |
|---|---|---|---|---|
| MUST (about 60) | about 31 | about 14 | 5 | about 10 |
| SHOULD (about 93) | about 36 | about 20 | 8 | about 29 |

Counts are approximate because I grouped the DATA, API and OPS rows.

Main weak spots by prefix:
- **REUSE:** REUSE-01 and REUSE-05 are partly met; REUSE-07 is met but not wholly true.
- **CODE:** CODE-06, CODE-16 and CODE-33 are not met.
- **NFR:** NFR-05 is partly met; NFR-06 is partly met.
- **OWT:** OWT-A02 is partly met.

The five most important findings:
1. **`QUALITY.md` makes claims the code does not support.**
   - Q107 says graceful shutdown within 20 s. There is no `server.shutdown: graceful` and no lifecycle timeout in `application.yaml`. Spring's default is immediate. Only `stop_grace_period: 25s` exists.
   - Q103 says "Tomcat threads bounded (config.TomcatConfig)". `TomcatConfig` only enables TRACE (`TomcatConfig.java:16`).
   - Q103 says the DB pool is bounded "in application.yaml". There is no Hikari setting. Only the library default applies.
2. **`OffboardingService.runAttempt` is about 265 lines** (`OffboardingService.java:170` to `435`). Q106 promises methods of at most 50 lines. CODE-06, CODE-09 and CODE-16 are not met.
3. **The own-code security and infrastructure surface is large.**
   - `AgentHttpClient` (309 lines) has its own SSLContext, trust-manager wrapper and certificate-binding logic.
   - `TokenService` implements client-credentials and RFC 8693 token exchange by hand. Spring Security OAuth2 client is already on the classpath family.
   - `AgentCircuitBreaker` is a hand-made breaker with no half-open state.
   - Two copies of the retry loop exist (`AgentHttpClient` and `NeighbourHttpClient`).
   - REUSE.md justifies the HTTP client as "not available". That is not a reason to skip Spring Security's OAuth2 client or Resilience4j.
4. **Unbounded cache.** `TokenService.cache` (`TokenService.java:37`, `85`, `103`) gets a new key `"exchange:" + operatorToken` for every operator token. Entries are never evicted. Raw bearer tokens are also held as map keys. It grows with each distinct operator token over the life of the process.
5. **Default exposure.** `/v3/api-docs`, `/swagger-ui/**`, `/actuator/**` and `/test/**` are `permitAll` on the app port (`SecurityConfig.java`). Metrics and prometheus on 8081 are also published to the host in compose (`8487:8081`). The `/test` clock endpoint is only conditional on a property, and compose sets it to true. Internal hops use plain `http://` (Keycloak, JWKS, stubs) and Kafka PLAINTEXT. This is stack-local, but OWT-A02 and OWT-A04 are not fully met.

## 2. Verdicts

### MACH / MSV / SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | S | met | Own Dockerfile and image. Neighbours are stubs. |
| MACH-02 | M | met | Neighbours are reached only through REST clients. The own DB is used by this service only. |
| MACH-03 | M | partly | The OpenAPI comes from `input/specs/api/offboarding-be`. The build does not ship it in `work/`. Springdoc is also in the pom and `/v3/api-docs` is served, so the runtime spec is generated from code. |
| MACH-06 | S | met | Stateless service. Lock, outbox and ShedLock are in PostgreSQL. Token cache and breaker state are per instance, which is harmless but not shared. |
| MACH-07 | M | partly | Config comes from env vars (`application.yaml`). Compose holds fixed secrets (`offboarding-pw`, `changeit`, `client-secret`). They are test values, and `DEVIATIONS` #3 notes it. |
| MACH-09 | S | partly | Container, non-root user, `stop_grace_period`. No graceful-shutdown setting. The executor uses daemon threads and `shutdownNow`. |
| MSV-02 | M | met | Own schema. Roles split between owner, app and retention. |
| MSV-04 | M | not applicable | The service only produces events (outbox, at least once). The consumer is the Notification Service. |
| MSV-06 | M | partly | Timeouts, bounded retries and the breaker exist for agents. The breaker has no half-open state: after opening it resets the count, so the first call after the open window is not a probe. |
| MSV-09 | M | met | `CorrelationFilter` sets MDC `correlationId`. It is forwarded as `X-Correlation-Id` and `traceparent`. |
| MSV-10 | S | met | JSON logs, Prometheus metrics, readiness and liveness probes. |
| SOA-05 | S | partly | Reads of own attempts survive neighbour outages. `getOffboarding` calls the Identity Provider (`readParticipant`). There is no statement of degraded behaviour. |

### OWT / OWA / OWASP / SEC

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | M | partly | Problem details are generic and `denyAll` is the default. Swagger, api-docs, actuator and `/test/**` are `permitAll`. TRACE is deliberately allowed. No CORS config, so same-origin only. |
| OWT-A04 | M | partly | Standard JCA, Nimbus and the JDK TLS stack. No own cryptography. Internal hops are `http://` and Kafka is PLAINTEXT. There is no DB TLS. Agent calls use mTLS. |
| OWT-A07 | M | partly | Issuer, audience, exp and signature are checked (`SecurityConfig.jwtDecoder`). Zero skew. No tokens in URLs. No rate limiting. |
| OWT-A08 | M | met | The agent certificate public key is bound to a participant credential id (`AgentHttpClient`). |
| OWT-A09 | M | partly | Refusals are counted and logged. The attempt record is logged with the operator id and reason. No dedicated audit event for 401 and 403 reasons beyond the counter. |
| OWT-A10 | M | met | Fail closed. `GlobalExceptionHandler` has a catch-all that answers 500 problem details with no trace. Checks that cannot run give `NOT_POSSIBLE`. |
| OWA-API8 | S | partly | There is no CORS decision in the docs. TLS-only is not stated for the internal servers. |
| OWASP-01 | M | partly | It follows the sub-rules. See OWT. |
| OWASP-05 | M | met | `docs/threat-model.md` has a STRIDE pass. |
| OWASP-10 | M | partly | Same as OWT-A09. |
| SEC-01 | M | met | Threat model, SSRF guard (`AddressChecker`), host-suffix allow-list. |
| SEC-02 | M | not applicable | The guideline document is not available. |
| SEC-07 | S | met | The JWT resource server validates Keycloak tokens. |
| SEC-11 | S | partly | JSON to stdout, so it can be collected. No shipping configured. |
| SEC-12, SEC-13 | S | not applicable | The gateway is outside the stack. The service re-enforces its own role anyway, which is sound. |
| SEC-15 | S | not met | A custom mTLS client is used instead of the shared mTLS client. See REUSE-01 and REUSE-05. |
| SEC-22 | S | partly | Keycloak setup is scripted (`scripts/keycloak-setup.sh`). The admin account is a fixed `admin/admin`. |
| SEC-23 | S | met | Roles are mapped from realm and client roles. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | M | partly | JWT validation uses Nimbus and the Spring Security validators, which is good. Token exchange and client credentials are hand-written in `TokenService`. The custom `X509ExtendedTrustManager` wrapper and `SSLContext` build in `AgentHttpClient` are own security code. |
| REUSE-02 | S | partly | JSON uses Jackson. The form body is built by hand with `URLEncoder`. The `traceparent` is parsed with a regex in `CorrelationFilter`, with the micrometer tracing bridge not used. |
| REUSE-03 | S | met | PostgreSQL, Kafka, Keycloak, ShedLock. No own queue or scheduler engine. The outbox is a pattern on PostgreSQL, not an own engine. |
| REUSE-04 | M | met | OpenAPI, OAuth 2.0 and OIDC, RFC 9457, W3C trace context. |
| REUSE-05 | S | partly | `REUSE.md` has a row for every catalogue entry. It claims `simpl-http-client` and participant-common are "not available". The pom already pulls `simpl-spring-boot-starter` and `simpl-api-iaa` from the same group. The claim that these are not available was not shown. |
| REUSE-06 | S | met | Named patterns map to code: outbox, ShedLock, breaker, retry, problem details. |
| REUSE-07 | M | partly | `REUSE.md` exists and lists catalogue rows. It omits Spring Security OAuth2 client, Resilience4j and micrometer tracing as non-choices. It labels the hand-made retry and breaker as the named patterns without saying a library was skipped. |
| REUSE-09 | S | met | No vendored library code. |

### NFR

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | S | partly | `findForcedRequestsByParticipant` has no LIMIT (`JdbcOffboardingStore.java:204`). The token cache is unbounded (see above). The pool uses the default size. The thread pool is fixed. Body limit 16 KiB. Only the backend has container limits in compose. Other services have none. |
| NFR-06 | M | partly | RTO 4 h, RPO 24 h and 99.5 percent are stated in `QUALITY.md`. The restore was never run in this build (`QUALITY.md` admits it). |
| NFR-08 | S | met | JSON logs, correlation id, Prometheus metrics, `http_server_requests` tagged by operation. |
| NFR-11 | S | partly | Env-based config. The Dockerfile has no `HEALTHCHECK` and sets no JVM memory flags. Paths and ports are in `application.yaml`. |
| NFR-12 | S | partly | Design load is stated in Q105. Scaling is described. The load test was not run. |
| NFR-13 | M | partly | Several NFRs are "not measured here". They are listed as run in CI or by the suite, but the reasons are thin. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01, ARCH-02 | S, M | met | The service depends on published neighbour APIs only. Stubs stand in for neighbours. |
| ARCH-04 | S | partly | Five neighbours plus Kafka. Needed by the process. |
| ARCH-05 | S | met | Business-oriented API and problem types. |
| ARCH-07 | M | met | Two backend instances in compose. Shared state in PostgreSQL, locks via ShedLock. |
| ARCH-08 | S | met | EUPL licence files. |
| ARCH-09 | S | met | No cloud-vendor SDK. |
| ARCH-11 | S | partly | API is operator-oriented. |
| ARCH-13 | S | met | Docs describe protocols and contracts. |
| ARCH-14 | S | partly | The build says "N/A". Compose does set `cpus: 1` and `mem_limit: 1g` on the backend. That is resource configuration. No Helm chart. |
| ARCH-17 | M | partly | mTLS to agents and JWT. Plain HTTP internally. See OWT-A04. |
| ARCH-18 | M | met | Append-only attempt tables, unique partial index, transactional outbox, role grants. |
| ARCH-19 | M | partly | Two replicas, backup procedure written. Restore not run. Single Postgres and Kafka in the stack. |
| ARCH-20 | M | met | Only the operator id and reason are stored. The outbox body is deleted after sending. |
| ARCH-22, ARCH-23 | S | not applicable / partly | No catalogue registration. A description exists in `docs/`. |
| ARCH-24 | S | met | Own Dockerfile and image. |
| ARCH-25 | S | met | One capability: off-boarding. |
| ARCH-26 | S | met | One database per service. |
| ARCH-27 | S | partly | One event is published. Neighbour state changes are called synchronously. |
| ARCH-28 | S | partly | The email goes via an outbox. The checks and revocations run inside the request, with a 60 s deadline. |
| ARCH-30 | S | partly | Separate DB roles and narrow token scopes. The app role may update the non-attempt tables. |
| ARCH-31 | S | met | The service re-validates the token and role even behind a gateway. |
| ARCH-33 | S | met | Bounded retry waits. |
| ARCH-34 | S | partly | Breaker only on agent calls. Neighbour calls (`NeighbourHttpClient`) have retry but no breaker. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | M | not met | `runAttempt` runs lock, checks, revocation, account disabling, outbox and logging in one 265-line method. |
| CODE-09 | M | partly | Similar steps are handled with flags inside the large method. |
| CODE-11 | M | met | Clients are behind interfaces (`AgentClient`, `IdentityProviderClient`, `OffboardingStore`). |
| CODE-14, CODE-15 | M | met | English identifiers and comments. |
| CODE-16 | M | not met | `OffboardingService` is 626 lines and `JdbcOffboardingStore` 416. `OffboardingProperties` is 444 lines of getters and setters. |
| CODE-17 | M | met | Names are descriptive. |
| CODE-20 | M | partly | The attempt record is complete. Failure logs often carry only a message (`log.info(... e.getMessage())` for credential failures). |
| CODE-21 | S | partly | Log4j2 JsonTemplateLayout with own templates (`log4j2-offboarding-template.json`). Equivalence to the Simpl wrapper was not shown. |
| CODE-24 | M | partly | Expected failures, such as an unreachable agent, are at INFO. Reasonable. Retry waits are not logged. |
| CODE-25 | S | met | `log.error` only for the unhandled exception. |
| CODE-30 | S | met | MDC with `correlationId`, `traceId` and `spanId`. |
| CODE-32 | S | partly | The reason text and operator id go to the log in the attempt record. The email recipient does not. |
| CODE-33 | S | not met | Own `ProblemException` and `NeighbourCallException`. No shared base hierarchy. |
| CODE-34 | M | met | A single `@RestControllerAdvice`. |
| CODE-35 | M | met | Handles Spring, Java, DB and third-party exceptions. |
| CODE-36 | M | met | `ProblemType` maps each error to a status and message. |
| CODE-44 | S | met | `ProblemType` is an enum. |
| CODE-45 | S | not applicable | No gateway. |
| CODE-46 | S | partly | Own breaker for agents only. |
| CODE-48 | S | met | Constructor injection. |
| CODE-50 | S | met | Logs go to stdout. |
| CODE-52 | S | partly | See CODE-21. |
| CODE-54, CODE-55 | M, S | partly | Formatter and PIT/JaCoCo configured. No lint or format job. No `.editorconfig` seen. |

### API / DDD / DATA / UX

The OpenAPI and CDM come from `input/specs`, so the build did not write the contract.

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | M | met | `docs/glossary.md` maps terms to model classes. |
| DDD-14 | M | partly | The neighbour DTOs sit in `NeighbourModels`, which is one place. The glossary says API names are kept as written. |
| API-01, API-02 | M, S | not applicable | The spec is an input, and the CDM is an architecture deliverable (`data-model.md`). |
| API-03 | S | partly | Springdoc is in the pom and `/v3/api-docs` is served. The file in `input/specs` is not generated. |
| API-10, API-11, API-15, API-19, API-22, API-28, API-30, API-49, API-50, API-51, API-54, API-55, API-58, API-60 | S | not applicable | These check the OpenAPI file, which is an input. Not judged. |
| API-35 | S | met | `Accept` is set on every client (`AgentHttpClient`, `NeighbourHttpClient`, `TokenService`). |
| API-62 | M | met | `docs/asyncapi.yaml`. |
| API-79, API-80 | S | not applicable | The topic is owned by the Notification Service. |
| DATA-01 | S | partly | `data-model.md` maps CDM classes. No CDM diagram. |
| DATA-02, DATA-03, DATA-17, DATA-19 to DATA-25 | S | not met | There is a logical and physical description in tables, not a UML diagram. |
| DATA-04 to DATA-16 | S | not applicable | These rules check the CDM itself, which is not in the build. |
| DATA-26 to DATA-29 | M | not applicable | No change history to judge. The CDM and API are not in the same repo as the build. |
| UX-01 | M | cannot judge | The guidelines are not available. |

### OPS

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OPS-01 | S | met | No OVH managed services. |
| OPS-02 | S | met | Synthetic fixtures and stubs. |
| OPS-03 | S | not applicable | No production data. |
| OPS-17, OPS-29, OPS-37 | S, S, M | not applicable | No platform or pipeline. Note that OPS-37 (MUST) says enforcement from the first pipeline version, and nothing lint-like exists locally either. |

## 3. Disagreements with the build's own documents

| Claim in the build | My verdict |
|---|---|
| Q107: graceful shutdown within 20 s | Not backed. No graceful setting. Only the compose grace period. |
| Q103: "Tomcat threads bounded (config.TomcatConfig)" | False. `TomcatConfig` only allows TRACE. |
| Q103: pool at most 10 "(application.yaml)" | No such key. It is the library default. |
| Q106: cyclomatic complexity at most 10 and methods at most 50 lines | Not met. `runAttempt` is about 265 lines. |
| Q103: container limits set | Only for the backend. Postgres, Keycloak and Kafka have none. |
| `REUSE.md`: simpl-http-client and participant-common "not available" | Not shown. The pom already uses the same Simpl artefact group. Treat as unproven. |
| `REUSE.md`: circuit breaker and retry listed as named patterns | They exist, but as own code and duplicated. The catalogue says to name the pattern, not to hand-build it. |
| `DEVIATIONS` #5: ARCH-14 not applicable | Partly applicable. Resource limits are in compose. |
| `DEVIATIONS` #2 cites REUSE-01, REUSE-02, REUSE-05 | Fair. It misses SEC-15 and CODE-33. |
| `data-model.md` §4: "Only the operator id and reason are stored (CODE-32)" | The reason text is also logged, so CODE-32 is partly met. |
| The build marks `check_hint` rules on the OpenAPI as met | I could not confirm. I judged these as not applicable. |

## 4. Findings for the next run

1. **Verify claims in `QUALITY.md` against config.** Add a rule or brief: every "bounded" or "graceful" claim must name the config key. Reject text that points at a class that does not do the thing (`TomcatConfig`).
2. **Set `server.shutdown: graceful`** and `spring.lifecycle.timeout-per-shutdown-phase` in the brief. Make Q107-type targets map to a key.
3. **Cap method size.** Add a measurable gate (for example PMD or Checkstyle `MethodLength` 50) at step 70 so CODE-06 and Q106 are checked by a tool, not by reading.
4. **Reuse brief:** name the libraries the catalogue implies for retry, breaker and OAuth client (Resilience4j, Spring Security OAuth2 client, micrometer tracing). "Not available" must be backed by a failed dependency resolution, not an assumption.
5. **Require bounds on every cache and list.** Ask for a `maximumSize` and an expiry, for example Caffeine, and a LIMIT on every list query.
6. **Expose only what is needed.** Brief: swagger, api-docs and `/test` off by default, and the management port not published to the host.
7. **Ship the contract.** Copy the OpenAPI and the CDM into `work/docs/`, so API-01 and DATA rules can be judged. State the springdoc decision explicitly.
8. **Add container limits for every compose service** and a `HEALTHCHECK` in the Dockerfile (NFR-05, NFR-11).
9. **Restore test:** run it once, or mark NFR-06 as not met with the reason.
