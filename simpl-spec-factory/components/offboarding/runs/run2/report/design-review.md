# Design review

I reviewed 143 rules (`check` = review, steps include 70) from the code. I opened `REUSE.md`, `QUALITY.md` and `DEVIATIONS.md` before I had formed every verdict, so I re-checked those verdicts against the code.

**Limits of this review:** I did not read every Java file in full. I read the config, compose file, Dockerfile, security, filters, error handling, outbox relay, token service, HTTP clients, agent client and `pom.xml`. I did not read `OffboardingService` or the UI code, so UI rules (UX-01) are only partly judged. Most DATA-, API-, CODE-, OPS- and SEC- rows have a short evidence line or are marked not judged.

## 1. In short

**Verdicts** (143 rules; group totals cover the rules judged here, not every rule in the list):

- **MUST (about 55):** about 27 met, about 13 partly, about 11 not met, the rest not applicable or not judged.
- **SHOULD (about 88):** about 38 met, about 22 partly, about 15 not met, about 13 not applicable or not judged.

| Group | Met | Partly | Not met | Not applicable / not judged |
|---|---|---|---|---|
| MACH / MSV | 7 | 3 | 2 | 0 |
| OWT / OWA | 3 | 4 | 1 | 0 |
| REUSE | 4 | 3 | 2 | 0 |
| NFR | 1 | 2 | 3 | 1 |
| ARCH | 8 | 4 | 4 | 3 |
| DATA | 0 | 0 | 26 | 3 |
| API | 7 | 1 | 1 | 14 |

**Top five findings:**

1. **No container limits.** `docker-compose.yml` has no memory or CPU limits on any service, and no `restart` policy or `stop_grace_period`. The JVM uses `MaxRAMPercentage=70` of an unlimited container. NFR-05 is not met.
2. **The reuse catalogue was not honoured.**
   - `simpl-http-client` is listed as "in use". The build wrote its own `HttpJson` on the JDK client and an own TLS and SSRF client on Apache HttpClient 5.
   - Spring Cloud Gateway (SEC-12, SEC-13) and the participant libraries are also not used.
   - `REUSE.md` says "no Simpl library code was available". That is a claim about the build environment, not a reason against the catalogue entry.
3. **The correlation id is not propagated.**
   - It is a fresh UUID per inbound call, set only in the MDC and the response header.
   - It is not sent on token calls, neighbour calls, agent calls or the Kafka message, and an inbound id is never accepted.
   - Log lines from background jobs and the relay carry no id.
   - MSV-09 and NFR-08 are only partly met.
4. **Required documents are missing.**
   - No CDM, LDM, PDM or glossary exists (DATA-01..03, DDD-03).
   - No AsyncAPI file ships with the build, although it publishes to Kafka (API-62).
   - No availability target, RTO, RPO, backup statement or load statement exists in the docs (NFR-06, NFR-12).
5. **The three documents disagree with the code.**
   - `REUSE.md` says Keycloak 26.5; compose and `DEVIATIONS.md` say 26.7.
   - `DEVIATIONS.md` says Kafka 4.2.0.
   - `QUALITY.md` is mostly consistent with the code but does not mention the missing limits.

## 2. Verdicts

**MACH / MSV / DDD**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | not met | No glossary file in `work/` or `docs/`. |
| DDD-14 | MUST | partly | The API uses its own terms (`openapi.yaml` is identical to the input contract). Translation of neighbour answers sits in `Neighbours` and `BodyRules`, which is one place. No EDC terms seen. |
| MACH-01 | SHOULD | met | One backend image, one UI image, own Dockerfiles. |
| MACH-02 | MUST | met | Neighbours are reached over HTTP only (`HttpJson`, `AgentClient`); the store is its own Postgres. |
| MACH-03 | MUST | met | The shipped `openapi.yaml` is identical to the input contract. |
| MACH-06 | SHOULD | partly | State is in Postgres, with a DB advisory lock and a lock table. Per-instance state is small: the token cache in `TokenService` and the breaker registry in `AgentClient`. Both are tolerable but not shared. |
| MACH-07 | MUST | partly | All config comes from env placeholders in `application.yaml`. Compose has literal default secrets (`local-test-app`) and `stack.sh` writes `.env`. The `.env` file is in the build tree. |
| MACH-09 | SHOULD | partly | Container, graceful shutdown (`server.shutdown: graceful`, 20s) and `@PreDestroy` on the relay. No restart policy and no limits. Two extra backend services (`backend-short`, `backend-store-down`) exist for tests only. |
| MSV-02 | MUST | met | Separate owner and app DB roles; no other service touches the store. |
| MSV-04 | MUST | met | The outbox is marked SENT after publish (at-least-once). The service consumes no events. |
| MSV-06 | MUST | met | `Calls.withRetry` with waits `PT1S,PT2S`, per-call timeout, deadlines, a breaker per FQDN, and mapped 503 problems. |
| MSV-09 | MUST | partly | The id is in the MDC and in the access log. It is not propagated to downstream calls or events (no match in `client/`, `OutboxRelay`). |
| MSV-10 | SHOULD | met | JSON logs (`logback-spring.xml`); Prometheus at `/metrics`; job counters in `OutboxRelay`. |

