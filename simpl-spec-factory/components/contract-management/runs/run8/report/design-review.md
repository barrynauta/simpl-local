# Design review

**Sat 19 Dec 2026, 23:10 CET.** This review is from reading the code only. Nothing was built, run or changed. Decisions (D, E, Q) are cited where they explain a gap, but each verdict is against the rule text.

Path shorthands: `CM` = `contract-manager/src/main/java/eu/simpl/contract/manager`, `UI` = the same for `contract-ui`, `CO` = `common/src/main/java/eu/simpl/contract/common`, `OA` = `contract-manager/src/main/resources/openapi/openapi.yaml`.

## 1. In short

**Rules reviewed: 155.**

| Level | met | partly | not met | not applicable | total |
|---|---|---|---|---|---|
| MUST | 14 | 28 | 11 | 1 | 54 |
| SHOULD | 36 | 28 | 26 | 11 | 101 |

| Prefix | rules | met | partly | not met | n/a |
|---|---|---|---|---|---|
| DDD | 2 | 0 | 2 | 0 | 0 |
| MACH | 6 | 4 | 2 | 0 | 0 |
| MSV | 5 | 1 | 4 | 0 | 0 |
| OWT | 6 | 1 | 3 | 2 | 0 |
| OWA | 1 | 0 | 0 | 1 | 0 |
| REUSE | 8 | 3 | 5 | 0 | 0 |
| NFR | 6 | 1 | 4 | 1 | 0 |
| SOA | 1 | 0 | 1 | 0 | 0 |
| API | 21 | 10 | 3 | 7 | 1 |
| CODE | 25 | 9 | 10 | 4 | 2 |
| ARCH | 25 | 10 | 12 | 3 | 0 |
| DATA | 28 | 7 | 5 | 15 | 1 |
| SEC | 10 | 2 | 2 | 2 | 4 |
| OPS | 6 | 2 | 0 | 1 | 3 |
| OWASP | 3 | 0 | 2 | 1 | 0 |
| UX | 1 | 0 | 0 | 0 | 1 |
| SIMPL | 1 | 0 | 1 | 0 | 0 |

**Five most important findings**

1. **Provider signing can be lost.** The validation result is committed first. Signing is then started outside that transaction (`CM/service/ValidationService.java:101-102`). If the process stops there, or an unexpected exception occurs, the VALIDATE task runs again, returns early at line 92, and is marked done (`TaskWorker.java:125-127`). No signing task exists. The record stays FINALIZING until the 8-day timeout ends it.
2. **Background tasks can run twice.** Up to 500 claimed tasks wait for 4 workers, but the claim lease is 90 s (`ManagerConfiguration.java:226-227`, `tasks.lease`). Under backlog, leased tasks are claimed again. This can send duplicate notifications and issue duplicate credentials. `CallerRunsPolicy` also runs work on the scheduler thread, which by default is shared with the timeout job.
3. **The published contract does not match the answers.** The code returns `resourceDescriptionId` (`CM/api/Views.java:36`), while `OA` declares `assetId`. The response schema also omits `offerStatus`, `expirationDate`, `createdDate` and the signature dates. The schemas are open objects with no required item fields, so schema checks would not catch it.
4. **The recovery claim does not hold.** There is a WAL archive but no base backup, so point-in-time recovery is impossible; `pg_dump` files cannot be rolled forward. The archive is also on the data volume (`docker-compose.yml:51`). A failed MinIO copy silently becomes an empty folder (`ops/backup.sh:16`).
5. **Credentials and access are too broad.** The services use the PostgreSQL superuser and the MinIO root account (`docker-compose.yml:47, 97-98`). The counter-party calls in with the connector's key, which opens every connector operation. Outgoing `UI_API_KEY`, the UI's manager key and the MinIO keys default to empty, with no start-up check.

