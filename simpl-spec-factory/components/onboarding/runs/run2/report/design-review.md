# Design review

**Build:** Onboarding, run 2 (`build/work/`), reviewed on 4 Dec 2026 by reading the code. Nothing was started, stopped or changed.

## 1. In short

**153 rules reviewed:** every rule with `check: review` and step 70.

| Level | met | partly | not met | not applicable | total |
|---|---|---|---|---|---|
| MUST | 18 | 26 | 4 | 4 | 52 |
| SHOULD | 51 | 21 | 23 | 6 | 101 |

| Prefix | met | partly | not met | n/a |
|---|---|---|---|---|
| DDD | 1 | 1 | 0 | 0 |
| MACH | 3 | 3 | 0 | 0 |
| MSV | 4 | 0 | 0 | 1 |
| OWT / OWA | 2 | 5 | 0 | 0 |
| REUSE | 6 | 2 | 0 | 0 |
| NFR / SOA | 3 | 4 | 0 | 0 |
| API | 8 | 6 | 4 | 3 |
| CODE | 14 | 6 | 5 | 0 |
| ARCH | 12 | 10 | 3 | 0 |
| DATA | 12 | 4 | 12 | 0 |
| SEC | 2 | 3 | 1 | 3 |
| OPS | 2 | 0 | 2 | 2 |
| OWASP / UX | 0 | 3 | 0 | 1 |

**The five most important findings**

1. **Least privilege is broken in two places (ARCH-30, OWT-A04).**
   - The backend connects to PostgreSQL as the user that `POSTGRES_USER` creates. That user is a superuser (`compose.yaml` x-backend-env plus the postgres service).
   - The Keycloak service account has realm-wide `manage-users` (B1).
   - `QUALITY.md` lists only the Keycloak point as a residual risk.
2. **Contract and model drift (DATA-26, DATA-27, MACH-03).**
   - The build adds `eidasSignatureVerified` to the responses (B3).
   - Neither the decided OpenAPI (0 hits) nor the CDM was updated. The field exists only in code.
3. **Unbounded work in the jobs (NFR-05).**
   - `findExpired`, `findStuck`, `findRetentionCandidates` (`Repositories.java`) and `accountDeletions.findAll()` (`Jobs.java`) have no limit.
   - Only the three backend containers have CPU and memory limits. postgres, keycloak, mailpit, wiremock and both UIs have none.
4. **Half-done changes remain possible (OWT-A10).**
   - **Compensation:** if the saga's compensation fails, it only writes an ERROR log line (`ApprovalService.compensate`). No retry is recorded, so the IdP participant stays behind.
   - **Retention job:** it deletes the Keycloak user, then the request row, in separate steps (`Jobs.retainOne`). A failure in between leaves a request without an account.
   - The compensation path has no test, which the build admits.
5. **No guideline enforcement and an incomplete REUSE.md (OPS-37, CODE-55, REUSE-07).**
   - There is no formatter, linter or pipeline for Java or Vue.
   - Five methods are over the 50-line target of Q6, and `QUALITY.md` does not mention it.
   - `REUSE.md` leaves out these own builds:
     - the route table and authorization manager (`ApiRoutes`, `RouteAuthorization`)
     - the strict body validator (`Body`)
     - the Keycloak admin REST client
     - the comma-joined id list column
     - the hand-split PEM parser

