# Design review

**Sun 20 Dec 2026, 19:16:25 CET.** All findings come from reading the code. I ran no build, test or stack, and changed nothing. I did not check `TRACEABILITY.md` row by row.

Paths are under `work/`. `CM` is `contract-manager/src/main/java/eu/simpl/contract/manager`. `UI` is the matching `contract-ui` path. `C` is `common/src/main/java/eu/simpl/contract/common`.

## 1. In short

155 rules reviewed (step 70, check `review`).

| Level | Met | Partly | Not met | Not applicable | Total |
|---|---|---|---|---|---|
| MUST | 19 | 24 | 10 | 1 | 54 |
| SHOULD | 30 | 25 | 15 | 31 | 101 |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| DDD | 1 | 0 | 1 | 0 |
| MACH | 5 | 1 | 0 | 0 |
| MSV | 2 | 3 | 0 | 0 |
| OWT | 2 | 3 | 1 | 0 |
| OWA | 0 | 1 | 0 | 0 |
| REUSE | 3 | 5 | 0 | 0 |
| NFR | 1 | 2 | 3 | 0 |
| SOA | 0 | 1 | 0 | 0 |
| API | 8 | 3 | 7 | 3 |
| CODE | 10 | 10 | 3 | 2 |
| ARCH | 11 | 12 | 1 | 1 |
| DATA | 1 | 2 | 6 | 19 |
| SEC | 3 | 3 | 1 | 3 |
| OPS | 2 | 0 | 1 | 3 |
| OWASP | 0 | 2 | 1 | 0 |
| UX | 0 | 0 | 0 | 1 |
| SIMPL | 0 | 1 | 0 | 0 |

**Five most important findings**

1. **A terminated usage contract can come back to life.**
   - `CM/service/VerificationService.java:210` checks only that the validation result is still PENDING. On the Consumer side, line 241 then sets FINALIZED and ACTIVE.
   - `PATCH .../status TERMINATED` (`EstablishmentService.java:203-207`) and the timeout job do not clear PENDING.
   - `DecisionService.java:78-81` has the same flaw. Accept re-reads the record and overwrites it without checking its state, so a TERMINATED that arrived during the five calls is lost.
2. **Follow-up states can get stuck or be lost.**
   - The UI backend commits after the Contract Manager. If that commit or the answer is lost, every later try gets 409 (`UI/service/OfferService.java:78-96`). The offer stays CREATED, and the timeout job retries it forever.
   - The email task is deleted before Kafka acknowledges (`CM/service/TaskWorker.java:152-154`, `EmailNotifier.java:74`). A failed publish or directory lookup is never retried.
3. **Memory is not bounded.**
   - List queries load every column, including `human_readable` and three credentials, for up to 100 rows (`UsageContractStore.java:136`, `:161`).
   - The UI list returns up to 100 terms of 1 MiB each.
   - `findActive` (`:80-94`) has no LIMIT.
   - With a 1 GiB container and `ExitOnOutOfMemoryError`, one large page can stop the service.
4. **Problems cannot be diagnosed from the logs.**
   - Successful state changes (offer created, accept, validation result, suspend, terminate, upload) are not logged.
   - Most dependency failures drop their cause, for example in lifecycle actions, offer receipt, validation, Provider signing and notification retries.
5. **Least privilege and integrity gaps.**
   - The counter-party's inbound route needs the connector key (`ManagerRoutes.java:68`). That key also allows create, issue and verifications.
   - The D47 "one active contract" check runs outside a transaction and ignores validated but unsigned records (`VerificationService.java:155`, `UsageContractStore.java:102`). Two parallel negotiations can both be signed.

## 2. Verdicts