## 2. Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | A glossary exists only in `input/decisions/glossary.md`; none is delivered with the build. |
| DDD-14 | MUST | partly | Connector terms stay on connector operations (D4), but the user API mixes `resourceDescriptionId` (code) and `assetId` (`OA`). |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Two jars, two Dockerfiles, two databases; only compose start order links them. |
| MACH-02 | MUST | met | HTTP and Kafka only; no cross-database access in code. |
| MACH-03 | MUST | partly | Operations are declared, but response shapes drift from `OA` (finding 3). |
| MACH-06 | SHOULD | met | State is in PostgreSQL and MinIO; only breakers are in memory. |
| MACH-07 | MUST | met | `application.yaml` takes values from the environment, no secret defaults; `test.env` holds test strings only. |
| MACH-09 | SHOULD | partly | Graceful shutdown is set, but `taskExecutor` does not await running tasks, and fixed host ports block scaling in compose. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | partly | Separate databases, but one superuser for both, so nothing enforces ownership. |
| MSV-04 | MUST | met | Inbound lifecycle messages are deduplicated on a primary key in the same transaction (`LifecycleService.receive`). |
| MSV-06 | MUST | partly | Timeouts exist everywhere. Email, directory lookup and synchronous calls have no retry. |
| MSV-09 | MUST | partly | Header, MDC, outbox and `ce_correlationid` carry it; both timeout jobs run without one. |
| MSV-10 | SHOULD | partly | JSON logs and Prometheus exist; no metric for outbox backlog or FAILED tasks (`countPending` is never used). |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | Errors are clean and there is no CORS; `/actuator/prometheus` is public on the API port (`ManagerConfiguration.java:47`). |
| OWT-A04 | MUST | not met | HTTP, PLAINTEXT Kafka, no database TLS or at-rest encryption setting. E1 assumes TLS in front for inbound only. |
| OWT-A07 | MUST | partly | Signature, issuer, audience and expiry are checked (`CO/CommonConfiguration.java`); no limit on repeated API key or token failures. |
| OWT-A08 | MUST | met | VC trust, status and signature are checked, file type is detected, JSON is read as a tree. |
| OWT-A09 | MUST | partly | Refusals are logged without the caller; uploads and lifecycle actions do not record who did them; no alert rule. |
| OWT-A10 | MUST | not met | Lost signing (finding 1). Accept can leave wallet and connector updated while the record save fails (`OfferDecisionService.java:67-85`). |
| OWA-API8 | SHOULD | not met | `OA` states no TLS, origin or security header rules; server URL is `http://localhost`. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | Token checks use Nimbus. Authentication flow, route authorisation and API key gate are hand built (`CO/GateFilter.java:33`), not Spring Security's filter chain. |
| REUSE-02 | SHOULD | partly | Jackson, jsoup and Tika are used; query strings and path templates are split by hand (`GateFilter.checkQuery`, `Route.matchesPath`). |
| REUSE-03 | SHOULD | partly | Own task queue, scheduler lock, health endpoint and log formatter, where Spring Kafka retry, ShedLock, Actuator and Boot structured formats exist. The outbox itself is reasonable. |
| REUSE-04 | MUST | met | OpenAPI, AsyncAPI, CloudEvents binary mode, RFC 9457, OIDC JWT. |
| REUSE-05 | SHOULD | partly | `simpl-http-client` has a recorded reason; the catalogue's `participant-common` libraries are not mentioned. |
| REUSE-06 | SHOULD | met | Outbox, circuit breaker, idempotent receiver and lock are named; no over-engineering found. |
| REUSE-07 | MUST | partly | `REUSE.md` exists, but claims "saga with compensation" with no compensation code, and omits the own validation and route layer. |
| REUSE-09 | SHOULD | met | Extension points only (filter, `StructuredLogFormatter`); no copied library code. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Limits and pools are set. Neighbour bodies are read unbounded (`CO/Neighbour.java:88`); FAILED tasks and `lifecycle_message` are never purged; uploads and pages of up to 100 MiB of `humanReadable` sit in heap. |
| NFR-06 | MUST | not met | Targets are written down, but the backup design cannot meet the RPO as claimed, and restore into an empty database with read-back is not shown (finding 4). |
| NFR-08 | SHOULD | partly | Per-route metrics, correlation id and tracing exist; no breaker or queue metrics. |
| NFR-11 | SHOULD | met | Pinned images, non-root, environment only. |
| NFR-12 | SHOULD | partly | `QUALITY.md` gives rates and statelessness; data volume and users only in passing, no capacity statement per state holder. |
| NFR-13 | MUST | partly | Most targets are measured or listed; two-replica scaling and the Q4 restore check are not properly covered. |
| SOA-05 | SHOULD | partly | Local reads survive neighbour outages; the contract mostly gives a generic "dependency failure" 500, not which operation needs what. |