## 2. Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | `glossary.md` is an input in `decisions/`. The build ships no glossary and no mapping of terms to CDM classes. |
| DDD-14 | MUST | met | Translation of external terms sits in `client/` (`ExternalClients`, `KeycloakAdminClient`). The API uses onboarding terms. |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | partly | The backend has its own image. In compose, the backends share the network namespace of wiremock (`network_mode: service:wiremock`). There is no pipeline. |
| MACH-02 | MUST | met | Only published APIs: Keycloak admin REST, IdP, SAP, Users and Roles. No foreign stores. |
| MACH-03 | MUST | partly | Schemathesis covers 42/42 operations with no 5xx. `eidasSignatureVerified` exists only in code (B3). |
| MACH-06 | SHOULD | met | State lives in PostgreSQL. The in-memory evaluation queue is recovered by the stuck job (`Jobs.stuck`). The token cache is per instance and harmless. |
| MACH-07 | MUST | partly | `application.yml` has the default `ONBOARDING_DB_PASSWORD:onboarding`. Test secrets and `trustStorePassword=changeit` are in `compose.yaml`. |
| MACH-09 | SHOULD | met | `server.shutdown: graceful` with 20 s. `stop_grace_period: 25s`. Executor `awaitTermination` is 15 s. There are health checks. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | One database, owned by the component. Flyway owns `V1__schema.sql`. |
| MSV-04 | MUST | n/a | No events (E4, D20). |
| MSV-06 | MUST | met | `Dependencies.java`: 2 s connect and 5 s read timeouts, retry at 200 and 400 ms, a breaker per dependency, 503 or 504. Validation calls follow D22 (`ValidationServiceClient`). |
| MSV-09 | MUST | met | W3C traceparent through `RestClient.Builder` (`Clients.java`). traceId and spanId are in the MDC and in the JSON logs. |
| MSV-10 | SHOULD | met | Logstash JSON encoder. Prometheus at `/metrics`. Job counters. |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | Errors are clean (`include-stacktrace: never`, `GlobalExceptionHandler`) and CORS is limited to an allow list. But the management port has no authentication and is published on host 8397, and Keycloak runs `start-dev`. |
| OWT-A04 | MUST | partly | No TLS inside the stack (E5). Document content and eIDAS values are stored in clear (bytea, text). DSS is used for cryptography. |
| OWT-A07 | MUST | partly | Signature, issuer, audience and expiry are all checked (`SecurityConfig.jwtDecoder`) and no tokens go in URLs. There is no limit on repeated failures, and no decision assigns that to Keycloak or the gateway. |
| OWT-A08 | MUST | met | JAdES is verified with DSS against the trust list (`EidasDocuments.verify`). JSON is read only as a tree. Images are pinned by digest. |
| OWT-A09 | MUST | partly | `access_denied` (401 and 403) and administrative changes are logged as business events. Validation failures are not logged as security events, and there is no alert path. |
| OWT-A10 | MUST | partly | The saga fails closed with compensation, but compensation failure only logs (`ApprovalService:150-166`). The retention job does two non-atomic steps (`Jobs.retainOne`). |
| OWA-API8 | SHOULD | met | https server URL in the spec. CORS allow list. nosniff and no-store (`WebConfig`). CSP and frame headers in the UI nginx. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | met | Spring Security resource server with Nimbus, Spring OAuth2 client credentials, EU DSS. No own crypto. |
| REUSE-02 | SHOULD | partly | JSON goes through Jackson. Two exceptions: PEM is split by hand (`EidasDocuments.loadAnchors`), and document ids are stored comma-joined in `document_ids varchar(2000)` and matched with `LIKE` (`RequestService:261`, `Executions.resetForDocument`). |
| REUSE-03 | SHOULD | met | PostgreSQL, Keycloak, ShedLock and Mailpit are products. The mail outbox is a pattern, not an own broker. |
| REUSE-04 | MUST | met | RFC 9457 problem details, OIDC bearer tokens, W3C traceparent. |
| REUSE-05 | SHOULD | met | `REUSE.md` walks the catalogue and gives reasons for http-client, participant-shared-code and ui-components. |
| REUSE-06 | SHOULD | met | Named patterns: saga with compensation, transactional outbox, circuit breaker, retry, idempotency key, optimistic locking, run token. They are named in `docs/architecture.md` and `Dependencies` javadoc. There is a mild over-engineering note on the parallel route table (see REUSE-07). |
| REUSE-07 | MUST | partly | `REUSE.md` misses the own builds: `ApiRoutes` (a second copy of the MVC mapping and the authorization rules), `Body` (instead of Bean Validation or an OpenAPI request validator), `KeycloakAdminClient` (instead of keycloak-admin-client), `Paging`, PEM parsing and the id-list column. |
| REUSE-09 | SHOULD | met | Spring is extended through its extension points (`AuthorizationManager`, `RequestRejectedHandler`, filters). Nothing is vendored. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Some things are bounded: page size 100, Hikari pool 20, evaluation queue 1000, outbox batch 50. The job queries are not (`Repositories.java:56-64`, `Jobs.accountDeletion`), and five of eight containers have no limits. |
| NFR-06 | MUST | partly | Q4 states the targets, and `stack.sh backup`/`restore` was run. There is no daily schedule and no 30-day retention, and the dump is kept on the same host (`./backup` mount). |
| NFR-08 | SHOULD | met | JSON logs with traceId. `http.server.requests` per route. Trace propagation on outgoing calls. |
| NFR-11 | SHOULD | met | All configuration comes from env vars. Certificates are mounted. Nothing host-specific in the image. |
| NFR-12 | SHOULD | met | Q5 states the design load and the scaling, and the docs say which parts hold state. A two-replica run was not done (admitted). |
| NFR-13 | MUST | partly | Q1, Q2 and Q5 are listed as not measured, with a reason. The Q6 limits on complexity and method length are neither measured nor listed (5 methods over 50 lines). |
| SOA-05 | SHOULD | partly | Reads need only the store. Which operations depend on which service is in D23, but the contract marks `dependencyUnavailable` in only 3 places. |

