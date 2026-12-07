# Design review

Reviewed on 6 Dec 2026: the backend code, Dockerfiles, compose file and docs under `build/work/`. I looked at the UI only for auth and the nginx config. For the API-xx rules I spot-checked `openapi.yaml`, not every schema. I did not read the tests or the report folders.

## 1. In short

I reviewed 153 rules with check `review` and step 70. 52 are MUST and 101 are SHOULD.

| Level | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| MUST (52) | 26 | 19 | 5 | 2 |
| SHOULD (101) | 36 | 30 | 9 | 26 |
| Total (153) | 62 | 49 | 14 | 28 |

Per prefix (met / partly / not met / not applicable):

| Prefix | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| DDD | 1 | 1 | 0 | 0 |
| MACH | 5 | 1 | 0 | 0 |
| MSV | 3 | 2 | 0 | 0 |
| OWT | 2 | 4 | 0 | 0 |
| OWA | 0 | 1 | 0 | 0 |
| OWASP | 1 | 2 | 0 | 0 |
| REUSE | 3 | 5 | 0 | 0 |
| NFR | 1 | 5 | 0 | 0 |
| SOA | 0 | 1 | 0 | 0 |
| API | 12 | 5 | 2 | 2 |
| CODE | 15 | 5 | 2 | 3 |
| ARCH | 14 | 10 | 0 | 1 |
| DATA | 0 | 5 | 9 | 14 |
| SEC | 3 | 2 | 0 | 4 |
| OPS | 2 | 0 | 1 | 3 |
| UX | 0 | 0 | 0 | 1 |

The five most important findings:

1. **No data models in the build.**
   - There is no CDM, LDM or PDM diagram. `docs/data-model.md` is a table that points to `ARCHITECTURE.md` section 7.
   - The CDM is not versioned with the API (DATA-01, 02, 03, 29, API-01).
   - Rules DATA-04 to 16 cannot be judged, and the build does not mention this.
2. **`docs/operations.md` says "Jobs take a database lock so one instance runs each job run". The code does not do that.**
   - Only `recovery` calls `store.jobLock` (`Jobs.java:65`).
   - `expire`, `relay` and `retention` run on every instance.
   - `queuedMail` has no `FOR UPDATE SKIP LOCKED`, so two replicas can publish the same mail twice. The unique index only covers state QUEUED or SENT per participant.
   - This also weakens MSV-04 (idempotency), ARCH-07 and NFR-12.
3. **There is no lint, format or CI enforcement from the first commit.**
   - No ArchUnit, Checkstyle, Spotless, ESLint or Prettier is configured, and there is no pipeline file (CODE-55, OPS-37, CODE-54).
   - All collaborators are concrete `@Component` classes with no interfaces (CODE-11).
4. **Resilience is narrower than the docs say.**
   - The circuit breaker and retry cover only the agent calls and the Catalogue summary (`SimplHttpClientAdapter`, `Retrying`, `Checks`).
   - Calls to the Identity Provider, Onboarding and Users and Roles (`Neighbours`, `Http`) have a timeout but no breaker and no retry.
   - `REUSE.md` and `architecture.md` list "retries, circuit breakers" as a general pattern.
5. **Hand-built code where framework or library features exist, and secrets handled loosely.**
   - Hand-built: an `Accept` parser in `TextRules.acceptable`; regex routing for 405 in `Operations` and `Filters`; a problem+json writer (`Problems`, with Spring `ProblemDetail` switched off); `CredentialIdFunction.base58`; SQL lock tables.
   - `MailPublisher` builds a raw `KafkaProducer` although `spring-boot-starter-kafka` is in the pom.
   - `application.yaml` has default DB passwords (`offboarding_app-pw`, `offboarding-pw`).
   - The app container receives the schema-owner password at runtime for Flyway, which weakens ARCH-30 and the least-privilege design.

Other findings:
- `traceId` is a random UUID per request (`Filters.java`). It is never propagated, and there is no W3C trace context.
- Container limits exist only on `backend` and `backend-short`.
- The backup is documented, but no job or script exists and no restore has been run.
- The OpenAPI property `cancelledBy` is British spelling (API-15).

## 2. Verdicts

Legend: M = met, P = partly, N = not met, NA = not applicable. Level is MUST or SHOULD.

### DDD
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | P | `docs/glossary.md` has terms and a CDM class column. Many rows say "none", and no CDM file exists to check it against. |
| DDD-14 | MUST | M | Translation of the Identity Provider answer sits in one place, `Neighbours.participant()`. The API uses its own terms and no EDC terms. |

