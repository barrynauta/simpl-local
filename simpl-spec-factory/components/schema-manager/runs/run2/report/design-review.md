# Design review

Build: `simpl-open-schema-manager-run2`, reviewed on 10 Dec 2026. I formed each verdict from the code and config first, then compared it with `DEVIATIONS.md`, `REUSE.md`, `QUALITY.md` and `TRACEABILITY.md`.

## 1. In short

**Rules reviewed:** 153 (every `review` rule with step 70).

| Level | Met | Partly | Not met | Not applicable | Total |
|---|---|---|---|---|---|
| MUST | 21 | 20 | 7 | 4 | 52 |
| SHOULD | 46 | 27 | 13 | 15 | 101 |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| DDD | 1 | 1 | 0 | 0 |
| MACH | 2 | 4 | 0 | 0 |
| MSV | 2 | 2 | 0 | 1 |
| OWT / OWA | 2 | 4 | 1 | 0 |
| REUSE | 3 | 5 | 0 | 0 |
| NFR / SOA | 3 | 4 | 0 | 0 |
| API | 11 | 2 | 2 | 6 |
| CODE | 17 | 4 | 1 | 3 |
| ARCH | 15 | 7 | 3 | 0 |
| DATA | 6 | 8 | 9 | 5 |
| SEC | 2 | 4 | 2 | 1 |
| OPS | 3 | 0 | 1 | 2 |
| OWASP / UX | 0 | 2 | 1 | 1 |

MUST rules not met: OWT-A04, API-01, ARCH-07, DATA-26, DATA-29, OPS-37, OWASP-05.

**Five most important findings**

1. **Only one replica can run.** Writes go through an in-process `ReentrantLock` (`service/WriteLock.java:12-36`), so the chart pins `replicaCount: 1` with `strategy: Recreate`. The stated reason, "Fuseki has no conditional insert", does not hold. A SPARQL Update `INSERT ... WHERE { FILTER NOT EXISTS {...} }` runs as one transaction in Fuseki.
2. **Webhook delivery runs inside the write request, and anyone authenticated can subscribe.** Delivery is synchronous (D24) and the request thread waits on all deliveries (`SchemaEventPublisher.java:96`). Any authenticated participant can subscribe (`SecurityConfig.java:73-74`) with no cap on the number of subscriptions. A few slow receivers push a write past nginx's 60 s `proxy_read_timeout`: the UI gets a 502 while the write is stored. The same opening lets anyone point the service at internal addresses (SSRF, D46 dropped).
3. **Thin protection against slow or failing dependencies.**
   - Only webhooks have a retry.
   - There is no circuit breaker anywhere.
   - Fuseki updates have no read timeout (`FusekiClient.java:83-93`), and they run while the global write lock is held. One hung update stalls every write until the 30 s lock timeout.
4. **Data model and security design not delivered.**
   - No CDM ships with the OpenAPI, and the decided API changes (D10, D16, D31, D47) were not carried into any CDM (API-01, DATA-26, DATA-29).
   - There is no logical model (LDM).
   - There is no threat model or security section in the design docs (SEC-01, OWASP-05).
5. **Several self-reported claims do not match the code.**
   - Trace propagation is claimed but absent: there is no micrometer-tracing dependency.
   - The correlation id goes only to webhook calls, not to the other services the backend calls.
   - Audit logs of admin changes do not say who made them (`SchemaService.java:326-334`).
   - The D19 default-properties check is hand-coded instead of using the upstream SHACL shape files with Jena SHACL. REUSE.md discloses this; DEVIATIONS.md does not.

## 2. Verdicts

### DDD
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | A glossary with a CDM-class column exists, but only in the input (`input/decisions/glossary.md`), not in the build docs. Terms the build adds (`SchemaScope`, scope key, write lock) are not in it. |
| DDD-14 | MUST | met | No other context's terms appear in the API. Identity Provider and Authentication Provider formats are translated in one place, `HttpParticipantDirectory.java`. |

