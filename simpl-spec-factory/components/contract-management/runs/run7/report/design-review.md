# Design review

**Sat 19 Dec 2026, 19:03:10 CET.** Contract Management, run 7.

**Assumptions**
- I judged from the code, configuration and docs. I did not run or start anything, and did not read the run's `tests/` or `report/` folders.
- I read the main Java, configuration and docs. I only spot-checked unit tests and the OpenAPI files. I did not re-check the coverage, mutation, fuzz or Trivy figures.
- "n/a" means the rule cannot be judged here: there is no CDM diagram, chart or UI, or its source document is missing.
- Java paths are shortened. `CM` = `contract-manager/src/main/java/eu/simpl/contract/manager`, `C` = `common/src/main/java/eu/simpl/contract/common`.

## 1. In short

153 rules reviewed.

| Level | met | partly | not met | n/a | total |
|---|---|---|---|---|---|
| MUST | 16 | 26 | 8 | 2 | 52 |
| SHOULD | 33 | 27 | 10 | 31 | 101 |

| Prefix | met | partly | not met | n/a |
|---|---|---|---|---|
| DDD | 1 | 0 | 1 | 0 |
| MACH | 3 | 3 | 0 | 0 |
| MSV | 3 | 2 | 0 | 0 |
| OWT | 0 | 5 | 1 | 0 |
| OWA | 0 | 1 | 0 | 0 |
| REUSE | 2 | 6 | 0 | 0 |
| NFR | 1 | 3 | 2 | 0 |
| SOA | 0 | 1 | 0 | 0 |
| API | 13 | 3 | 2 | 3 |
| CODE | 10 | 9 | 3 | 3 |
| ARCH | 11 | 13 | 1 | 0 |
| DATA | 1 | 2 | 4 | 21 |
| SEC | 2 | 2 | 3 | 2 |
| OPS | 2 | 0 | 1 | 3 |
| OWASP | 0 | 3 | 0 | 0 |
| UX | 0 | 0 | 0 | 1 |

**Five most important findings**

1. **Our connector API key is sent to the other participant.** `application.yaml:16` defaults `counterparty-api-key` to `CM_API_KEY_CONNECTOR`. Compose does not override it, and `CM/neighbour/Neighbours.java:151` sends it. The receiver could then call our connector operations, including reading signed contracts.
2. **The Provider signs claims it never checked.** `CM/service/SigningService.java:59` copies the Consumer's whole `credentialSubject` into the Provider's credential. Validation only checks that the required fields are present and match. Any extra claim the Consumer adds gets the Provider's signature.
3. **The order of checks follows a replaced decision.** D60 (approved) puts 403 before 406, 415, 413 and query checks. `C/security/GateFilter.java:71-72,94` does the opposite and cites D28. `GateFilterTest.java:157` locks in the old order, and `docs/api-notes.md` repeats it.
4. **The 1 hour recovery point is not achievable.** WAL is archived, but there is no physical base backup, only `pg_dump` (`ops/backup.sh:10`), so the WAL cannot be replayed. The archive also sits on the data volume (`docker-compose.yml:56`). Real data loss can be up to a day, if the backup is scheduled at all.
5. **Failures cannot be diagnosed from the logs.** Causes and stack traces are dropped (`C/web/GlobalExceptionHandler.java:131`, `CM/service/ObjectStorage.java:57,66`, `C/outbound/Outbound.java:70`). Accept, reject, create, lifecycle actions and uploads log no success line.

Next in line: list reads can be very large. `ContractStore.COLUMNS` loads `humanReadable` (up to 1 MiB) and all credentials for up to 100 rows. The UI offer list also returns `humanReadable` (`Offer.java:29`). With a 1 GiB limit and exit on out-of-memory, a few such calls can stop the service.

## 2. Verdicts

### DDD

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | not met | No glossary in the build's docs. Only the input has one. |
| DDD-14 | MUST | met | Connector terms stay on connector operations. The user view maps `assetId` to `resourceDescriptionId` (`CM/service/Views.java`). |