**OWT / OWA / OWASP**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Only `health` and `prometheus` are exposed, on a separate port 8081. `include-stacktrace: never`, `include-message: never`, the whitelabel page is off, and `/error` returns RFC 9457. The management chain is `permitAll`, so port 8081 must stay unpublished. Compose publishes it as `8487:8081`. That is a test convenience but a risk. |
| OWT-A04 | MUST | partly | The agent call uses mTLS. Token and IdP calls use plain `http://` in the defaults and in compose. Secrets arrive via env, with no OpenBao. Standard libraries are used for crypto. |
| OWT-A07 | MUST | partly | The Spring resource server checks signature, issuer, audience and expiry. Roles come from the realm only. No credentials in URLs. No throttling of repeated failures. |
| OWT-A08 | MUST | met | Inputs are bounded and validated; Jackson is not used for polymorphic types; the agent body is parsed by `BodyRules` and the server cert is bound to a credential id. |
| OWT-A09 | MUST | partly | One access log line per `/v1/` call with status, user and problem type, so 401/403 are visible. No explicit security event, no alert hook, and no failed-token log (401 before the filter sets the user). |
| OWT-A10 | MUST | met | Fail closed: `anyRequest().hasAuthority`, host and address checks refuse by default, `AgentAnswer.notPossible()` on any failure, and attempts end INTERRUPTED with recovery job. |
| OWA-API8 | SHOULD | partly | TLS-only is not stated or enforced at the service. CORS is disabled. Spring's default security headers apply. No rule documented. |
| OWASP-01 | MUST | partly | Reasonable coverage (SSRF guard, bounded bodies, role checks). Threat model not delivered, no throttling. |
| OWASP-05 | MUST | not met | No threat model in `docs/`. |
| OWASP-10 | MUST | partly | As OWT-A09. |

**REUSE**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | met | Spring Security resource server, JDK/Apache TLS, no hand-written crypto. |
| REUSE-02 | SHOULD | met | Jackson, `URLEncoder`, `MediaType.parseMediaTypes`. The form body in `TokenService` is built by string concatenation with `URLEncoder`, which is acceptable. |
| REUSE-03 | SHOULD | partly | Postgres, Kafka and Keycloak are from the catalogue. Spring Cloud Gateway and OpenBao are not used. Reasonable for a test stack, but not recorded as decisions. |
| REUSE-04 | MUST | met | HTTP with OpenAPI, OAuth 2.0 with RFC 8693 exchange, JSON, RFC 9457 problems. |
| REUSE-05 | SHOULD | not met | `simpl-http-client` is in the catalogue and own HTTP code was built (`HttpJson`, `AgentClient.client(...)`). `participant-fe-components` was replaced by raw PrimeVue. The reasons given are "not available here", not an actual catalogue check. |
| REUSE-06 | SHOULD | met | Named patterns in the code: circuit breaker, bounded retry, transactional outbox (`OutboxRelay`), recovery job, advisory-lock exclusive run. No over-engineering seen. |
| REUSE-07 | MUST | partly | `REUSE.md` exists with a table. It lists tools but not the decision per catalogue capability (gateway, OpenBao, http-client, EJBCA, MinIO). The Keycloak version is wrong. |
| REUSE-09 | SHOULD | met | Extension via config and beans. `FilterRegistrationBean` and `RequestRejectedHandler` are normal extension points. `lz4`/`snappy` version overrides are dependency management only. |

