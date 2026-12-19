# Design review

Contract Management run 4, build under `build/work`. Reviewed from the code. I read the build's own documents only after forming my verdicts.

I did not read every OpenAPI property, so the API-xx verdicts rest on sampling. A rule marked "n/a" has no artefact in the build to judge.

## 1. In short

I reviewed 149 rules: 78 MUST and 71 SHOULD, all with `check=review` and step 70.

| Verdict | MUST | SHOULD |
|---|---|---|
| met | 28 | 22 |
| partly | 22 | 17 |
| not met | 12 | 13 |
| n/a | 16 | 19 |

Per prefix (met / partly / not met / n/a):

| Prefix | Met | Partly | Not met | n/a |
|---|---|---|---|---|
| DDD | 1 | 0 | 1 | 0 |
| MACH | 5 | 3 | 0 | 1 |
| MSV | 3 | 1 | 0 | 1 |
| OWT/OWA | 2 | 5 | 1 | 0 |
| REUSE | 1 | 5 | 2 | 0 |
| NFR/SOA | 2 | 3 | 1 | 0 |
| API | 7 | 6 | 3 | 4 |
| CODE | 9 | 8 | 3 | 1 |
| ARCH | 12 | 6 | 3 | 5 |
| DATA | 0 | 0 | 3 | 25 |
| SEC | 2 | 3 | 1 | 4 |
| OPS | 1 | 0 | 0 | 5 |
| OWASP/UX | 1 | 2 | 0 | 1 |

The split depends on how I counted "partly" and "n/a". Read the tables for the detail.

**The five most important findings**

1. **`REUSE.md` is not true.** It says "This build writes only the business logic of the two services." The `common` module holds the build's own API-key authentication, an RFC 9457 problem writer, content negotiation, paging, JSON field validation, a neighbour client and two hand-written retry loops. None of this is recorded as "built instead, because X". The mutual-exclusion and retry cases have named libraries available.
2. **A JSON body can exceed the 2 MiB limit.** `MediaTypeInterceptor.checkSize` (`common/.../MediaTypeInterceptor.java`) reads only `Content-Length`. A chunked request has no such header, so `@RequestBody byte[]` reads it whole. Uploads are held in memory as 10 MiB `byte[]` (`MinioDocumentStore.put`). With 50 Tomcat threads, a 1 GB container and 70% heap, that can exhaust the heap. `QUALITY.md` says the limit is "enforced and tested", but the tests only send a Content-Length. Deep paging is also open: `page` goes up to 1,000,000 with `OFFSET`.
3. **Token validation fails open when misconfigured.** `SecuritySupport.tokenValidator` silently drops the issuer check if the issuer is blank, and the audience check if the list is empty. `application.yaml` also carries default DB passwords and MinIO `minioadmin`. That breaks OWT-A10 (fail closed) and MACH-07 (no secrets in code).
4. **Repeated authentication failures are not limited (OWT-A07), and no alert is defined (OWT-A09).** Failed API-key and JWT attempts only produce a WARN line. `DEVIATIONS.md` does not list this.
5. **The delivery pattern is mislabelled and the recurring problem is unsolved.** `REUSE.md` calls accept a "Saga with commit points", but there is no compensation. The recurring problem is a dual write: a database write plus a connector or Kafka send. It is handled by in-memory retries that lose messages on a crash (DEVIATIONS 3). A transactional outbox is the named pattern for this. `signWithRetries` and `ConnectorNotifier.deliver` also use `Thread.sleep` on the shared 4 to 8 thread pool. When the pool is full, `CallerRunsPolicy` runs the sleeping task on a request thread for up to 7 seconds.

Lesser findings:
- No CDM or glossary is delivered. The OpenAPI file carries no CDM reference.
- The OpenAPI header says "Generated from the decisions and the implementation", which contradicts API-03.
- The backup and restore claim in `QUALITY.md` is only half tested.