### MACH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | partly | Separate images. But one shared `common` jar and version, the two services call each other, and compose makes CM wait for the UI backend. |
| MACH-02 | MUST | met | HTTP only between services. Separate databases. |
| MACH-03 | MUST | partly | The seven connector notification types and `/health/liveness` are in no OpenAPI or AsyncAPI file. AsyncAPI covers only the email. |
| MACH-06 | SHOULD | met | State is in PostgreSQL and MinIO. Jobs use locks and `SKIP LOCKED`. |
| MACH-07 | MUST | partly | Mostly environment variables. Secret defaults in `application.yaml:39-40,60`; fixed passwords in `postgres/init.sql:2-3` and compose. |
| MACH-09 | SHOULD | met | Containers, graceful shutdown, 35 s stop grace. |

### MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | Two databases, two users (`postgres/init.sql`). |
| MSV-04 | MUST | met | No Kafka consumer. Inbound lifecycle messages are deduplicated by `messageId`; other inbound calls are guarded by state. Outgoing connector notifications carry no id, so the receiver cannot deduplicate. |
| MSV-06 | MUST | met | Timeouts, breaker per neighbour, post-commit retries, defined 500 answers. MinIO and Kafka have timeouts. |
| MSV-09 | MUST | partly | `EstablishmentTimeoutJob.run` sets no correlation id (line 48), nor do the worker's poll logs. `JsonErrorReportValve.java:28` invents an id that no log has. |
| MSV-10 | SHOULD | partly | JSON logs and Prometheus. Error causes are lost (finding 5). |

### OWT and OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | Safe error bodies, no CORS. `/actuator/prometheus` is public on the published port. Shared key default (finding 1). |
| OWT-A04 | MUST | not met | All HTTP and Kafka is plain, with no TLS option for Kafka. Credentials stored unencrypted. Secret defaults in code. Key sent to another party. |
| OWT-A07 | MUST | partly | Signature, issuer, audience and expiry checked (`C/security/TokenVerifier.java`). No limit on repeated failures anywhere in the stack. |
| OWT-A08 | MUST | partly | VC signatures checked by the Signer Service, images pinned. Unchecked claims are re-signed (finding 2). |
| OWT-A09 | MUST | partly | 401 and 403 are logged, without caller or source. Changes by users are not logged. No alert rule. |
| OWT-A10 | MUST | partly | Fails closed. But `/signed/true` or a lifecycle message can succeed before a local commit fails. A VALIDATE task that fails on apply (one attempt) leaves `PENDING`, which refuses resubmission. |
| OWA-API8 | SHOULD | partly | No CORS. The OpenAPI says `https://localhost` while the service speaks HTTP. No security headers set or stated. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | JWT and hashing use libraries. Authentication, API keys and role checks are an own filter, not Spring Security's chain. |
| REUSE-02 | SHOULD | partly | Own `traceparent` regex, query splitting (`GateFilter.java:140`), JSON by concatenation (`JsonErrorReportValve.java:28`), hand-set CloudEvents headers. |
| REUSE-03 | SHOULD | partly | Own task queue and retry (`TaskStore`, `TaskWorker`), own router (`RouteTable`) beside Spring MVC, own health endpoint instead of Actuator's. |
| REUSE-04 | MUST | partly | RFC 9457 and CloudEvents used. Connector notifications use an own envelope. `X-Api-Key` instead of OAuth client credentials (decided, E3). |
| REUSE-05 | SHOULD | met | Each catalogue entry has a choice or a reason. The EJBCA reason is wrong (section 3). |
| REUSE-06 | SHOULD | partly | Outbox, stateless and events are named. Circuit breaker, retry, scheduler lock, optimistic lock and idempotent receiver are used but not all named. |
| REUSE-07 | MUST | partly | `REUSE.md` omits VC Issuer, Signer, Wallet, Consent, Notification Service and the own queue, gate, health and tracing. |
| REUSE-09 | SHOULD | met | Filters, a Tomcat valve subclass and configuration. No copied or patched code. |