### MACH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Each component has its own Dockerfile and chart. The frontend's `depends_on` on the backend is only for local start-up. |
| MACH-02 | MUST | met | Only the backend touches Fuseki. Other services are called over HTTP only. |
| MACH-03 | MUST | partly | Every REST operation is in `openapi/openapi.yaml`. The outgoing webhook event payload (D24) has no contract (no `callbacks` or `webhooks` section); it is one line in `docs/INTERFACES.md:52`. |
| MACH-06 | SHOULD | partly | The in-process `WriteLock` is state that a second instance would not see. |
| MACH-07 | MUST | partly | The backend takes all settings from the environment (`application.yml:72-104`). The test stack has `admin/admin` in `docker-compose.yml:43-44` and `Password1!` in `simpl-realm.json:89-107`. Both are declared. |
| MACH-09 | SHOULD | partly | Graceful shutdown is in place (`server.shutdown: graceful`, executors drain), but the service cannot scale horizontally (see ARCH-07). |

### MSV
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | Fuseki is reachable only by the backend; no host port is published. |
| MSV-04 | MUST | not applicable | The component consumes no events. |
| MSV-06 | MUST | partly | Timeouts are set for Fuseki connect and query, Vocabulary Manager, notifications and webhooks. Missing: a read timeout on Fuseki updates, and any retry except on webhooks. The "Dependencies" table that TRACEABILITY.md:66 points to does not exist in QUALITY.md. |
| MSV-09 | MUST | partly | The id is in MDC and echoed in the response (`CorrelationId.java`), and sent on webhook calls (`RestWebhookSender.java:31`). It is not sent to the Identity Provider, Authentication Provider, Apprise or Vocabulary Manager. |
| MSV-10 | SHOULD | met | ECS JSON logs (`application.yml:40-43`) and `/actuator/prometheus`. |

### OWT and OWA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Only health and prometheus actuator endpoints are exposed, and prometheus needs the admin role. Error responses carry no stack or message (`application.yml:11-15`). No CORS is configured, so cross-origin calls get no CORS headers. |
| OWT-A04 | MUST | not met | Plain HTTP everywhere and no encryption at rest. Declared in DEVIATIONS. |
| OWT-A07 | MUST | partly | Nimbus validates signature, issuer, audience and expiry (`SecurityConfig.java:164-175`). There is no limit on repeated failures (left to the gateway, which is not run). |
| OWT-A08 | MUST | partly | Images are pinned by digest and the Fuseki jar is checksum-verified. The SNAPSHOT jars vendored in `local-repo/` have no checksum check. Turtle is parsed as data, never deserialised into objects. |
| OWT-A09 | MUST | partly | 401 and 403 are logged at WARN (`SecurityConfig.java:85-103`). Admin changes are logged without the actor (`SchemaService.java:326-334`, `WebhookService` log). Nothing raises an alert. |
| OWT-A10 | MUST | met | `anyRequest().authenticated()` fails closed. Each write is one SPARQL update, so a failure leaves no partial change. |
| OWA-API8 | SHOULD | partly | The server URL is the relative `/v1` and does not say TLS only. No CORS decision is documented. The backend sends a CSP header; nginx sends the other security headers. |