### DDD, MACH, MSV, SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | not met | No glossary file in `work/`. |
| DDD-14 | MUST | met | `assetId` becomes `resourceDescriptionId` only in `CM/web/Views.java`. Connector operations keep connector terms (D4). |
| MACH-01 | SHOULD | met | Separate jar and image per module (`Dockerfile`). Runtime calls go both ways between the two services. |
| MACH-02 | MUST | met | HTTP and Kafka only. Two databases (`postgres/init.sh`). |
| MACH-03 | MUST | partly | The connector callback `POST /notifications/{id}` with seven types is in no OpenAPI or AsyncAPI file. Only `docs/api-notes.md` describes it. |
| MACH-06 | SHOULD | met | State is in PostgreSQL and MinIO. Only breaker state and one flag are in memory. |
| MACH-07 | MUST | met | `application.yml` placeholders with empty secret defaults. |
| MACH-09 | SHOULD | met | Graceful shutdown 25 s, grace period 30 s. `TaskWorker.shutdown()` (`:230`) has no `@PreDestroy`, so it appears never to be called. |
| MSV-02 | MUST | met | One database and user per service. |
| MSV-04 | MUST | met | `processed_message` dedupes inbound lifecycle messages. There are no Kafka consumers. |
| MSV-06 | MUST | partly | Timeouts and breakers exist. No retry for email. No database query timeout. UI copy can stick (finding 2). |
| MSV-09 | MUST | partly | Stored with tasks and sent on calls. Missing in scheduled jobs, timeout-job notifications and the Kafka callback thread. |
| MSV-10 | SHOULD | partly | ECS JSON and Prometheus exist. Business events are not logged (finding 4). |
| SOA-05 | SHOULD | partly | UI reads work without the Contract Manager. The OpenAPI files do not consistently say which operations need a neighbour. |

### OWT, OWA, SEC, OWASP, SIMPL, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Only health and prometheus exposed, prometheus behind a key. Fixed 500 text. No CORS. |
| OWT-A04 | MUST | partly | Plain HTTP, PLAINTEXT Kafka, no TLS enforced on outgoing URLs, no encryption at rest. Keys are not in code. |
| OWT-A07 | MUST | partly | Signature, issuer and audience checked (`C/security/JwtTokenAuthenticator.java`). A missing `exp` is, as far as I know, accepted by this validator. API key failures are not limited. |
| OWT-A08 | MUST | met | Credentials read as trees, checked by the Signer Service. Hashes and upload types checked. |
| OWT-A09 | MUST | partly | 401 and 403 logged at WARN. Administrative changes are not logged. No alert rule. |
| OWT-A10 | MUST | not met | Findings 1 and 2: state checks missing at commit, and half-done changes remain. |
| OWA-API8 | SHOULD | partly | `nosniff` and `no-store` set. No TLS or header statement in the API, no HSTS. |
| SEC-01 | MUST | met | D26 to D31, D65 and D66 are visible in the code. |
| SEC-02 | MUST | partly | Parameterised SQL and validation. The guideline itself is not in the inputs. |
| SEC-07 | SHOULD | met | Keycloak OIDC tokens. |
| SEC-11 | SHOULD | partly | Structured stdout only. |
| SEC-12 | SHOULD | n/a | No gateway in the build (recorded in `REUSE.md`). |
| SEC-13 | SHOULD | n/a | Same. |
| SEC-15 | SHOULD | not met | No mTLS client (`C/client/NeighbourClientFactory.java`). |
| SEC-22 | SHOULD | n/a | No agent administration in scope. |
| SEC-23 | SHOULD | met | Realm roles assigned to users. No direct rights. |
| SEC-X01 | MUST | partly | Counter-party key checked at start (`ManagerConfiguration.java`). `UI_API_KEY` may be blank or equal an inbound key. |
| OWASP-01 | MUST | partly | Injection and access control are handled. Transport, integrity and logging gaps remain. |
| OWASP-05 | MUST | not met | No threat model in `work/`. |
| OWASP-10 | MUST | partly | Denials logged. Validation failures logged without the field. No monitoring rule. |
| SIMPL-S01 | MUST | partly | One `COUNTERPARTY_API_KEY` and one URL, not per counter-party. Inbound uses the connector key. |
| UX-01 | MUST | n/a | No user interface. |