### MACH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | M | Own image and own pom. `backend-short` is the same image with a different environment. |
| MACH-02 | MUST | M | Neighbours are reached only over HTTP APIs and Kafka. The store is private. |
| MACH-03 | MUST | M | `static/v1/openapi.yaml` is committed source, and AsyncAPI exists in `docs/asyncapi.yaml`. |
| MACH-06 | SHOULD | M | State is in PostgreSQL. The only per-instance state is the 30 s token cache and the breaker state, which is acceptable. |
| MACH-07 | MUST | P | Everything comes from the environment, but `application.yaml` and `docker-compose.yml` hold default or literal passwords (`offboarding_app-pw`, `offboarding-be-secret`). |
| MACH-09 | SHOULD | M | Non-root image, `server.shutdown: graceful`, 20 s phase timeout, `stop_grace_period` 25 s, health probes. |

### MSV
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | M | One schema, owned by this service. |
| MSV-04 | MUST | P | This service only publishes. The payload has no event id, and the key is `offboardingId`. Two replicas can publish a mail twice (see finding 2). |
| MSV-06 | MUST | P | Timeouts exist everywhere. The agent calls have retries with 1 s and 2 s waits and a breaker, and a failed agent call gives NOT_POSSIBLE. The Identity Provider and Users and Roles calls have a timeout and a defined 503, but no retry and no backoff. |
| MSV-09 | MUST | M | `X-Correlation-Id` is validated on input, put in MDC, sent on every outbound HTTP call, and set as a Kafka header. Jobs create their own id. |
| MSV-10 | SHOULD | M | `LogstashEncoder` writes JSON, `/metrics` is on the management port, and there are custom counters. |

### OWT, OWA, OWASP
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | P | Actuator exposes only health and prometheus, and CORS is not configured, which means denied. `/test/clock` exists when `offboarding.test-clock=true`, and compose sets it true. Tomcat can answer a malformed URL with an HTML page (deviation 6). |
| OWT-A04 | MUST | P | The agent mTLS uses the JDK and HttpClient 5. The credentialId function only hashes with JDK SHA-256. The JWKS, token and Kafka links are plain in the stack. Secrets are defaults or literals. Encryption at rest is not addressed. |
| OWT-A07 | MUST | P | `SecurityConfig` checks signature, issuer, audience and expiry with zero skew, and sends no credentials in URLs. There is no throttling of repeated failures. This is left to Keycloak and the docs do not say so. |
| OWT-A08 | MUST | M | The agent certificate is bound to a credentialId, the agent answer is parsed strictly, and there is no deserialisation into classes. |
| OWT-A09 | MUST | P | Every refusal is logged with operation, status and user (`Problems.record`) and counted. No alert is delivered, and the runbook says "the alert rule is in central monitoring". |
| OWT-A10 | MUST | M | Fail closed: NOT_POSSIBLE stops the attempt. A void entry is written on an error before the mark, INTERRUPTED after it, and the recovery job closes open attempts. |
| OWA-API8 | SHOULD | P | Server URL is https. The default Spring Security headers apply. There is no explicit CORS or header decision, and the UI nginx config has no security headers. |
| OWASP-01 | MUST | P | See OWT. |
| OWASP-05 | MUST | M | `docs/threat-model.md` has a STRIDE table per interface. |
| OWASP-10 | MUST | P | Same as OWT-A09. |

### REUSE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | M | Spring Security resource server with Nimbus, `oidc-client-ts`, JDK crypto. No own JWT code. |
| REUSE-02 | SHOULD | P | Own code for `Accept` parsing, route and method regexes, a UUID regex, a CIDR parser, `base58`, and `Json.attemptMap` maps. Framework content negotiation, `InetAddress` helpers or a multiformats library could replace some of it. |
| REUSE-03 | SHOULD | P | PostgreSQL, Kafka and Keycloak are reused. The `participant_lock` and `job_lock` tables are a home-made lock. |
| REUSE-04 | MUST | M | HTTP with OpenAPI, OAuth 2.0, RFC 8693 token exchange, and the problem+json media type. |
| REUSE-05 | SHOULD | P | `REUSE.md` covers every catalogue capability. `simpl-http-client`, `participant-common` and `participant-fe-components` are marked "not available". I cannot verify that and the catalogue says they are "in use". |
| REUSE-06 | SHOULD | P | Named: outbox, circuit breaker, retry, defence in depth. Not named: the write-ahead start entry with a recovery job (a saga or write-ahead log), and the adapter. Hand-built routing and a connection manager per call are unneeded work. |
| REUSE-07 | MUST | P | The file exists and is complete against the catalogue. It omits the own implementations listed under REUSE-02 and REUSE-03, and it overstates the breaker. |
| REUSE-09 | SHOULD | M | No vendored or patched library code. The `lz4` and `snappy` pins in the pom are version overrides only. |