### API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM is delivered with the OpenAPI or AsyncAPI files. |
| API-02 | SHOULD | not met | New operations use inline schemas with YAML anchors, no named CDM types. |
| API-03 | SHOULD | met | `tools/gen_openapi.py` derives from the input specs and decisions, not from code. |
| API-10 | SHOULD | met | `usageContracts`, `agreements`, `contractOffers`, `contractClauseDocuments`. |
| API-11 | SHOULD | partly | `POST /agreements/search` is a read; PATCH with no body acts as a command (inherited contract). |
| API-15 | SHOULD | met | American spelling in property names. |
| API-19 | SHOULD | met | Business names throughout. |
| API-22 | SHOULD | partly | New operations have almost no examples. |
| API-28 | SHOULD | met | Documents, collections and controllers are distinguishable. |
| API-30 | SHOULD | met | `/usageContracts/{contractNegotiationId}`. |
| API-35 | SHOULD | met | `Neighbour.exchange` sets `Accept: application/json`. |
| API-49 | SHOULD | partly | Description speaks of connector interaction only, not user, lifecycle or document functions. |
| API-50 | SHOULD | not met | Own identifier is `contractNegotiationId`, not `id` (D2). |
| API-51 | SHOULD | not met | `consumerId`, `providerId`, `assetId`. |
| API-54 | SHOULD | not met | Identifier types are inline strings, not `...Id` types. |
| API-55 | SHOULD | met | Domain identifier names are used. |
| API-58 | SHOULD | not met | `lifecycleStatus` and `processStatus` query parameters and several response statuses are plain strings. |
| API-60 | SHOULD | met | Path parameters are `required: true` (sampled). |
| API-62 | MUST | met | `asyncapi.yaml` ships with the only Kafka publisher. |
| API-79 | SHOULD | not met | Topic `notifications` has no publisher namespace (D20). |
| API-80 | SHOULD | not applicable | Deployment matter; the name is configurable (`NOTIFICATION_TOPIC`). |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | partly | Mostly small; `existenceCheck` registers, terminates and notifies, `GateFilter.checkQuery` does several jobs. |
| CODE-09 | MUST | met | Acting and counter-party transitions stay separate (`LifecycleRules`). |
| CODE-11 | MUST | not met | Services and controllers depend on concrete classes; no ports or interfaces. |
| CODE-14 | MUST | met | English. |
| CODE-15 | MUST | met | English. |
| CODE-16 | MUST | partly | `UsageContract` has public mutable fields and establishment transitions are spread over four services. |
| CODE-17 | MUST | met | Names are clear. |
| CODE-20 | MUST | partly | Good context, but no actor, and non-OK neighbour statuses are often dropped (`CredentialSteps.jsonCall`). |
| CODE-21 | SHOULD | not met | Logback with own formatter, not the Log4J wrapper. |
| CODE-24 | MUST | partly | One dependency failure is logged at ERROR twice (service, then `ProblemWriter`). |
| CODE-25 | SHOULD | partly | Expected neighbour outages are ERROR. |
| CODE-30 | SHOULD | partly | Negotiation and correlation ids present; job logs lack a correlation id. |
| CODE-32 | SHOULD | met | No email, token or credential in log statements seen. |
| CODE-33 | SHOULD | not met | Own `ApiException`, not the shared hierarchy. |
| CODE-34 | MUST | met | One advice and one problem writer. |
| CODE-35 | MUST | met | `NeighbourFailure`, Jackson, data access and catch-all are covered. |
| CODE-36 | MUST | met | Each maps to a status and fixed text. |
| CODE-44 | SHOULD | partly | `ProblemType` enum for status; details are free strings. |
| CODE-45 | SHOULD | not applicable | Gateway is deployment (E8); the build ships no route configuration. |
| CODE-46 | SHOULD | partly | HTTP neighbours have breakers; Kafka and MinIO do not. |
| CODE-48 | SHOULD | met | Constructor injection. |
| CODE-50 | SHOULD | not applicable | stdout logs; collection is deployment. |
| CODE-52 | SHOULD | not met | Own field set in `CO/JsonLogFormatter`. |
| CODE-54 | MUST | partly | Formatting is enforced; complexity and method length are unchecked. |
| CODE-55 | SHOULD | partly | Spotless for Java; nothing for the Python stubs and tools. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | Each participant runs its own pair; counter-party is a peer. |
| ARCH-02 | MUST | met | Neighbours are URLs behind published calls. |
| ARCH-04 | SHOULD | met | Each runtime dependency serves a flow. |
| ARCH-05 | SHOULD | met | No storage or framework detail in responses. |
| ARCH-07 | MUST | partly | Code supports replicas; compose has one of each, no restart policy, topic with 1 partition and 1 replica (`ManagerConfiguration.java:202-203`). Not run with two. |
| ARCH-08 | SHOULD | partly | EUPL stated in the specs; no LICENSE file in the build. |
| ARCH-09 | SHOULD | met | No cloud SDKs; S3 through the MinIO client. |
| ARCH-11 | SHOULD | met | Paged, filterable APIs. |
| ARCH-13 | SHOULD | partly | Docs list protocols briefly; the connector notification payloads are not contracted. |
| ARCH-14 | SHOULD | met | CPU and memory limits, `MaxRAMPercentage`. |
| ARCH-17 | MUST | not met | No transport or storage encryption; broad accounts. |
| ARCH-18 | MUST | partly | Versioned updates; two validations for the same consumer and asset can both pass, no constraint (`ValidationService.java:125`). |
| ARCH-19 | MUST | partly | Single instances; backup gaps (finding 4). |
| ARCH-20 | MUST | partly | Logs are clean; no retention or erasure, personal data in Kafka unencrypted. |
| ARCH-22 | SHOULD | not met | No registration or catalogue descriptor. |
| ARCH-23 | SHOULD | met | `info.description` and README. |
| ARCH-24 | SHOULD | partly | Own image each; no pipeline or Helm chart. |
| ARCH-25 | SHOULD | met | Contract management, and offer presentation. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | partly | Only the email is an event; the rest are HTTP callbacks. |
| ARCH-28 | SHOULD | partly | Outbox for callbacks and validation; accept runs five calls synchronously (D14). |
| ARCH-30 | SHOULD | not met | Superuser, MinIO root, shared connector and counter-party key. |
| ARCH-31 | SHOULD | partly | Service layer only; no network or gateway control delivered. |
| ARCH-33 | SHOULD | partly | Outbox retries for callbacks and signing; validation failures and email are not retried. |
| ARCH-34 | SHOULD | partly | Resilience4j on HTTP neighbours only. |