### API (judged on the decided copy, an upstream artefact the build serves)

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | met | `input/cdm/onboarding-be-6b7b9d1.md` sits with the API. |
| API-02 | SHOULD | not met | 62 local schemas. The CDM is Mermaid and cannot be referenced. |
| API-03 | SHOULD | partly | The build has no springdoc. The upstream spec looks generated: `...AllOfDocumentTemplatesInnerAllOfMimeType` names and generator examples. |
| API-10 | SHOULD | partly | `/onboardingStatus` is singular. |
| API-11 | SHOULD | partly | POST `.../eidasAttributes` is used for a fetch. Both POST and PATCH exist on `/documents`. |
| API-15 | SHOULD | met | No British spellings found in the spec. |
| API-19 | SHOULD | met | Sampled. No type-describing names found. |
| API-22 | SHOULD | not met | Generator placeholders such as `description: description` and `2000-01-23T04:56:07`. |
| API-28 | SHOULD | partly | The controllers (submit, approve, reject) are fine. `PATCH /onboardingStatus/{id}` (label) is a document of doubtful kind. |
| API-30 | SHOULD | met | `/resources/{id}` form throughout. |
| API-35 | SHOULD | partly | No Accept header on `deleteParticipant`, `SapClient.assign` and the Keycloak POST, PUT and DELETE calls. |
| API-49 | SHOULD | not met | `info.description` is "OpenAPI definition for the Onboarding component...", not a business purpose. |
| API-50 | SHOULD | met | `id` on every resource. |
| API-51 | SHOULD | partly | `participantId` and `credentialId` on OnboardingRequest are named after the target id, not the relation. |
| API-54 | SHOULD | not met | No `*Id` or `*Code` identifier schema types. |
| API-55 | SHOULD | met | No standard identifier applies. |
| API-58 | SHOULD | met | Sampled. Closed lists use enums. `sort` is a free pattern by nature. |
| API-60 | SHOULD | met | Sampled. Path ids are required. |
| API-62 | MUST | n/a | No Kafka. |
| API-79 | SHOULD | n/a | No topics. |
| API-80 | SHOULD | n/a | No topics. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | partly | `RuleService.parse` is 72 lines. `RequestService.save` is 60 lines and does several things. Three more methods are over 50. |
| CODE-09 | MUST | met | No flag-switched merged methods (`Dependencies.idempotent` and `once` are kept apart). |
| CODE-11 | MUST | not met | Services depend on concrete classes (`ApprovalService` on `RequestService`, `IdpClient`, `SapClient`). Only the repositories are interfaces. |
| CODE-14 | MUST | met | English identifiers. |
| CODE-15 | MUST | met | English comments. |
| CODE-16 | MUST | met | Readable code with decision references. The nested lambdas in `Jobs` are borderline. |
| CODE-17 | MUST | met | Names are descriptive. Short names appear only in lambdas. |
| CODE-20 | MUST | partly | `Dependencies.run` logs only `getSimpleName()` of the cause, so the failing URL and status are lost. |
| CODE-21 | SHOULD | not met | Logback with Logstash, not the Log4J wrapper (D56 decided otherwise). |
| CODE-24 | MUST | partly | Job and dependency failures are logged at WARN. An eIDAS verify failure is logged at INFO with the exception message. |
| CODE-25 | SHOULD | met | ERROR is used only for unexpected 500s, compensation failures, mail exhaustion and an unreadable trust list. |
| CODE-30 | SHOULD | met | traceId and spanId in the MDC. `onboardingRequestId` in business events. |
| CODE-32 | SHOULD | partly | `actorUsername` can be an e-mail address in Keycloak. `EidasDocuments.verify` logs `e.getMessage()`, which can carry a certificate subject. |
| CODE-33 | SHOULD | not met | `ApiException extends RuntimeException`. The shared framework is not used (not available). |
| CODE-34 | MUST | met | One `@RestControllerAdvice`. The filters and entry points write through the same `ProblemWriter`. |
| CODE-35 | MUST | met | The handler maps the component's own, Java and third-party (Spring, Hibernate, JDBC) exceptions. |
| CODE-36 | MUST | met | `ProblemType` enum: code, status and title for each type. |
| CODE-44 | SHOULD | met | The `ProblemType` enum carries the type. |
| CODE-45 | SHOULD | not met | No gateway (E2). The backend is published directly. |
| CODE-46 | SHOULD | met | Resilience4j breaker per dependency. |
| CODE-48 | SHOULD | met | Constructor injection throughout. |
| CODE-50 | SHOULD | met | JSON on stdout. |
| CODE-52 | SHOULD | partly | JSON format, but Logstash default fields rather than the Simpl common format. |
| CODE-54 | MUST | partly | No formatter. Method-size breaches. |
| CODE-55 | SHOULD | not met | No Checkstyle, Spotless, ESLint or Prettier in `pom.xml` or `package.json`. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | No hidden central dependency. |
| ARCH-02 | MUST | met | Others reach the component only through its API. |
| ARCH-04 | SHOULD | met | Six runtime dependencies, each needed. |
| ARCH-05 | SHOULD | met | DTOs hide the entities. |
| ARCH-07 | MUST | partly | The backend is stateless and ShedLock gives one runner per job. There is a single PostgreSQL, no chart, and two replicas were not run. |
| ARCH-08 | SHOULD | partly | EUPL in the spec. No LICENSE in `work/`. |
| ARCH-09 | SHOULD | met | No vendor SDKs. |
| ARCH-11 | SHOULD | met | Generic API. |
| ARCH-13 | SHOULD | partly | The docs describe the stack, not how the component works with participants. |
| ARCH-14 | SHOULD | partly | Compose limits and `MaxRAMPercentage`. No chart resources. |
| ARCH-17 | MUST | partly | No TLS in the stack, data at rest in clear, test secrets in compose. |
| ARCH-18 | MUST | partly | Transactions, FKs and optimistic locking. The `document_ids` text list has no referential integrity. |
| ARCH-19 | MUST | partly | Backup is manual. Single database instance. |
| ARCH-20 | MUST | partly | The retention job deletes data and e-mail is not logged. Names, e-mail and eIDAS values are stored in clear. Usernames are logged. |
| ARCH-22 | SHOULD | not met | No registry or catalogue entry. |
| ARCH-23 | SHOULD | partly | The README exists. `info.description` is technical. |
| ARCH-24 | SHOULD | partly | Own image. No pipeline or chart. |
| ARCH-25 | SHOULD | met | One capability (onboarding). |
| ARCH-26 | SHOULD | met | Own database only. |
| ARCH-27 | SHOULD | not met | No events, by decision D20. |
| ARCH-28 | SHOULD | met | Evaluation runs on a bounded executor. Mail goes through the outbox. |
| ARCH-30 | SHOULD | not met | The database user is a superuser. Keycloak `manage-users` is realm-wide (B1). |
| ARCH-31 | SHOULD | met | The backend validates tokens, roles and input. nginx adds CSP. |
| ARCH-33 | SHOULD | met | Retry with backoff (`Dependencies`). |
| ARCH-34 | SHOULD | met | Breakers (`Dependencies`). |