### REUSE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | met | Spring Security resource server for tokens, keycloak-js with PKCE in the UI. No hand-written crypto. |
| REUSE-02 | SHOULD | partly | RDF and JSON go through Jena and Jackson. URLs are built by hand in three places: the `next` link (`SchemaController.java:108-117`), webhook URL normalisation (`WebhookRules.java:57-66`) and the Apprise target (`AppriseNotificationChannel.java:30`). |
| REUSE-03 | SHOULD | met | Fuseki, Keycloak, Apprise and Mailpit are used as products. |
| REUSE-04 | MUST | partly | RFC 9457 problems and OIDC are used. The webhook event envelope is the component's own format, not CloudEvents (D24 decides this). |
| REUSE-05 | SHOULD | partly | REUSE.md records why the gateway, simpl-http-client and ui-components were not used. It says nothing about OpenBao (secrets) or the catalogue's circuit-breaker and graceful-degradation patterns. |
| REUSE-06 | SHOULD | partly | Patterns are named in `docs/architecture.md:62-75`. Two recurring problems are solved home-grown instead of with a known pattern: concurrency (in-JVM lock instead of a store-side conditional update) and dependency failure (no circuit breaker). Calling the webhook delivery a "Bulkhead" overstates it: it falls back to the request thread (`SchemaEventPublisher.java:92-93`). |
| REUSE-07 | MUST | partly | REUSE.md exists. It omits the hand-built URL handling and the unaddressed catalogue entries. |
| REUSE-09 | SHOULD | met | No library source is copied or patched. The vendored jars are binaries, byte for byte. |

### NFR and SOA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Container limits are set in compose and the chart, and queries use LIMIT. But there is no cap on creating subscriptions, `findAll` silently drops anything beyond 10,000 (`FusekiWebhookRepository.java:38-39`), and delivery time grows with the number of subscribers. |
| NFR-06 | MUST | partly | Availability, RTO and RPO are stated, and backup and restore scripts exist (`stack.sh:38-50`). Nothing schedules the "daily" backup behind the 24 h RPO. Restore drops all data before loading. `backups/` is empty, so the claimed test leaves no artefact. |
| NFR-08 | SHOULD | partly | Structured logs and per-operation metrics exist. There is no trace propagation: the pom has no `micrometer-tracing` and no `traceparent` is sent. |
| NFR-11 | SHOULD | met | Configuration comes only from environment variables. No host paths. |
| NFR-12 | SHOULD | met | QUALITY.md:60-64 states the design load and names the write lock as the state that blocks scaling. |
| NFR-13 | MUST | met | QUALITY.md gives a measurement or "not measured" with a reason for each target. |
| SOA-05 | SHOULD | partly | Reads depend on Fuseki only. Writes also need the Vocabulary Manager, and the contract does not say so (no 503; D51). |

### API
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM next to `schema-manager-be/openapi/`. The input CDM describes another API revision. |
| API-02 | SHOULD | not met | The schemas are defined locally, with no reference to the CDM. |
| API-03 | SHOULD | met | Hand-written input contract plus `tools/build_openapi.py` applying the decisions. No springdoc. |
| API-10 | SHOULD | met | `/schemas`, `/versions`, `/webhooks`. |
| API-11 | SHOULD | met | PATCH for status, POST for create, DELETE for webhook. |
| API-15 | SHOULD | met | No British spellings in property names. |
| API-19 | SHOULD | met | Business names (`changelog`, `resourceType`). |
| API-22 | SHOULD | met | Examples are realistic (`Application Shape`, a catalogue URL). |
| API-28 | SHOULD | met | Collections, documents, and the version as a sub-document. |
| API-30 | SHOULD | met | `/schemas/{schemaName}` and `/schemas/{schemaName}/{version}`. |
| API-35 | SHOULD | partly | The UI always sends Accept (`client.ts:37`). The backend's RestClient calls set no explicit Accept (`RestWebhookSender`, `HttpParticipantDirectory`, `AppriseNotificationChannel`). |
| API-49 | SHOULD | met | `info.description` states the business purpose. |
| API-50 | SHOULD | partly | The identifier is `name` (upstream contract), not `id` or `code`. |
| API-51, API-54, API-55 | SHOULD | not applicable | No reference properties, no identifier schemas, no standard business identifier. |
| API-58 | SHOULD | met | 18 enums, covering status and schemaType. |
| API-60 | SHOULD | met | Optional parameters have defaults. |
| API-62, API-79, API-80 | MUST / SHOULD | not applicable | No Kafka. |