### DATA

DATA-04 to DATA-16 are judged on the input CDMs (`input/cdm/contract-manager-be.md`, `contract-ui-be.md`), because the build delivers none.

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | partly | Input CDM exists but lacks usage contract states, documents and lifecycle (D34). |
| DATA-02 | SHOULD | not met | No LDM. |
| DATA-03 | SHOULD | not met | No PDM; only Flyway SQL. |
| DATA-04 | SHOULD | met | Business entities. |
| DATA-05 | SHOULD | not met | `contractAgreementId: UUID PK`. |
| DATA-06 | SHOULD | not met | `assetId`, `providerId`, `consumerId` as attributes. |
| DATA-07 | SHOULD | not met | Status types with no listed values. |
| DATA-08 | SHOULD | met | Verb labels. |
| DATA-09 | SHOULD | met | Noun class names. |
| DATA-10 | SHOULD | partly | `String`, `UUID`, `DateTime`. |
| DATA-11 | SHOULD | met | No boolean flags. |
| DATA-12 | SHOULD | met | Signature and validity dates are business events. |
| DATA-13 | SHOULD | met | Multiplicities at both ends. |
| DATA-14 | SHOULD | met | No DTO classes. |
| DATA-15 | SHOULD | partly | Credential and `humanReadableData` details mixed in. |
| DATA-16 | SHOULD | not met | Identifiers repeat the associations. |
| DATA-17 | SHOULD | not met | No LDM. |
| DATA-19 | SHOULD | not met | No LDM. |
| DATA-20 | SHOULD | not met | No LDM. |
| DATA-21 | SHOULD | not applicable | No many-to-many association found. |
| DATA-22 | SHOULD | not met | No PDM. |
| DATA-23 | SHOULD | not met | No PDM. |
| DATA-24 | SHOULD | not met | No PDM; the SQL also has no foreign keys. |
| DATA-25 | SHOULD | not met | No PDM, though the SQL has indexes. |
| DATA-26 | MUST | not met | New concepts and states, CDM unchanged. |
| DATA-27 | MUST | partly | `OA` updated but drifts from the code. |
| DATA-28 | MUST | partly | Docs describe the changes but not against a model. |
| DATA-29 | MUST | not met | No CDM in the build's source. |