### NFR, SOA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | P | Bounded: Hikari 10, Tomcat 64 threads, executor queue 512, body 16 KiB, list `limit 100`, `queuedMail(50)`, 1000 pages at most. Not bounded or not handled: a breaker per host in `CircuitBreakerRegistry` is never evicted, the executor rejection is not handled, and only `backend` and `backend-short` have container limits. Nothing for ui, postgres, kafka, keycloak, stubs or agents. |
| NFR-06 | MUST | P | RTO, RPO and availability are stated, and a daily `pg_dump` is described in `operations.md`. There is no backup job or script, and the restore was never run. |
| NFR-08 | SHOULD | P | JSON logs have a correlation id and metrics per operation exist. `traceId` is a random UUID, never propagated, and there is no tracing. |
| NFR-11 | SHOULD | M | Container image, environment configuration, and secrets from the environment. |
| NFR-12 | SHOULD | P | A load statement exists in `operations.md`. It does not say that expiry, relay and retention run unlocked on every replica. |
| NFR-13 | MUST | P | `QUALITY.md` lists Q101 and Q102 as not measured, with the reason "no load test run". Static analysis and complexity are also not measured (Q106). The reasons are thin. |
| SOA-05 | SHOULD | P | GET reads need only the store. The operations that need neighbours are not stated as such. |

### API
Spot check of `openapi.yaml`, a committed hand-written file; its content comes from the specs.

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | N | No CDM file next to the OpenAPI or AsyncAPI. |
| API-02 | SHOULD | P | Schemas are local and do not reference the CDM. |
| API-03 | SHOULD | M | Hand-written, served as static resource, no springdoc. |
| API-10, 11, 28, 30 | SHOULD | M | Plural collections; GET reads, POST triggers; `confirmation` and `cancellation` are controller resources. Nested paths under `/participants/{participantId}/...`. |
| API-15 | SHOULD | N | Property `cancelledBy` (`openapi.yaml:942`) is British spelling. American: `canceledBy`. |
| API-19, 22, 50, 51, 58, 60 | SHOULD | M | Business names; examples are realistic; `states` uses an enum reference; the id parameters are required. Spot check only. |
| API-35 | SHOULD | P | `Http.send` and the agent call set `Accept`. `Http.form` (token endpoint) does not. |
| API-49 | SHOULD | P | The business purpose is stated in the first lines. The rest of `info.description` is process history ("Step 2 approved 4 Dec", "A25 to A41"). |
| API-54 | SHOULD | P | Id parameters are components, but not typed schemas ending in `Id`. |
| API-55 | SHOULD | NA | No standard business identifier applies. |
| API-62 | MUST | M | `docs/asyncapi.yaml` exists for the Kafka producer. |
| API-79 | SHOULD | P | Topic `notifications` has no owner prefix. Fixed by decision E105. |
| API-80 | SHOULD | NA | No dev cluster in scope. |