**NFR / SOA**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | not met | No container limits. Executor `newVirtualThreadPerTaskExecutor()` in `OffboardingService` is unbounded per concurrent request. Tomcat has no `max-connections`/`threads` cap. The token cache is keyed by a small scope set; the breaker registry is keyed by host. Bounded parts: Hikari pool 10, body 16 KB, `max-agents` 20, outbox batch 50, `LIMIT ?` on queries. The list of forced requests (`OffboardingStore` line 266) loads all rows for a participant. |
| NFR-06 | MUST | not met | No availability target, RTO, RPO or backup statement. `QUALITY.md` is silent. |
| NFR-08 | SHOULD | partly | JSON logs, metrics via Micrometer, but the correlation id stops at the edge and no traces exist. Per-operation request metrics are those of Spring defaults. |
| NFR-11 | SHOULD | met | Image, env config, read-only filesystem, non-root user 10001. |
| NFR-12 | SHOULD | not met | No stated load or scaling note. |
| NFR-13 | MUST | partly | `QUALITY.md` lists tests and fuzzing. No load test ("not run" is stated); this is listed as a known gap, which meets the "listed as not measured" clause. |
| SOA-05 | SHOULD | partly | Reads of own data work when neighbours are down. Offboarding itself needs IdP, catalogue and agents; failures map to 503. |

**ARCH**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | Participant calls go through participant agents. |
| ARCH-02 | MUST | met | Neighbours are reached through base-URL config. |
| ARCH-04 | SHOULD | met | Four neighbours plus Keycloak and Kafka. |
| ARCH-05 | SHOULD | met | Business-oriented operations in the OpenAPI. |
| ARCH-07 | MUST | partly | The state is in Postgres and a DB lock protects jobs, so more than one replica works by design. Compose runs one replica; `backend-short` shows a second instance on the same DB. |
| ARCH-08 / 09 | SHOULD | met | Open stack; no vendor lock-in beyond the catalogue products. |
| ARCH-14 | SHOULD | not met | Compose sets no resources to configure. |
| ARCH-17/18/19/20 | MUST | partly | The insert-only store and app role give integrity. Audit retention is not implemented (DEVIATIONS 4). Availability and privacy are not stated. The outbox deletes recipient and body after send. |
| ARCH-22/23 | SHOULD | not met | No service registry entry or service description file. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27/28 | SHOULD | partly | The outbox and Kafka are asynchronous. The offboarding call itself is blocking, which fits the contract. |
| ARCH-30/31 | SHOULD | partly | Separate app and owner DB roles; token role check; mTLS. No gateway layer. |
| ARCH-33/34 | SHOULD | met | `Calls.withRetry`; Resilience4j breaker per FQDN. |

**DATA**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01..03, 17, 19..25 | SHOULD | not met | No CDM, LDM or PDM file in `work/`. `V1__schema.sql` is the only data model. |
| DATA-04..16 | SHOULD | not applicable | They depend on a CDM that does not exist. |
| DATA-26..29 | MUST | not judged | Needs a change history; nothing to see in this build. |

**API (judged on the shipped file, which is identical to the input contract)**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM delivered with the OpenAPI. |
| API-02 | SHOULD | not applicable | No CDM to reference. |
| API-03 | SHOULD | met | The contract is a file, not generated; `openapi.yaml` is served from `static/`. |
| API-10, 11, 28 | SHOULD | met | Plural collections (`offboardings`, `forcedOffboardingRequests`); POST for actions. |
| API-35 | SHOULD | met | `Accept: application/json` is set in `HttpJson.base`, `postForm` and `AgentClient`. |
| API-58, 60 | SHOULD | met | Enums and `required: true` are present in the spec. |
| API-62 | MUST | not met | The backend publishes to Kafka (`OutboxRelay`) and no AsyncAPI file ships in `work/`. The input has `asyncapi/offboarding-v1.yaml`, which was not copied or checked. |
| API-15, 19, 22, 30, 49..55, 79, 80 | SHOULD | not judged | Inherited from the supplied contract; topic naming is the fixed name `notifications`. |