### DATA (the CDM is an input, the build did not change it)

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | The CDM exists. |
| DATA-02 | SHOULD | not met | No LDM. |
| DATA-03 | SHOULD | not met | No PDM. `V1__schema.sql` only. |
| DATA-04 | SHOULD | met | Business terms. |
| DATA-05 | SHOULD | met | No uuid or audit fields. |
| DATA-06 | SHOULD | met | Relations are associations. |
| DATA-07 | SHOULD | met | Status and type enums are listed. |
| DATA-08 | SHOULD | met | Verb labels. |
| DATA-09 | SHOULD | met | Noun classes. |
| DATA-10 | SHOULD | partly | Attributes have no types at all. |
| DATA-11 | SHOULD | met | No flags. |
| DATA-12 | SHOULD | partly | No date attributes, while the API has creation and last-update dates. |
| DATA-13 | SHOULD | met | Multiplicities at both ends. |
| DATA-14 | SHOULD | met | No DTO classes. |
| DATA-15 | SHOULD | met | No mixing of technical and business concepts. |
| DATA-16 | SHOULD | met | No duplicates. |
| DATA-17 | SHOULD | not met | No LDM. |
| DATA-19 | SHOULD | not met | No LDM. |
| DATA-20 | SHOULD | not met | No LDM. |
| DATA-21 | SHOULD | not met | No LDM. |
| DATA-22 | SHOULD | not met | No PDM. |
| DATA-23 | SHOULD | not met | No PDM. |
| DATA-24 | SHOULD | not met | No PDM. |
| DATA-25 | SHOULD | not met | No PDM, though the migration has 14 indexes. |
| DATA-26 | MUST | not met | MimeType, EidasAttribute and `eidasSignatureVerified` are not in the CDM (D24 and B3 ask for them). |
| DATA-27 | MUST | not met | B3 added a response field without changing the decided OpenAPI. |
| DATA-28 | MUST | partly | `DEVIATIONS.md` mentions B3. `api-notes.md` does not. |
| DATA-29 | MUST | partly | Same input folder, but the CDM is at hash `6b7b9d1` and the API at `1.7.2-decided`. There is no common version. |