### CODE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | M | Small methods in `Changes`, `Checks`, `Retrying`. |
| CODE-09 | MUST | M | No flag-driven merged methods seen. |
| CODE-11 | MUST | N | `OffboardingService`, `Checks`, `Changes`, `Neighbours` and `Store` are injected as concrete classes. No interfaces. |
| CODE-14, 15 | MUST | M | English identifiers and comments. |
| CODE-16, 17 | MUST | M | Readable overall. `OffboardDialog.vue` is 436 lines. |
| CODE-20 | MUST | M | Failures log the attempt id or host and the cause. |
| CODE-21 | SHOULD | NA | The wrapper page is not available. |
| CODE-24 | MUST | M | Levels fit: INFO refusals, WARN interrupted attempts, ERROR for unexpected errors. |
| CODE-25 | SHOULD | M | ERROR only in `ErrorHandler.unexpected` and the pre-mark failure. |
| CODE-30 | SHOULD | P | `correlationId` and `traceId` are in MDC. `participantId` is logged only on refusals. |
| CODE-32 | SHOULD | P | `RecordLog` logs the free-text `reason` and the operator subject. Recipient addresses are removed after sending (m24). |
| CODE-33 | SHOULD | NA | No shared base exception is available. Own `ApiException`. |
| CODE-34 | MUST | M | One `@RestControllerAdvice` plus `ProblemErrorController`. |
| CODE-35 | MUST | M | Handles API errors, framework errors, a catch-all and `DataAccessException` (to 503). |
| CODE-36 | MUST | M | `ProblemType` maps every type to a status and title. |
| CODE-44 | SHOULD | M | `ProblemType` is an enum, one for the whole service. |
| CODE-45 | SHOULD | NA | The gateway belongs to the platform. |
| CODE-46 | SHOULD | P | A breaker only on the agent calls (see finding 4). |
| CODE-48 | SHOULD | M | Constructor injection. |
| CODE-50 | SHOULD | M | JSON to stdout. |
| CODE-52 | SHOULD | P | The common format is not provided. The Logstash JSON encoder is a reasonable guess. |
| CODE-54 | MUST | P | Several rules are met, but the formatting and lint parts (CODE-55) are not. |
| CODE-55 | SHOULD | N | No formatter or linter for Java or TypeScript. UI has only `vue-tsc`. |

### ARCH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01, 04 | SHOULD | M | No central dependency beyond the Identity Provider; few neighbours. |
| ARCH-02 | MUST | M | Others depend only on the published API. |
| ARCH-05 | SHOULD | M | No database details exposed. |
| ARCH-07 | MUST | M | No single point of failure in the component. Two instances run in the stack. Duplicate mail under two instances is the exception (finding 2). |
| ARCH-08, 09 | SHOULD | M | EUPL. No cloud SDKs. |
| ARCH-11, 13 | SHOULD | M | Generic API; docs describe contracts. |
| ARCH-14 | SHOULD | P | Limits only in compose, no chart, and only on the backend. |
| ARCH-17 | MUST | P | Access control is present. No transport security on internal links in the stack. No encryption at rest. |
| ARCH-18 | MUST | M | Strict body checks, unique indexes, insert-only attempts, a transactional end entry with the outbox. |
| ARCH-19 | MUST | P | Replicas are possible and the backup is described. No backup job, no restore run. |
| ARCH-20 | MUST | P | Mail body and recipient are nulled after send. `reason` is logged. |
| ARCH-22 | SHOULD | NA | Platform. |
| ARCH-23 | SHOULD | M | `info.description` and `docs/README.md` exist. The build's "not applicable" is wrong (section 3). |
| ARCH-24 | SHOULD | P | Own image, but no pipeline and no chart. |
| ARCH-25, 26 | SHOULD | M | One capability and one store. |
| ARCH-27 | SHOULD | P | Only the e-mail notification is published as an event. |
| ARCH-28 | SHOULD | P | The checks run in the request for up to 30 s, and the whole call up to 60 s. E-mail is queued. |
| ARCH-30 | SHOULD | P | Split DB roles and scopes. The app container holds the owner credentials. |
| ARCH-31 | SHOULD | M | The service validates token, role and input itself. |
| ARCH-33 | SHOULD | P | Retry only on the agent and Catalogue reads. |
| ARCH-34 | SHOULD | P | As CODE-46. |

### DATA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01, 02, 03 | SHOULD | N | No diagrams. A markdown table and bullets. |
| DATA-04 to 16 | SHOULD | NA | No CDM delivered, so its content cannot be judged. |
| DATA-17, 19, 20, 22 | SHOULD | N | No UML LDM or PDM. |
| DATA-21 | SHOULD | NA | No many-to-many. |
| DATA-23, 24, 25 | SHOULD | P | Types, keys and indexes exist in `V1__schema.sql`. `data-model.md` lists names only. |
| DATA-26 | MUST | N | No CDM in the repository to update. |
| DATA-27, 28 | MUST | P | API and docs are coherent now, but there is no shown process. |
| DATA-29 | MUST | N | CDM and API are not versioned together. |