### NFR and SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Pools, pages and containers are bounded. Page size in bytes is not. `task` FAILED rows and `lifecycle_message` are never purged. |
| NFR-06 | MUST | not met | No availability, RTO or RPO in the build's docs. Point-in-time recovery cannot work (finding 4). MinIO copy is only listed, not restored. |
| NFR-08 | SHOULD | partly | Structured logs, metrics, `traceparent` passed on. Gaps as in MSV-09. |
| NFR-11 | SHOULD | met | Images configured by environment, no host paths. |
| NFR-12 | SHOULD | not met | No design load stated in the docs. |
| NFR-13 | MUST | partly | Q1 and Q2 listed as not load tested, without a reason. Availability is neither measured nor listed. |
| SOA-05 | SHOULD | partly | Reads work without neighbours and consent degrades. The contract does not say which operations need which dependency. |

### API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM delivered beside the API files. |
| API-02 | SHOULD | partly | Own schemas; CDM names appear only in comments. |
| API-03 | SHOULD | met | Derived from the published files by `api/build_openapi.py`, not from code. |
| API-10 | SHOULD | met | Plural collections. |
| API-11 | SHOULD | met | Methods fit, with minor cases (`PUT /verifications` answers 409 on repeat). |
| API-15 | SHOULD | met | American spelling. |
| API-19 | SHOULD | met | Business names. |
| API-22 | SHOULD | met | No placeholder examples found. |
| API-28 | SHOULD | met | Documents, collections, controllers. |
| API-30 | SHOULD | met | `/resources/{id}` form. |
| API-35 | SHOULD | met | `Outbound` sets `Accept`. |
| API-49 | SHOULD | partly | Descriptions are thin and technical ("UI for contract and billing module"). |
| API-50 | SHOULD | partly | Domain ids used; `documentId` could be `id`. |
| API-51 | SHOULD | not met | `providerId`, `consumerId` (published wire names). |
| API-54 | SHOULD | n/a | No identifier schema types declared. |
| API-55 | SHOULD | met | Standard domain identifiers kept. |
| API-58 | SHOULD | met | Enums on `operation` and status filters. |
| API-60 | SHOULD | met | Path parameters marked required. |
| API-62 | MUST | met | `api/contract-manager-asyncapi.yaml`. |
| API-79 | SHOULD | n/a | Topic belongs to the Notification Service (D51). |
| API-80 | SHOULD | n/a | No shared cluster here; topic is configurable. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | partly | `existenceCheck` looks up, registers, terminates and notifies. |
| CODE-09 | MUST | met | Acting and receiving share one real transition table. |
| CODE-11 | MUST | not met | Services depend on concrete classes (`ContractStore`, `Neighbours`, `Outbox`). Only `CredentialChecks.Ports` is an interface. |
| CODE-14 | MUST | met | English. |
| CODE-15 | MUST | met | English. |
| CODE-16 | MUST | met | Small classes, complexity capped. |
| CODE-17 | MUST | partly | Many one-letter names outside loops (`c`, `s`, `p`, `b`, `o`). |
| CODE-20 | MUST | not met | Finding 5. |
| CODE-21 | SHOULD | n/a | Wrapper page not available. |
| CODE-24 | MUST | partly | State changes are not logged at INFO. |
| CODE-25 | SHOULD | partly | One dependency failure logs ERROR twice. |
| CODE-30 | SHOULD | partly | Good ids on most lines; timeout job has no correlation id. |
| CODE-32 | SHOULD | met | No email, name or token logged. |
| CODE-33 | SHOULD | n/a | Shared framework not named. |
| CODE-34 | MUST | met | One global handler and one problem writer. |
| CODE-35 | MUST | met | Own, Java and library exceptions covered. |
| CODE-36 | MUST | met | Each maps to a status and message. |
| CODE-44 | SHOULD | partly | `ProblemType` enum, but free-text details, one enum for all categories. |
| CODE-45 | SHOULD | not met | No gateway route; services published directly. |
| CODE-46 | SHOULD | partly | Breaker on HTTP neighbours, not on MinIO, Kafka or JWKS. |
| CODE-48 | SHOULD | met | Constructor injection. |
| CODE-50 | SHOULD | met | JSON to stdout. |
| CODE-52 | SHOULD | n/a | Format not given. |
| CODE-54 | MUST | partly | See CODE-11, 17, 20. |
| CODE-55 | SHOULD | partly | Checkstyle is enforced. Spotless is not bound (`pom.xml:157`). No lint for Python. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | partly | One `COUNTERPARTY_URL` for every counterparty. |
| ARCH-02 | MUST | met | Coupled only by APIs. |
| ARCH-04 | SHOULD | met | Each neighbour has a clear need. |
| ARCH-05 | SHOULD | met | Business-level APIs. |
| ARCH-07 | MUST | met | The services can run in several replicas. |
| ARCH-08 | SHOULD | partly | EUPL in OpenAPI, no LICENSE file. |
| ARCH-09 | SHOULD | met | Open products only. |
| ARCH-11 | SHOULD | met | Generic APIs. |
| ARCH-13 | SHOULD | met | Docs describe protocols. |
| ARCH-14 | SHOULD | partly | Compose limits, no chart or requests. |
| ARCH-17 | MUST | partly | Access control yes, encryption no. |
| ARCH-18 | MUST | partly | Optimistic versions. The "one active contract" check (`ContractStore.java:123`) can race, with no constraint behind it. |
| ARCH-19 | MUST | partly | Finding 4. |
| ARCH-20 | MUST | partly | Little personal data and not logged. No retention or encryption. |
| ARCH-22 | SHOULD | not met | No registration. |
| ARCH-23 | SHOULD | met | `info.description` and README. |
| ARCH-24 | SHOULD | partly | Own images, no own pipeline or chart. |
| ARCH-25 | SHOULD | met | One capability. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | partly | State changes go out as HTTP calls; only email is an event. |
| ARCH-28 | SHOULD | met | Outbox and worker. |
| ARCH-30 | SHOULD | partly | MinIO root account used by the service; connector key covers many operations. |
| ARCH-31 | SHOULD | partly | Service checks only; no gateway or network layer. |
| ARCH-33 | SHOULD | partly | Post-commit retries. Validation and email are not retried (one attempt). |
| ARCH-34 | SHOULD | partly | As CODE-46. |