## 2. Verdicts

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | JWT uses Spring Security and Nimbus with Keycloak, which is good. The machine path is own code: `ApiKeyFilter`, `ApiKeyRegistry` and a request wrapper that hides the Authorization header. Shared secrets sit in env vars. It is the decision D26 shape, but the build did not record a product alternative such as client-credentials or mTLS. |
| REUSE-02 | SHOULD | partly | Jackson, `OffsetDateTime`, jsoup and Tika are used. `ProblemWriter` builds problem JSON by hand and `spring.mvc.problemdetails.enabled=false` turns off the framework version. `TextRules` regex checks are fine. |
| REUSE-03 | SHOULD | met | Postgres, Kafka, MinIO, Keycloak and ShedLock are products. They are all configured, not built. |
| REUSE-04 | MUST | partly | OpenAPI, OIDC, RFC 9457 and CloudEvents are all used. Outgoing mutual-TLS client is absent (simpl-http-client not used, DEVIATIONS 2). The AsyncAPI topic name is `notifications`. |
| REUSE-05 | SHOULD | partly | The catalogue entries are partly handled in `REUSE.md` ("Not reused" lists http-client, gateway and OpenBao). `participant-common` is not mentioned. The "not reachable" reason for simpl-http-client is stated only for the library, not for `participant-common`. |
| REUSE-06 | SHOULD | partly | Circuit breaker, optimistic locking and scheduler lock fit real problems. "Saga" is a wrong name (no compensation). Outbox is missing where the dual-write problem recurs. |
| REUSE-07 | MUST | partly | `REUSE.md` exists and is clear, but it is incomplete (finding 1). |
| REUSE-09 | SHOULD | partly | Spring, Flyway and Resilience4j are configured, not forked. But two copies of the retry loop (`ConnectorNotifier.deliver`, `ProviderSigningService.signWithRetries`) and two copies of `pause()` exist, while Resilience4j (already a dependency) has a Retry module. |

### MACH, MSV, SOA, NFR

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Separate Dockerfiles, separate databases (`docker-compose.yml`). `common` is a compile-time library. |
| MACH-02 | MUST | met | Contract Manager and UI backend talk only via HTTP (`Clients.java`, `contract-ui-url`). Separate DBs. |
| MACH-03 | MUST | partly | `openapi.yaml` and `asyncapi.yaml` ship in resources. The header says "Generated from the decisions and the implementation", so it is not clearly written first. |
| MACH-06 | SHOULD | partly | No session. Retry state is in memory (DEVIATIONS 3). |
| MACH-07 | MUST | partly | Config comes from env. But `application.yaml` has default DB passwords and `minioadmin`. Executor pool sizes (4/8/1000) are hard-coded in `CmConfig`. |
| MACH-09 | SHOULD | met | Graceful shutdown (30 s, compose 35 s), non-root user, healthcheck. |
| MSV-02 | MUST | met | Own database per service, `postgres/init.sh`. |
| MSV-04 | MUST | n/a | No Kafka consumer. Lifecycle messages are idempotent by UUIDv5 message id (`LifecycleService`), which is good. |
| MSV-06 | MUST | partly | Timeouts and circuit breaker are defined. "Retries with backoff" exist only for notifications and signing, and not for synchronous neighbour calls (by design D32). |
| MSV-09 | MUST | met | `CorrelationIdFilter`, `MdcTaskDecorator`, header on every outgoing call, CloudEvent extension. Logs use MDC. |
| MSV-10 | SHOULD | met | Logstash JSON, Prometheus at `/actuator/prometheus`. |
| NFR-05 | SHOULD | not met | See finding 2. Also `Neighbour.send` calls `res.getBody().readAllBytes()` with no cap. Container CPU and memory limits exist on every service (met). Pools are bounded. |
| NFR-06 | MUST | partly | RPO and RTO are stated. Restore is tested for one database by `tools/backup-restore.sh`. WAL archiving, `archive_mode` and the MinIO mirror are only described. Neither the compose file nor `images/postgres` configures them. |
| NFR-08 | SHOULD | partly | JSON logs, correlation id, metrics per operation, `traceparent`. Trace export is switched off in config, so traces are never collected anywhere. |
| NFR-11 | SHOULD | met | Container only, env config. |
| NFR-12 | SHOULD | partly | Design load (20 req/s) and scaling are stated in `QUALITY.md`. Data volume is shown only by the 10,000-row seed. |
| NFR-13 | MUST | partly | Q1 to Q7 targets are measured. Q2 was run for 2 minutes against 10 (DEVIATIONS 4), which is disclosed. |
| SOA-05 | SHOULD | met | Graceful degradation for consent (D23). Store-down tested. |