### REUSE and NFR

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | JWT and hashing use libraries. API key authentication, bearer handling and authorisation are an own `GateFilter`, not Spring Security. |
| REUSE-02 | SHOULD | met | Jackson, jsoup, Tika, JDK date and ZIP classes. |
| REUSE-03 | SHOULD | partly | Own task queue, retry and back-off (`TaskWorker`, `TaskStore`). |
| REUSE-04 | MUST | partly | RFC 9457 and CloudEvents are used. Connector notifications and lifecycle messages use own envelopes (D13, D22). |
| REUSE-05 | SHOULD | met | Every catalogue entry has a row and a reason. |
| REUSE-06 | SHOULD | partly | Outbox, breakers and scheduler lock are real. "Saga" has no compensation. The outbox does not cover the Kafka acknowledgement. |
| REUSE-07 | MUST | partly | `REUSE.md` omits the own gate, route table, JSON validation, problem writer and task retry. |
| REUSE-09 | SHOULD | met | No framework code copied or forked. `HealthForwardFilter` could be actuator configuration. |
| NFR-05 | SHOULD | not met | Finding 3. Also `processed_message` is never purged. Uploads are held as `byte[]` with 50 threads. Containers do have limits. |
| NFR-06 | MUST | not met | `QUALITY.md` states no availability, RTO or RPO. Restore not tested. The manual procedure covers only `contract_manager`. |
| NFR-08 | SHOULD | partly | Correlation id, metrics and `traceparent` exist, with the gaps of MSV-09 and MSV-10. |
| NFR-11 | SHOULD | met | Environment variables only, no host paths. |
| NFR-12 | SHOULD | not met | No users, request rate or data volume stated in `work/`. |
| NFR-13 | MUST | partly | Q1 and Q2 listed as not measured. Q3 memory behaviour and the Q4 availability target are not covered. |