### DATA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | not met | No CDM delivered. |
| DATA-02 | SHOULD | not met | No LDM. |
| DATA-03 | SHOULD | not met | No PDM; SQL migrations only. |
| DATA-04 to DATA-16 (13 rules: 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 16) | SHOULD | n/a | No CDM in the build to judge. |
| DATA-17, 19, 20, 21, 22, 23, 24, 25 (8 rules) | SHOULD | n/a | No LDM or PDM diagram to judge. |
| DATA-26 | MUST | not met | New concepts (D34) added without a CDM update. |
| DATA-27 | MUST | met | API files updated. |
| DATA-28 | MUST | partly | Docs stale in places (section 3). |
| DATA-29 | MUST | partly | APIs are in the build; the CDM is not. |

### SEC, OPS, OWASP, UX

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | partly | Security decisions exist; no threats and controls section in the build. |
| SEC-02 | MUST | n/a | Guideline not available. |
| SEC-07 | SHOULD | met | Keycloak bearer tokens. |
| SEC-11 | SHOULD | partly | Stdout only; no shipping. |
| SEC-12 | SHOULD | not met | No gateway (DEVIATIONS V6). |
| SEC-13 | SHOULD | not met | No Tier 2 gateway. |
| SEC-15 | SHOULD | not met | Counter-party call is plain HTTP, no mTLS (`Neighbours.sendLifecycleMessage`). |
| SEC-22 | SHOULD | n/a | No agent installation here. |
| SEC-23 | SHOULD | met | Rights through realm roles. |
| OPS-01 | SHOULD | met | No managed services. |
| OPS-02 | SHOULD | met | Synthetic data. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17 | SHOULD | n/a | Branch settings not visible. |
| OPS-29 | SHOULD | n/a | No chart. |
| OPS-37 | MUST | not met | No pipeline file. |
| OWASP-01 | MUST | partly | See OWT rows. |
| OWASP-05 | MUST | partly | No threat model in the build. |
| OWASP-10 | MUST | partly | Refusals logged; validation failures at INFO; nothing monitors. |
| UX-01 | MUST | n/a | No UI. |