### OWT, OWA, OWASP, SEC

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | CORS off, no whitelabel, no stack traces in problems. `/actuator/prometheus` is public (DEVIATIONS 5). Compose publishes MinIO, stubs, Keycloak and the services on all interfaces. Keycloak runs `start-dev`. |
| OWT-A04 | MUST | not met | No TLS in the stack (DEVIATIONS 6, disclosed). Secrets in `.env`. Default passwords in `application.yaml`. |
| OWT-A07 | MUST | partly | Signature, issuer, audience and expiry validated with zero skew. No limit on repeated failures. Silent skip of issuer or audience if config is empty. |
| OWT-A08 | MUST | met | VC is parsed as JSON only, signature checked via the Signer, HTML is refused, not cleaned (`CredentialChecks`, `ValidationService`). |
| OWT-A09 | MUST | partly | "Security event: request refused" WARN lines, no values logged. No alert rule is delivered. |
| OWT-A10 | MUST | partly | Neighbour failures answer 500 and leave no change (commit after remote steps). Token validator can fail open (finding 3). |
| OWA-API8 | SHOULD | partly | No verbose errors, no CORS. No security headers or HTTPS-only statement in the API file (TLS "terminated in front"). |
| OWASP-01 | MUST | partly | Strong input validation and fuzzing (625 requests). Gaps: A04/A05 (finding 2), A07 (no rate limit). |
| OWASP-05 | MUST | partly | Decisions cover the threat model (D26, D28, D30). No threat model document in the build. |
| OWASP-10 | MUST | met | 401/403 at WARN, validation failures list field names only, metrics for validation results. |
| SEC-01 | MUST | met | Security decisions D26 to D30, D50 drive the code. |
| SEC-02 | MUST | partly | SpotBugs and PMD gates, no secrets in code except the defaults above. |
| SEC-07 | SHOULD | met | OIDC with Keycloak (Tier 1). |
| SEC-11 | SHOULD | partly | Logs go to stdout as JSON. No ELK wiring in the build. |
| SEC-12 | SHOULD | not met | Authorisation is enforced in the service. No Spring Cloud Gateway (E8 allows). |
| SEC-13, SEC-15 | SHOULD | n/a | Tier 2 and agent mTLS are out of scope for the stack. |
| SEC-22, SEC-23 | SHOULD | n/a / met | No admin accounts (n/a). Roles `CONTRACT_READ` and `CONTRACT_WRITE` are assigned to users in the realm (met). |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | met | PMD gates cyclomatic at 10 and NCSS at 50, zero above. |
| CODE-09 | MUST | partly | `pause()` and the retry loops are duplicated in two classes. |
| CODE-11 | MUST | partly | `DocumentStore` is an interface. Services are concrete and injected by Spring, with no interface for `EstablishmentService` and others. |
| CODE-14, CODE-15 | MUST | met | English in the code I read. |
| CODE-16, CODE-17 | MUST | met | Spotless, short methods, descriptive names. |
| CODE-20 | MUST | met | Correlation, operation, status, business ids on every problem log. |
| CODE-21, CODE-52 | SHOULD | partly | Logback logstash layout, not the Simpl-Open wrapper or format. The build has no copy of that format. |
| CODE-24 | MUST | met | 4xx INFO, 401/403 WARN, 5xx ERROR (`ProblemWriter.log`). |
| CODE-25 | SHOULD | partly | Every 5xx is ERROR, including a neighbour that is down, which is a transient condition. |
| CODE-30 | SHOULD | met | Business ids in fields. |
| CODE-32 | SHOULD | met | The email is never logged, values of invalid fields are not logged. |
| CODE-33 | SHOULD | not met | Own `ApiException` and `ErrorCode`. No shared Simpl framework is used, and `REUSE.md` does not say why. |
| CODE-34 | MUST | met | One `GlobalExceptionHandler` plus `ProblemWriter`. |
| CODE-35 | MUST | partly | Architecture, framework and neighbour failures are handled. Library exceptions from MinIO use a broad `catch (Exception)`. |
| CODE-36 | MUST | met | Every `ErrorCode` has a fixed title and message. |
| CODE-44 | SHOULD | partly | Enum per HTTP status, not per category. |
| CODE-45 | SHOULD | not met | No gateway in the stack (E8). |
| CODE-46 | SHOULD | met | Resilience4j per neighbour. |
| CODE-48 | SHOULD | met | Constructor injection. |
| CODE-50 | SHOULD | partly | JSON on stdout, nothing ships it. |
| CODE-54, CODE-55 | MUST / SHOULD | met | Spotless, PMD, SpotBugs, JaCoCo in `mvn verify`. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | Per-participant instance, `PARTICIPANT_ID`. |
| ARCH-02 | MUST | partly | The two services call each other, so neither can be added or removed alone. |
| ARCH-04 | SHOULD | partly | The Contract Manager depends on seven stubs and on the UI backend. The UI backend depends on the Contract Manager. |
| ARCH-05 | SHOULD | met | `ConnectorController` keeps connector language in one place. |
| ARCH-07 | MUST | partly | ShedLock and optimistic locking suit several replicas. Compose runs one replica with fixed host ports, and no test with two replicas. |
| ARCH-08, ARCH-09 | SHOULD | met | Open specs, standard products. |
| ARCH-11 | SHOULD | n/a | Not assessable from code. |
| ARCH-13 | SHOULD | partly | `docs/architecture.md` describes the connector protocol but not the interoperating participant. |
| ARCH-14 | SHOULD | partly | Heap is a percentage, but pools and threads are hard-coded. |
| ARCH-17 | MUST | partly | Access control, no TLS in test (see OWT-A04). |
| ARCH-18 | MUST | met | Optimistic locking, VC hash check, transactions. |
| ARCH-19 | MUST | partly | Backup procedure described, half tested. |
| ARCH-20 | MUST | partly | No PII in logs. Participant email goes only to Kafka. |
| ARCH-22, ARCH-23 | SHOULD | n/a | Registry and service description are outside the build. |
| ARCH-24, ARCH-25, ARCH-26 | SHOULD | met | Own Dockerfiles. One capability per service. No shared DB. |
| ARCH-27 | SHOULD | not met | Only one outgoing event. Everything else is synchronous HTTP. |
| ARCH-28 | SHOULD | met | Connector notifications run on a worker pool after commit. |
| ARCH-30 | SHOULD | met | Each API key reaches only its caller's operations. |
| ARCH-31 | SHOULD | not met | Only the service layer. No gateway or network control. |
| ARCH-33 | SHOULD | partly | Retries only for notifications and signing. |
| ARCH-34 | SHOULD | met | Same as CODE-46. |