### SEC, OPS, OWASP, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | partly | `architecture.md` has a Security section with controls. There is no threat list. |
| SEC-02 | MUST | n/a | The guideline is not available. |
| SEC-07 | SHOULD | met | Keycloak OIDC. `oauth2AuthCode` scheme. JWKS validation. |
| SEC-11 | SHOULD | partly | stdout only. No ELK in the build. |
| SEC-12 | SHOULD | not met | No gateway (E2). |
| SEC-13 | SHOULD | n/a | No Tier 2 operations. |
| SEC-15 | SHOULD | n/a | No agent-to-agent calls. |
| SEC-22 | SHOULD | partly | The backend uses a service account. Keycloak uses a bootstrap `admin` user. No install guidance. |
| SEC-23 | SHOULD | met | Realm roles assigned to users. |
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic test users and data. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17 | SHOULD | n/a | No repository settings in scope. |
| OPS-29 | SHOULD | not met | No chart. |
| OPS-37 | MUST | not met | No pipeline and no lint or format job. |
| OWASP-01 | MUST | partly | Follows from the OWT partials. |
| OWASP-05 | MUST | partly | Controls are listed. No threat model. |
| OWASP-10 | MUST | partly | Denials are logged. Validation failures are not. No monitoring or alerting. |
| UX-01 | MUST | n/a | The guidelines are not available. |

## 3. Disagreements with the build's own documents