## 3. Disagreements with the build's own documents

The build's documents rarely give a verdict per rule, so I compare their claims.

| Claim | What the code shows |
|---|---|
| DEVIATIONS V7: "No secret is in the code or in `application.yaml`" | Not true: `application.yaml:39-40,60`. |
| `postgres/init.sql` comment: passwords come from the compose environment | They are fixed in the file. |
| `api-notes.md`: order of checks per D28 | D28 was replaced by D60. The code and the test are wrong too. DEVIATIONS does not mention it. |
| `api-notes.md`: the counter-party is told "through the connector" | The service posts straight to `COUNTERPARTY_URL`. |
| `api-notes.md`: lists a `serviceUnavailable` problem type | `ProblemType` has none. |
| `REUSE.md` EJBCA: Tier 2 mTLS is handled by connector and platform | The counter-party call does not go through the connector. It uses plain HTTP and an API key. |
| `REUSE.md` catalogue table is complete | Catalogue rows yes. Capabilities from D and E8 are missing. |
| `QUALITY.md` Q7: correlation id on every request, call and message | Not for calls created by the timeout job under one id. |
| `QUALITY.md` Q4: WAL archiving on, restore run | True, but it does not deliver the 1 hour RPO. |
| `QUALITY.md`: Spotless applied | Perhaps, but no build step enforces it. |
| DEVIATIONS G4: metrics expose no business data | They include counts of validations, timeouts and notifications. |

The shared counter-party key and the re-signed claims appear in none of these documents. I found nothing the build reports as failed that I would call met.

## 4. Findings for the next run

**Fix in the code**
1. Require a separate `COUNTERPARTY_API_KEY` with no fallback, and fail at start if it is empty.
2. Build the Provider's `credentialSubject` from stored fields only.
3. Apply D60 and update the test and `api-notes.md`.
4. Log the exception object, or a safe cause, everywhere it is caught.
5. Select list columns only, and leave `humanReadable` out of lists.

**Change in briefs, decisions and rules**
- **Secrets:** say that no configuration key may default to a secret, and that an outbound credential must never reuse an inbound one.
- **Signing:** add to D18: the subject a Provider signs contains only values the Provider holds or has verified.
- **Replaced decisions:** mark replaced rows clearly (D28). Ask for a check that no code or doc cites a replaced decision.
- **Recovery:** Q4 should name a base backup plus WAL, stored off the data volume, with a point-in-time restore as the test.
- **Deliverables:** list glossary, CDM, LDM, PDM, threat section, pipeline file and LICENSE as required outputs, or mark those rules out of scope. This would remove most `n/a` and several `not met`.
- **Platform rules:** decide up front whether SEC-12, SEC-13, SEC-15, CODE-45 and OPS-29 apply to a standalone component build.
- **Logging:** make CODE-20 checkable, for example "every catch logs the cause; every state change logs one INFO line".
- **Response size:** extend NFR-05 to bound bytes, not only item counts.
- **Formatting:** require the format check to be bound to `verify`.