### DDD, DATA, API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | not met | No glossary in `docs/` (grep 0). |
| DDD-14 | MUST | met | `Inputs` and `Requests` translate in one place. |
| DATA-01 | SHOULD | not met | `input/cdm` is an input. The build delivers no CDM of its own. |
| DATA-02, DATA-03 | SHOULD | not met | Only `V1__*.sql`, no LDM or PDM diagram. |
| DATA-04 to DATA-16, DATA-17 to DATA-25 | SHOULD | n/a | No model delivered to review. |
| DATA-26 to DATA-29 | MUST | not met / partly | Decisions and `docs/api-notes.md` record API changes. No CDM update is recorded. One source of truth for CDM and API versions is missing. |
| API-01 | MUST | not met | No CDM delivered with the OpenAPI. |
| API-02 | SHOULD | not met | No CDM reference in the schemas (grep). |
| API-03 | SHOULD | partly | Handwritten, no springdoc. The header says it is generated from the implementation. |
| API-10, API-11 | SHOULD | partly | Plural nouns. `POST .../search` used as a read, inherited. |
| API-28, API-30 | SHOULD | partly | Verb paths (`/create`, `/issue`, `/{operation}`) are inherited from the upstream contract. |
| API-35 | SHOULD | met | `Neighbour.send` sets Accept. |
| API-58, API-60 | SHOULD | met | 20 enums and `required: true` on path and key parameters (sampled). |
| API-15, API-19, API-22, API-49, API-50, API-51, API-54, API-55 | SHOULD | partly | Sampled only: 24 examples, none of them `string` or `foo`. |
| API-62 | MUST | met | `asyncapi.yaml` for the email event. |
| API-79 | SHOULD | not met | Topic is `notifications`, owned by the Notification Service (D51). |
| API-80 | SHOULD | n/a | No Kubernetes in the build. |