### SEC, OPS, UX
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | M | `docs/threat-model.md`. |
| SEC-02 | MUST | NA | Document not available. |
| SEC-07 | SHOULD | M | The OpenAPI declares `oauth2AuthCode`. The service validates tokens. Keycloak is the provider. The UI uses `oidc-client-ts` with the code flow. |
| SEC-11 | SHOULD | P | Logs go to stdout only. Shipping is not shown. |
| SEC-12, 13, 22 | SHOULD | NA | Gateway and install documentation are outside the build. |
| SEC-15 | SHOULD | P | The mTLS client is a stand-in, not the shared client. |
| SEC-23 | SHOULD | M | IATTR_M is a role in the realm and in the client. |
| OPS-01 | SHOULD | M | No OVH references. |
| OPS-02 | SHOULD | M | Synthetic data. |
| OPS-03, 17, 29 | SHOULD | NA | No production data, no GitLab, no agent chart. |
| OPS-37 | MUST | N | No pipeline, no lint job. |
| UX-01 | MUST | NA | Guidelines not available. |

## 3. Disagreements with the build's own documents

- **`operations.md`:** "Jobs take a database lock so one instance runs each job run" is not true for expiry, relay and retention (`Jobs.java`). The build treats this as met, and I find it not met. This is a documentation error and a real duplicate-mail risk with two instances.
- **`QUALITY.md`, "Rules not applicable":** it lists ARCH-23 as not applicable. A service description exists (`info.description`, `docs/README.md`), so I rate it met.
- **`QUALITY.md`, NFR-04 and NFR-05 "limits covered by Q103":** `Q103` lists "compose limits", but only the two backends have limits. No limits on ui, postgres, kafka, keycloak, stubs or agents. I rate NFR-05 as partly.
- **`REUSE.md`:** the pattern line "retries, circuit breakers (Resilience4j)" reads as general. It applies to the agent and Catalogue reads only. The file does not list the own implementations: lock tables, `Accept` parser, route regexes, problem writer, `base58`. It also does not say that `spring-boot-starter-kafka` is declared but unused.
- **`threat-model.md` (I5, I6):** "Only ids and counts are logged" is not accurate. `RecordLog` logs the operator's `reason` and the subject.
- **`QUALITY.md` Q104:** "Restore is tested by the suite (D125)" is a claim about the tests, which I did not read.
- **`DEVIATIONS.md` does not mention:**
  - missing CDM, LDM and PDM and `DATA-xx`;
  - `cancelledBy` spelling;
  - the Flyway owner credentials in the runtime container;
  - the test clock on by default in compose;
  - no linter, formatter or pipeline;
  - the token calls without `Accept`.
- **Where the build is right and I agree:** SEC-12, SEC-13, CODE-45, ARCH-22, OPS-17 and OPS-29 are not applicable. Deviation 8 (static analysis not measured) is an honest disclosure.

## 4. Findings for the next run

1. **Deliver the models.** Require a CDM diagram, plus an LDM and PDM when there is a database, as files beside the API, with a check that every API schema name appears in the CDM. Do not leave DATA-xx to be marked not applicable by default.
2. **Add a scheduler lock rule.** Every `@Scheduled` job needs a lock or `FOR UPDATE SKIP LOCKED`, and the outbox needs an event id in the payload. Ask the writer to check the docs against the code for any "one instance runs" claim.
3. **Make quality gates a build step.** The brief should ask for a formatter and linter config (Spotless or Checkstyle, ESLint or Prettier), ArchUnit rules, and a minimal pipeline file in the first commit (CODE-55, OPS-37). Allow interfaces for the main collaborators (CODE-11).
4. **Define the resilience scope.** State that every outbound dependency (Identity Provider, Onboarding, Users and Roles, Kafka) gets a breaker and a retry policy, or an explicit "none, because ..." note in the decisions.
5. **Sharpen REUSE-07.** Require `REUSE.md` to list own implementations of parsing, routing, locking and error handling, with the library or framework feature that was not used. Ask to remove unused starters.
6. **Secrets and least privilege.** Forbid default passwords in `application.yaml`. Run Flyway in a separate init step or container so the app does not hold the owner credentials.
7. **Resource limits for every container,** or a stated exception for test infrastructure. Require a real backup script and one restore run recorded in `QUALITY.md` (NFR-06).
8. **Observability.** Ask for trace-context propagation (`traceparent`) or Micrometer tracing instead of a random `traceId`.
9. **API spelling.** Add a check for British spellings in property names (API-15) at step 20.
10. **The rules.** Mark the DATA-04 to 16 checks as depending on a delivered CDM, so they are not silently not applicable. Say how `QUALITY.md` "not applicable" lists are checked.