- **`QUALITY.md` Q3 "security" and the residual-risk list.** It names only the Keycloak rights (B1). The backend also runs as a PostgreSQL superuser, and the management port is unauthenticated and published on the host. I find ARCH-30 not met and OWT-A02 partly met.
- **`QUALITY.md` (no NFR-05 statement).** Q3 asks for container limits of 1 vCPU and 1 GiB and "bounded resources". Only the backends have limits, and four job queries have none.
- **`QUALITY.md` Q4 "backup and restore tested".** The restore test is real. But Q4 asks for a daily dump, 30-day retention and storage off the database host, and none of these is built. I find NFR-06 partly met, not met in full.
- **`QUALITY.md` Q6.** It reports mutation score and static analysis as not measured. It is silent on the limits of complexity 10 and 50 lines per method, and five methods break the line limit. It also does not mention that there is no linter or formatter (CODE-55, OPS-37).
- **`REUSE.md` "complete".** It lists the catalogue and the libraries but not the capabilities built in-house (route table and authorization, strict body validation, Keycloak admin client, paging and sort parser, PEM parsing, CSV id column). I find REUSE-07 partly met.
- **`REUSE.md` "defence in depth (token checks in the backend plus the UI guard)".** A client-side route guard is not a security layer. The real second layers are nginx CSP and the backend checks. No gateway runs.
- **`DEVIATIONS.md` B3 "additive; no client breaks".** Additive or not, the field is outside the contract and the CDM. That breaks DATA-26, DATA-27 and MACH-03 (contract first). The build treats it as harmless.
- **`architecture.md` "Approve ... If any step fails the earlier steps are undone".** This holds only when compensation itself succeeds. A failed compensation leaves the IdP participant behind with only a log line, and `QUALITY.md` admits the path is untested.
- **Where I agree:**
  - The JSON handling (Jackson tree, no coercion) and the eIDAS check with DSS are sound.
  - The resilience design matches D23.
  - Error handling is uniform.
  - The Schemathesis result (42/42 operations, no 5xx) supports MACH-03 apart from B3.

## 4. Findings for the next run

1. **Decisions: add a "least privilege in the stack" decision.** It should cover a non-superuser application database role (owner role for Flyway, DML role for the app), management-port exposure (internal only, or a token on `/metrics`) and Keycloak scoping. Make the D72 setup part of the realm import so B1 cannot recur.
2. **Rules or brief: forbid response fields outside the decided contract.** If the build needs a new field, it should write a contract diff and a CDM change in the build output, not only a line in `DEVIATIONS.md`. Add a step-70 check that diffs served responses against the decided OpenAPI schemas (Schemathesis with `additionalProperties: false` on responses).
3. **Brief for step 50: every repository query used by a job must take a `Pageable` or a limit.** Every compose service gets `cpus` and `mem_limit`. Add a mechanical check: grep for `List<` repository methods without `Pageable`, and compose services without limits.
4. **REUSE-07 template: add a mandatory section "Built in-house".** One row per own mechanism (routing, authorization, validation, admin clients, persistence formats), with the library that could have done it. Name candidates the builder should consider first: Bean Validation or an OpenAPI request validator, keycloak-admin-client, `CertificateFactory.generateCertificates`, a join table or `uuid[]` instead of a CSV column.
5. **Q4 and NFR-06: say whether the factory must build the schedule and retention.** For example, a cron sidecar with a 30-day prune and a backup target outside the database container, or whether "restore tested" is enough for a local build.
6. **Q6: require a linter and formatter (Spotless or Checkstyle, ESLint plus Prettier) and a method-size report as a finish-line item,** so CODE-55, OPS-37 and the Q6 limits are measured, not silent.
7. **Saga compensation (D70): decide on durable compensation.** Write a compensation row to the outbox in the same transaction and retry it with a job, rather than log-and-forget. Require a test of the compensation path.
8. **Retention job (D13): decide the order and atomicity.** For example, mark the request, delete the account, then delete the request, with a resumable marker the way `account_deletion` already works.
9. **CODE-11 vs Spring idiom.** Either relax CODE-11 to "collaborators across bounded areas (clients, ports) behind interfaces", or tell the builder to add ports for the outgoing clients. As written, every Spring service fails it.
10. **DATA rules: decide whether the factory delivers an LDM and PDM.** If yes, ask for a Mermaid class diagram generated from or checked against `V1__schema.sql`. If no, mark DATA-17 to DATA-25 not applicable for factory builds, so they stop counting as failures.
11. **Upstream contract quality (API-22, API-49, API-54).** Feed these back to the spec owners as contract defects. The factory cannot fix them without changing the decided copy.
12. **Logging: decide whether `actorUsername` is personal data** (Keycloak can use e-mail as username) and whether exception messages from DSS may be logged. Tighten D29 accordingly.