### SEC, OPS, OWASP, UX, SIMPL

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | partly | Security decisions were designed in; no threat model. |
| SEC-02 | MUST | partly | Parameterised SQL and input checks; conformance to the named guideline cannot be shown. |
| SEC-07 | SHOULD | met | Keycloak OIDC. |
| SEC-11 | SHOULD | not applicable | ELK wiring is deployment. |
| SEC-12 | SHOULD | not applicable | Gateway is deployment (E8); the service also checks roles itself. |
| SEC-13 | SHOULD | not applicable | Same. |
| SEC-15 | SHOULD | not met | Plain `RestClient`, no mTLS; reason recorded. |
| SEC-22 | SHOULD | not applicable | No agent administration here. |
| SEC-23 | SHOULD | met | Realm roles assigned to users. |
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic test data. |
| OPS-03 | SHOULD | not applicable | No production data. |
| OPS-17 | SHOULD | not applicable | Repository setting, not visible. |
| OPS-29 | SHOULD | not applicable | No chart in this build. |
| OPS-37 | MUST | not met | No pipeline. |
| OWASP-01 | MUST | partly | See the OWT rows. |
| OWASP-05 | MUST | not met | No threat model. |
| OWASP-10 | MUST | partly | 401 and 403 logged; validation failures at INFO; no monitoring rule. |
| UX-01 | MUST | not applicable | No user interface (D1). |
| SEC-X01 | MUST | not met | Only the counter-party key is checked at start-up (`ManagerConfiguration.java:164` area). `UI_API_KEY`, the UI's manager key and MinIO keys default to empty (`application.yaml`). |
| SIMPL-S01 | MUST | partly | Own outgoing counter-party key (D65), but one key for all, and inbound uses the connector key. |

## 3. Disagreements with the build's own documents

The build does not give a verdict per rule, so these are disagreements with its claims.

| Document says | What the code shows |
|---|---|
| `QUALITY.md` Q4 "met", RPO well under 1 h | WAL without a base backup gives no point-in-time recovery. The restore ran over an existing database; a green smoke test does not show old data came back. |
| `QUALITY.md:29` Kafka: "task retries" | **False.** `EmailNotifier` catches every publish error (lines 157-159), and the task is then marked done. The email is lost. |
| `QUALITY.md` resilience table: background retries for directory and UI backend | The directory lookup is never retried. The UI backend call at offer receipt is not a background task. |
| `QUALITY.md` Q3 task pool "bounded", Q5 replicas safe by design | Bounded, but the 500-task queue against a 90 s lease allows double execution on one replica. |
| `REUSE.md:13` "saga with compensation" | No compensating action exists. |
| `REUSE.md` "Spring Security OAuth2 JOSE" plus "role and key checks" | Accurate but understated: the whole security gate is own code, and no reason is given for not using Spring Security. |
| `DEVIATIONS.md:16` some views return `null` | I found no such view; `Views.put` drops nulls. The entry looks stale or wrong. |
| `DEVIATIONS.md` as a whole | Missing: no CDM, LDM or PDM, no threat model, no pipeline, log format and framework, shared exception hierarchy, contract drift. |
| `docs/architecture.md`: "no half-done change" style flow description | The Provider signing hand-over and the Consumer accept chain can both be left half done. |
| `docs/README.md`: API notes say contracts "apply the decisions" | `resourceDescriptionId` (D4, glossary) is in the code but not in the contract. |

Also not mentioned anywhere: the upload answer returns a `documentReference` (`DocumentController.java:40`) to a GET operation that does not exist.

## 4. Findings for the next run

**Briefs**
- Require every "do after commit" step to be an outbox row written in that same commit. Ask for a crash test between each commit and the next step.
- Require the task lease to exceed the worst queue wait: claim only as many tasks as there are free workers.
- Require a contract test with `additionalProperties: false` on responses, so extra or renamed fields fail.
- Require `QUALITY.md` to cite a test or log line for each behaviour claim.
- Require a backup test that restores into empty volumes and reads back a named contract and document.

**Decisions**
- Say what happens to the email when Kafka or the directory is down. D20 currently allows silent loss.
- Give the counter-party its own inbound key now.
- Say which account each service uses for PostgreSQL and MinIO.
- Say which audit fields (user or key name) every state change must log.
- Say whether CDM, LDM, PDM and threat model are build outputs. If not, take those rules out of step 70.

**Rules and catalogue**
- Mark deployment-only rules (SEC-11 to 13, CODE-45, CODE-50, OPS-17, OPS-29) so they are not reviewed on a component build.
- CODE-11 needs a narrower wording (interfaces at external boundaries), or it pushes towards over-engineering.
- API-50 and API-51 clash with the inherited contracts and glossary. Record one standing exception.
- Make the reuse catalogue say whether Spring Security, ShedLock and Actuator are the expected defaults.
- Provide the Log4J wrapper, the exception framework and `simpl-http-client` to the build, or waive those rules.