### API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM delivered with the three definitions. |
| API-02 | SHOULD | not met | `components.schemas` holds only `Problem`. Business types are inline. |
| API-03 | SHOULD | not met | The served files are generated by `tools/openapi_v2.py`. |
| API-10 | SHOULD | met | Plural collections. `reporting` is a grouping segment. |
| API-11 | SHOULD | partly | `PUT /verifications` triggers a process and does not replace a resource. |
| API-15 | SHOULD | met | American spelling. |
| API-19 | SHOULD | met | Business names. |
| API-22 | SHOULD | n/a | No example values at all. |
| API-28 | SHOULD | met | `create`, `issue`, `accept` and `search` act as controllers. |
| API-30 | SHOULD | met | `/resources/{id}` pattern. |
| API-35 | SHOULD | met | `NeighbourClient.send` sets Accept. |
| API-49 | SHOULD | partly | The UI description ("UI for contract and billing module") states little purpose. |
| API-50 | SHOULD | not met | `contractAgreementId`, `documentId` instead of `id`. |
| API-51 | SHOULD | not met | `providerId`, `consumerId`, `resourceDescriptionId`. |
| API-54 | SHOULD | not met | No named identifier types. |
| API-55 | SHOULD | n/a | No standardised identifier applies, as far as I can see. |
| API-58 | SHOULD | partly | The `processStatus` query parameter has no enum (`openapi.yaml:1102-1106`), though the code accepts only enum values. |
| API-60 | SHOULD | met | Path parameters marked required. |
| API-62 | MUST | met | `asyncapi.yaml` present. |
| API-79 | SHOULD | not met | Topic `notifications` carries no publisher namespace (D20, E4). |
| API-80 | SHOULD | n/a | No shared cluster. The topic is configurable. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | met | Methods are mostly one business step. |
| CODE-09 | MUST | met | `LifecycleRules.act` and `receive` kept apart. |
| CODE-11 | MUST | partly | Services depend on concrete stores. Two controllers call stores directly. |
| CODE-14 | MUST | met | English. |
| CODE-15 | MUST | met | English. |
| CODE-16 | MUST | partly | Public mutable fields, 35-column positional mapping, stray 1.0.0 `openapi.yaml` under `UI` Java sources. |
| CODE-17 | MUST | partly | Many one-letter names (`c`, `r`, `f`, `v`). |
| CODE-20 | MUST | not met | Finding 4. |
| CODE-21 | SHOULD | not met | Spring Boot ECS format, not the Log4J wrapper. |
| CODE-24 | MUST | partly | Expected outages are ERROR, and accept failures log ERROR twice. |
| CODE-25 | SHOULD | partly | Same, and "no email recipient" is ERROR. |
| CODE-30 | SHOULD | partly | Good context where lines exist. Missing in several paths. |
| CODE-32 | SHOULD | met | Ids only. |
| CODE-33 | SHOULD | not met | Own `ApiException`. No shared hierarchy used. |
| CODE-34 | MUST | met | One advice and one problem writer. |
| CODE-35 | MUST | met | `C/web/GlobalExceptionHandler.java` covers all three kinds. |
| CODE-36 | MUST | met | Each path ends in a defined problem message. |
| CODE-44 | SHOULD | partly | `ProblemType` enum, but details are free text. |
| CODE-45 | SHOULD | n/a | No gateway in the build. |
| CODE-46 | SHOULD | met | Resilience4j on all neighbour HTTP calls. Not on MinIO or Kafka. |
| CODE-48 | SHOULD | met | Spring injection. |
| CODE-50 | SHOULD | n/a | Log collection is a deployment matter. |
| CODE-52 | SHOULD | partly | ECS used. I could not verify the common format. |
| CODE-54 | MUST | partly | Format enforced. Naming and logging gaps above. |
| CODE-55 | SHOULD | partly | Spotless for Java. Nothing for the Python stubs and tools. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | partly | One `COUNTERPARTY_URL` (`ManagerConfiguration.java:90`), so one partner per instance. |
| ARCH-02 | MUST | met | Neighbours are URLs behind HTTP contracts. |
| ARCH-04 | SHOULD | partly | Many neighbours, and a two-way dependency between the two services. |
| ARCH-05 | SHOULD | met | Business operations. |
| ARCH-07 | MUST | met | `SKIP LOCKED`, ShedLock, version column. The test stack runs one replica. |
| ARCH-08 | SHOULD | partly | EUPL named in the specs. No licence file in `work/`. |
| ARCH-09 | SHOULD | met | Standard protocols. |
| ARCH-11 | SHOULD | met | Composable APIs. |
| ARCH-13 | SHOULD | partly | The counter-party protocol is described only briefly. |
| ARCH-14 | SHOULD | met | Configurable limits. |
| ARCH-17 | MUST | partly | No TLS. The connector key is shared with the counter-party. |
| ARCH-18 | MUST | not met | Finding 1 and the D47 race. Also `receiveOffer` treats a UI 409 as success, so the UI may keep other terms than the record (`EstablishmentService.java:170`). |
| ARCH-19 | MUST | partly | Memory risk (finding 3), no tested restore. |
| ARCH-20 | MUST | partly | Email address goes over PLAINTEXT Kafka. No retention or erasure. |
| ARCH-22 | SHOULD | n/a | No registry in the stack. |
| ARCH-23 | SHOULD | met | README and OpenAPI. |
| ARCH-24 | SHOULD | met | Module images. |
| ARCH-25 | SHOULD | partly | The Contract Manager also holds documents and reporting (D1). |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | partly | Events only for email. |
| ARCH-28 | SHOULD | met | Task outbox and worker. |
| ARCH-30 | SHOULD | partly | Finding 5. All users see all contracts (D26). |
| ARCH-31 | SHOULD | partly | Service layer only. |
| ARCH-33 | SHOULD | partly | Not for email or directory lookup. |
| ARCH-34 | SHOULD | met | Two breakers per neighbour (D64). |