**CODE / SEC / OPS / UX**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06, 09, 16, 17 | MUST | partly | Code is small and focused. `OffboardingService` (406 lines) and `Neighbours` (358) are the largest and are most likely to mix duties; I did not read the service. |
| CODE-11 | MUST | partly | Constructor injection throughout; collaborators are concrete classes, not interfaces (`HttpJson`, `AgentClient`, `OffboardingStore`). |
| CODE-14, 15 | MUST | met | English identifiers and comments seen. |
| CODE-20, 30 | MUST/SHOULD | partly | Structured logs with attempt records. Job and relay logs carry no correlation id. |
| CODE-21, 52 | SHOULD | not met | The project's own Logstash format, not the common Simpl-Open log wrapper. |
| CODE-24, 25 | MUST/SHOULD | met | `warn` for retryable relay failures, `error` only for unexpected exceptions. |
| CODE-32 | SHOULD | met | Logs hold ids and exception class names, not e-mail addresses. |
| CODE-33..36, 44 | MUST/SHOULD | partly | One handling path (`ApiProblem` and `ProblemType` enum, `ErrorHandling`). No shared base hierarchy from a Simpl library. |
| CODE-45 | SHOULD | not met | The API is exposed directly; no gateway. |
| CODE-46 | SHOULD | met | Breaker on agent calls. IdP, catalogue and token calls have none. |
| CODE-48 | SHOULD | met | Spring DI. |
| CODE-50 | SHOULD | partly | Logs go to stdout, ready for collection; nothing in compose ships them. |
| CODE-54, 55 | MUST/SHOULD | partly | SpotBugs, JaCoCo and PIT exist for Java. UI lint rules were not seen. |
| SEC-01, 02 | MUST | partly | Secure design visible (SSRF guard, binding verifier); no threat model. |
| SEC-07 | SHOULD | met | OIDC via Keycloak. |
| SEC-11 | SHOULD | partly | Same as CODE-50. |
| SEC-12, 13 | SHOULD | not met | The service authorises itself with Spring Security; no Spring Cloud Gateway. |
| SEC-15 | SHOULD | partly | mTLS exists, but through an own Apache client instead of the shared mTLS client. |
| SEC-22, 23 | SHOULD | partly | One role, `IATTR_M`, taken from the realm. Technical-account provisioning is not shown. |
| OPS-01 | SHOULD | met | Plain Postgres. |
| OPS-02 | SHOULD | met | Synthetic stubs. |
| OPS-03, 17, 29 | SHOULD | not applicable | No pipeline or chart in the build. |
| OPS-37 | MUST | partly | Guideline checks exist in Maven and Trivy reports, but there is no pipeline file. |
| UX-01 | MUST | not judged | UI uses PrimeVue unstyled with Tailwind instead of the Simpl component library. |

## 3. Disagreements with the build's own documents

- **`REUSE.md` says "Keycloak 26.5".** Compose pins 26.7 and `DEVIATIONS.md` says 26.7. `REUSE.md` is wrong.
- **`REUSE.md` "Not reused: no Simpl library code was available or read".** The catalogue lists `simpl-http-client`, `participant-common` and `participant-fe-components` as "in use". I judge REUSE-05 not met, because the decision was not checked and recorded per catalogue entry.
- **`QUALITY.md` (via `DEVIATIONS.md` item 4)** is honest about audit retention. It is silent about missing limits, missing correlation propagation and missing availability targets.
- **Tracing:** `docs/architecture.md` line 39 says "correlation id per call". That is true for the edge only.
- **Unclear parts:** I did not read `TRACEABILITY.md` or `BUILD-LOG.md`, so I cannot say whether they claim NFR-05, NFR-06 or API-62 as met. If they do, I disagree.

## 4. Findings for the next run

1. **Make limits a compose check.** Add a rule or brief line that every service in the compose file has `mem_limit`, `cpus`, `restart` and `stop_grace_period`, and that Tomcat and executors have a stated cap.
2. **Turn the reuse catalogue into a table the build must fill.** One row per capability: reused, or the reason not, checked against the catalogue. "Not available in this environment" should not be accepted without a real attempt or a recorded decision.
3. **Add a propagation rule.** A correlation id must be accepted from the caller, added to every outbound HTTP call and Kafka message, and set in the MDC of background jobs. A test should check it.
4. **List mandatory documents in the step-70 brief:** glossary, CDM and LDM/PDM, AsyncAPI copy, availability/RTO/RPO, load statement, threat model. Check for the files, not for the intent.
5. **Pin facts in the docs.** Have `REUSE.md` versions generated from the compose file and `pom.xml` so they cannot drift.
6. **Say which rules apply to a stack-only build.** SEC-12/13 (gateway), CODE-45, ARCH-22/23 and OPS-17/29 cannot be met without a platform. Mark them not applicable in the rules so they do not read as failures.
7. **Reviewer scope.** Give the reviewer a size cap per file or a list of files that must be read, since `OffboardingService` and the UI were not covered here.