### OPS, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | n/a | Synthetic seed data only in `tools/load.py` (met if counted). |
| OPS-03, OPS-17, OPS-29 | SHOULD | n/a | No pipeline, branches or charts in the build. |
| OPS-37 | MUST | partly | Guideline gates run in `mvn verify`. No pipeline file is delivered. |
| UX-01 | MUST | n/a | No UI in this run (D1). |

## 3. Disagreements with the build's own documents

- **`REUSE.md` "writes only the business logic":** not true (finding 1). It also lists "Saga" for something that is not a saga.
- **`QUALITY.md` Q3 "Enforced and tested: JSON body 2 MiB (413)":** I find it only partly enforced (finding 2).
- **`QUALITY.md` backup:** the procedure includes "WAL archiving (`archive_mode=on`)" and a MinIO mirror. Neither is configured or tested. Only the `pg_dump` restore is tested.
- **`QUALITY.md` Q7 "Trace context":** passed on, but `management.tracing.export` is off, so no trace is stored.
- **`DEVIATIONS.md` is incomplete.** It does not list the missing rate limit, the default passwords in `application.yaml`, the missing CDM, glossary or LDM/PDM, or that CODE-33 is not followed.
- **Where the build is stricter than I expected:** PMD limits are gated and zero above. CODE-32 and CODE-34 are met in more depth than the documents claim.

## 4. Findings for the next run

1. Add a rule or brief line: "List every class in the shared module that provides security, parsing, retry or HTTP behaviour, with the library you checked and why it was not used."
2. Add a decision on the machine-to-machine authentication method. D26 fixes the API key. The next run should say whether a product (client credentials, mTLS) was considered.
3. Require that every limit in `QUALITY.md` is tested for the case without a `Content-Length` header (chunked). Require a maximum deep-paging offset.
4. Require token validators to fail on missing issuer or audience, and forbid default passwords in `application.yaml`.
5. Make the dual-write problem a named decision: outbox, or an accepted loss written into the decisions. Ask for the pattern names to be true to their definition.
6. Require a glossary and a CDM delivered with the build (DDD-03, DATA-01). Say in the brief where the glossary goes.
7. Require a trace exporter or a statement that traces are not collected. Require a restore test for MinIO as well as Postgres.
8. Add a rule on repeated-failure limiting (OWT-A07) with a place to record "left to the gateway".
9. Ask the OpenAPI header to be honest about hand-written versus generated.