### DATA and OPS

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | partly | An input CDM exists. The build adds concepts without updating it. |
| DATA-02 | SHOULD | not met | No LDM. |
| DATA-03 | SHOULD | not met | Only Flyway SQL, no PDM. |
| DATA-04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 16 | SHOULD | n/a (13) | The build delivers no CDM. Counted under DATA-01 and DATA-26. |
| DATA-17 | SHOULD | not met | No LDM diagram. |
| DATA-19, 20, 21 | SHOULD | n/a (3) | No LDM. |
| DATA-22 | SHOULD | not met | No PDM diagram. |
| DATA-23, 24, 25 | SHOULD | n/a (3) | No PDM. |
| DATA-26 | MUST | not met | New domain concepts, no CDM update. |
| DATA-27 | MUST | met | Served contracts updated to 2.0.0. The stray old file should go. |
| DATA-28 | MUST | partly | API notes updated. No model documentation. `architecture.md` cites D47 where D41 is meant. |
| DATA-29 | MUST | not met | CDM and APIs have no common source or version. |
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic test data. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17 | SHOULD | n/a | Not visible in the code. |
| OPS-29 | SHOULD | n/a | No chart in this build. |
| OPS-37 | MUST | not met | No pipeline file. |

## 3. Disagreements with the build's own documents

The build's documents rarely give a verdict per rule, so these are disagreements with their claims.

| Claim | What the code shows |
|---|---|
| `QUALITY.md` Q1: "keyset paging, indexes on the filter columns" | **False.** Lists use OFFSET paging. Keyset is used only in the timeout jobs. `resource_name`, `provider_name`, `lifecycle_status`, `process_status` and `contract_definition_id` have no index (`V1__usage_contract.sql`). |
| `QUALITY.md` Q7: correlation id "everywhere" | Not in scheduled jobs or the Kafka publish callback. |
| `QUALITY.md` Q4: "outbox keeps work across restarts" | Not for email. The task is gone before Kafka acknowledges. |
| `QUALITY.md` Q3: limits enforced, bounded pools | Input limits and pools are bounded. Result memory and `findActive` are not. |
| `REUSE.md`: per capability reuse or reason | Several own-built parts are missing (REUSE-07). |
| `REUSE.md` and `architecture.md`: saga, graceful degradation | There is no compensation. A 500 with open breakers is not really degradation. The consent lookup is a real example. |
| `DEVIATIONS.md` completeness | Missing: no CDM, LDM or PDM, no glossary, generated OpenAPI, no pipeline, log format, no threat model. |
| `DEVIATIONS.md` DV1 | Correct, but SEC-15 (mTLS) deserves its own line. |

The other way round: I found no rule that the build reports as not met and I find met. I agree with DV8 to DV10 and with "static analysis: partly".

## 4. Findings for the next run

**Briefs**
- Require a state check inside every commit transaction. Require tests that terminate a record while validation or accept is running.
- For every "other service first, then local commit" flow, require a named way to converge after a lost answer.
- Say that an outbox task is done only after the receiver acknowledges, Kafka included.
- Require list queries to select only the columns they return. Set a maximum response size, not only a page size.
- Require one INFO line per state change and the cause on every dependency failure. Add a log assertion to the tests.
- Ask the writer to check each claim in `QUALITY.md` against a file and line.

**Decisions**
- Give the counter-party its own inbound key and scope, and resolve its URL per participant.
- Decide the D47 rule under concurrency, for example with a unique partial index.
- Decide whether API key checks must use Spring Security.
- Decide whether connector notifications must be in AsyncAPI or OpenAPI, and in CloudEvents form.

**Rules**
- Mark DATA, glossary, pipeline and threat model rules as inputs or as build outputs, and give the build a step that produces the outputs. Now they fail or drop out in every run.
- API-03 should say whether generating a contract from earlier specs and decisions counts as "written by hand".
- API-50, 51 and 54 conflict with keeping published wire names. State which wins.
- CODE-21, 33, 52 and SEC-15 depend on programme libraries the build cannot reach. Provide them or mark the rules not applicable for factory runs.