### CODE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06, CODE-09, CODE-16, CODE-17 | MUST | met | Short, single-purpose methods with clear names, for example `SchemaService`, `SchemaLifecycle`. |
| CODE-11 | MUST | partly | Repositories, sender, directory and channel are interfaces. `SchemaService` depends on concrete `SchemaEventPublisher`, `ProviderNotifier`, `UploadCheck`, `SchemaDefinitionValidator` and `WriteLock` (`SchemaService.java:51-57`). |
| CODE-14, CODE-15 | MUST | met | English throughout. |
| CODE-20 | MUST | met | The 500 handler logs cause, method and path (`ApiExceptionHandler.java:167-175`). Webhook failures log webhookId and eventId. |
| CODE-21, CODE-33, CODE-52 | SHOULD | not applicable | The Log4J wrapper page and the shared exception framework are not in the sources, so these cannot be checked. |
| CODE-24, CODE-25 | MUST / SHOULD | met | 4xx at INFO, auth denials at WARN, ERROR only for failures that lose work. |
| CODE-30 | SHOULD | met | MDC `correlationId` plus key-value fields. |
| CODE-32 | SHOULD | met | Recipient e-mails are never logged; only participantId. |
| CODE-34, CODE-35, CODE-36 | MUST | met | One `@RestControllerAdvice`, `ProblemErrorController` and the security handlers all go through `ProblemWriter`. Store, Jena and Spring exceptions are mapped. |
| CODE-44 | SHOULD | partly | `ProblemType` is an enum, but exceptions carry a free-text detail and are typed by class. |
| CODE-45 | SHOULD | met | The chart has a `ClusterIP` service and no ingress. |
| CODE-46 | SHOULD | not met | No circuit breaker on any outgoing client. |
| CODE-48 | SHOULD | met | Wired as `@Bean`s in `ApplicationConfig`. |
| CODE-50 | SHOULD | met | JSON logs on stdout. |
| CODE-54 | MUST | partly | Formatting and design are good, but there is no pipeline (see OPS-37). |
| CODE-55 | SHOULD | partly | Formatters only (Spotless, Prettier) plus vue-tsc. No linter for Java or TypeScript. |

### ARCH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01, ARCH-02, ARCH-04, ARCH-05, ARCH-11 | SHOULD / MUST | met | No hidden central dependency. The API hides the storage layout. Each runtime dependency is needed. |
| ARCH-07 | MUST | not met | `values.yaml:1-2` pins `replicaCount: 1`; `deployment.yaml` uses `strategy: Recreate`; the lock is in-JVM. |
| ARCH-08, ARCH-09 | SHOULD | met | EUPL licence files; no vendor SDKs. |
| ARCH-13, ARCH-23 | SHOULD | met | `docs/INTERFACES.md`, README and `info.description`. |
| ARCH-14 | SHOULD | met | Chart `resources.requests` and `resources.limits`. |
| ARCH-17 | MUST | partly | Access control is in place. No TLS and no encryption at rest. |
| ARCH-18 | MUST | partly | Validation and one SPARQL update per write. The integrity rules hold only within one process. Webhook payloads are unsigned. |
| ARCH-19 | MUST | partly | Single replica; backup is manual and unscheduled. |
| ARCH-20 | MUST | met | Provider e-mails are neither stored nor logged. |
| ARCH-22 | SHOULD | not met | Nothing registers the service in a catalogue or registry. |
| ARCH-24 | SHOULD | partly | Own image and chart, but no pipeline. |
| ARCH-25, ARCH-26, ARCH-27 | SHOULD | met | One capability; Fuseki dataset owned by this service alone; state changes published as events. |
| ARCH-28 | SHOULD | partly | E-mails are asynchronous. Webhooks are synchronous in the request (D24). |
| ARCH-30 | SHOULD | partly | The role table is applied. Subscribing is open to any authenticated caller, and Fuseki `/update` has no authentication on the network. |
| ARCH-31 | SHOULD | met | The service validates the token, the role and the input itself. |
| ARCH-33 | SHOULD | partly | Retry only on webhooks (Spring Retry). |
| ARCH-34 | SHOULD | not met | No circuit breaker. |

### DATA (input CDM, plus what the build delivers)
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | `input/cdm/schema-manager-be.md`; not shipped in the build. |
| DATA-02 | SHOULD | not met | No LDM. |
| DATA-03 | SHOULD | partly | `docs/architecture.md:51-60` has a store-layout table, but not as a UML diagram. |
| DATA-04, DATA-15 | SHOULD | partly | `RdfValidator` and `rdfContent` are technical concepts in the CDM. |
| DATA-05 | SHOULD | partly | `webhookId`, `createdAt`, `modifiedAt`. |
| DATA-06, DATA-14 | SHOULD | partly | `SchemaMetadata` is an API summary that repeats attributes of `Schema` and `SchemaVersion`. |
| DATA-07, DATA-08, DATA-11, DATA-13 | SHOULD | met | Value sets listed, verb labels, no boolean flags, multiplicities shown. |
| DATA-09 | SHOULD | partly | A Mermaid class diagram, but `RdfValidator` is not a business noun. |
| DATA-10 | SHOULD | not met | No attribute types at all. |
| DATA-12 | SHOULD | not met | `createdAt` and `modifiedAt`. |
| DATA-16 | SHOULD | not met | name, title, description and status are repeated across three classes. |
| DATA-17, DATA-19, DATA-20 | SHOULD | not met | No LDM. |
| DATA-21 to DATA-25 | SHOULD | not applicable | Relational concepts; this is an RDF store. |
| DATA-26 | MUST | not met | The decided API changed (D10, D16, D31, D47) and no CDM was updated. |
| DATA-27 | MUST | met | `build_openapi.py` applies the decisions to the API. |
| DATA-28 | MUST | partly | Docs were updated; the CDM was not. |
| DATA-29 | MUST | not met | CDM and API are not in the same build or version. |

### SEC, OPS, OWASP, UX
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | partly | Security controls appear in DEVIATIONS and SECURITY-SCAN, but there is no security section in the design. |
| SEC-02 | MUST | not applicable | The guideline document is absent. |
| SEC-07 | SHOULD | met | OIDC through Keycloak, `realm_access.roles`. |
| SEC-11 | SHOULD | partly | Logs go to stdout in JSON; no ELK shipping is configured. |
| SEC-12, SEC-13 | SHOULD | partly | No gateway; the role table is copied into the service (D26 allows this). |
| SEC-15 | SHOULD | not met | Webhook calls to other agents use a plain RestClient, not the mTLS client. |
| SEC-22 | SHOULD | not met | Bootstrap admin `admin/admin`; no technical-account procedure. |
| SEC-23 | SHOULD | met | Realm roles are assigned to users. |
| OPS-01, OPS-02, OPS-29 | SHOULD | met | No OVH managed services; synthetic fixtures; `env` exposed as chart values. |
| OPS-03, OPS-17 | SHOULD | not applicable | No production data; no GitLab project. |
| OPS-37 | MUST | not met | No `.gitlab-ci.yml`. |
| OWASP-01 | MUST | partly | Follows from the OWT and SEC verdicts above. |
| OWASP-05 | MUST | not met | No threat model. |
| OWASP-10 | MUST | partly | Events are logged, but the actor is missing and nothing monitors them. |
| UX-01 | MUST | not applicable | The UX guidelines are not in the sources. |

## 3. Disagreements with the build's own documents

**Claims I find false or overstated**

1. **DEVIATIONS (ARCH-07, D54) gives the wrong reason.** It says "Fuseki has no conditional insert". In fact SPARQL Update `INSERT { ... } WHERE { FILTER NOT EXISTS { ... } }` (or `DELETE/INSERT` with a guard) runs as one transaction in Fuseki, and a follow-up ASK confirms who won. So the single replica is a design choice, not a store limitation.
2. **QUALITY.md says "Trace context: Micrometer observation is on".** That implies trace propagation, but there is no tracing bridge and no `traceparent`. NFR-08 is partly, not met.
3. **QUALITY.md says "the slowest receiver sets the delay, not their sum".** That only holds for up to 16 subscribers. Beyond that, deliveries queue in batches, and rejected tasks run on the request thread. The worst case (about 95 s per batch) also exceeds the nginx 60 s proxy timeout.
4. **QUALITY.md and TRACEABILITY.md report MSV-09 as covered.** The correlation id reaches only webhook receivers.
5. **TRACEABILITY.md:66 sends MSV-06 to a "Dependencies" table in QUALITY.md.** No such table exists. Fuseki updates have no read timeout.
6. **`ApplicationConfig.java:44` says "every collaborator is injected through its interface (CODE-11)".** Five collaborators of `SchemaService` are concrete classes.
7. **QUALITY.md NFR-06 says "RPO 24 hours with a daily backup".** Nothing schedules a backup, and `backups/` is empty.

**Not met, but not listed in DEVIATIONS**

8. These rules are missing from DEVIATIONS:
   - CODE-46 and ARCH-34 (circuit breaker)
   - API-01, DATA-26 and DATA-29 (CDM)
   - SEC-01 and OWASP-05 (threat model)
   - SEC-15 and SEC-22
   - API-35
   - OWT-A09 (actor missing from the logs)
   - ARCH-22
9. **D19 is not listed under "Decisions not implemented exactly as written".** REUSE.md does admit that the SHACL shape files were not used.

**Where I am more lenient than the build**

10. DEVIATIONS lists MACH-07 as not followed. I rate it partly: the backend has no secrets, and the test credentials are fixed by D39 and the build profile.
11. DEVIATIONS treats the D26 role-table option as a deviation. D26 explicitly allows it, so I count it as met for REUSE-01.

**Where I agree with the build**

12. ARCH-07 is not met (only the reason is wrong), OWT-A04 is not met, MSV-04 does not apply, and the Kafka rules do not apply.

## 4. Findings for the next run

**Decisions**

- **D54:** Prescribe the store-side mechanism (a conditional SPARQL update plus a confirming read), so the writer does not fall back to an in-JVM lock. Make ARCH-07 a hard gate.
- **D24:** Synchronous fan-out conflicts with ARCH-28 and NFR-05. Either revive an asynchronous outbox (dropped D50), or cap subscriptions per participant and in total and bound the delivery time. Align the nginx and gateway timeouts with the worst case.
- **D19:** Put the upstream SHACL shape files into `input/` so the check uses Jena SHACL instead of hand-coded rules.
- **D28 plus dropped D46:** Add at least a cap on the number of subscriptions and a block on private addresses, or record that the risk is accepted.

**Briefs**

- Require these deliverables in the build:
  - `docs/security.md` with a threat model (SEC-01, OWASP-05)
  - a CDM copy next to `openapi/`, updated with each decided change (API-01, DATA-26 to DATA-29)
  - a store model doc (LDM / RDF graph layout)
  - a `.gitlab-ci.yml` with lint, format, test and scan jobs, even if it is never run locally (OPS-37)
- Ask for one shared `RestClient` customiser that sets Accept, the correlation id, `traceparent`, timeouts, retry and a circuit breaker (Resilience4j) on every outgoing call. Add `micrometer-tracing`.
- Audit logs must include the actor (`sub` or `preferred_username`) for every write.
- Require checksums for vendored jars.
- Give the build a linter per language (Checkstyle or PMD; ESLint for Vue), not only formatters.

**Rules**

- CODE-21, CODE-33, CODE-52, SEC-02 and UX-01 cannot be checked: link their sources or drop them from step 70.
- DATA-21 to DATA-25 assume a relational store; add an RDF-store variant.
- Mark API-62, API-79 and API-80 as not applicable automatically when the stack has no Kafka.
- Require the build's self-report to place every step-70 rule in either TRACEABILITY or DEVIATIONS, with pointers that resolve to something that exists. Several silent misses and one dangling pointer came from this gap.
