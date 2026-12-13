# Design review

Build: `simpl-open-schema-manager-run3/build/work` (backend Java/Spring Boot, Vue UI, compose stack, Helm charts). Paths below are relative to `work/`.

## 1. In short

**Rules reviewed:** 153, meaning every rule with `check: review` and step 70 in its steps.

| Level | Met | Partly | Not met | Not applicable |
|---|---|---|---|---|
| MUST (52) | 24 | 19 | 5 | 4 |
| SHOULD (101) | 44 | 20 | 10 | 27 |

| Prefix | Met | Partly | Not met | N/A |
|---|---|---|---|---|
| DDD | 1 | 1 | 0 | 0 |
| MACH | 5 | 1 | 0 | 0 |
| MSV | 4 | 0 | 0 | 1 |
| OWT / OWA | 3 | 4 | 0 | 0 |
| REUSE | 4 | 4 | 0 | 0 |
| NFR / SOA | 2 | 4 | 1 | 0 |
| API | 11 | 2 | 3 | 5 |
| CODE | 13 | 8 | 4 | 0 |
| ARCH | 15 | 8 | 2 | 0 |
| DATA | 3 | 3 | 3 | 19 |
| SEC | 3 | 2 | 1 | 3 |
| OPS | 3 | 0 | 1 | 2 |
| OWASP / UX | 1 | 2 | 0 | 1 |

The five MUST rules not met are NFR-13, API-01, DATA-26, DATA-29 and OPS-37.

**Five most important findings**

1. **Any logged-in user can make the backend call any address, and the build's documents say otherwise.**
   - `SecurityConfig.java:83-84` lets any valid token subscribe to webhooks, including users with no schema role.
   - `WebhookService.normalise` only checks that the URL is well formed.
   - `WebhookEventDispatcher` then POSTs to every subscriber, inside the write request, with up to 3 attempts and a 30 s read timeout each. So a write can be held for about 90 s.
   - The result is a server-side request forgery path (the backend calls addresses an attacker chooses), plus a way to slow down every write.
   - `security.md`, `DEVIATIONS.md` and the chart comment all say "target URLs chosen by administrators". That is wrong.
   - `security.md` names egress rules as the fix, but `charts/templates/deployment.yaml` says "Egress stays open".
   - The decisions (D28, D29, D46 dropped) accept the risk. The self-assessment understates it.
2. **D19 says to copy and use the upstream SHACL shape files. The build did not.**
   - `src/main/resources/shacl/` is empty.
   - `DefaultPropertyCheck.java` is a hand-written structure check that matches local names. For example `version` from any namespace passes, where D19 asks for `schema:version`.
   - Neither `REUSE.md` nor `DEVIATIONS.md` records this. `REUSE.md` even says "built: none" for SHACL.
3. **Resource use is not bounded (NFR-05).**
   - `FusekiWebhookRepository.findAll` has no LIMIT, and it runs on every schema event.
   - The number of subscriptions has no cap, because anyone can subscribe.
   - Delivery starts one virtual thread per subscription (`WebhookEventDispatcher.java:118`).
   - `ProviderDirectory` holds up to 1000 pages × 100 participants in memory.
   - The DEVIATIONS reason, "subscriptions are few", does not hold when subscribing is open.
4. **Process rules are not met.**
   - There is no CI pipeline file, only `pipeline.variables.sh` (OPS-37 MUST).
   - `QUALITY.md` has no NFR table with targets and measured values (NFR-13 MUST).
   - The Fuseki backup was dumped, but a restore was never run (NFR-06).
   - Fuseki is a single point of failure: a single instance with no replication (ARCH-07, ARCH-19).
5. **The data model was not delivered with the API.**
   - No CDM or glossary ships in the component repository (API-01, DATA-29).
   - The Webhook entity the build added is not in the CDM (DATA-26).
   - The logical model in `design-notes.md` has no keys or multiplicities.
   - It also gives the wrong values for `schemaType` (RESOURCE, APPLICATION, INFRASTRUCTURE instead of RESOURCE, SEARCH).

## 2. Verdicts

### DDD
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | partly | A glossary with CDM classes exists in `input/decisions/glossary.md`, but none ships in `work/`. Webhook and the schema key are "not yet in the CDM". |
| DDD-14 | MUST | met | Translation of Identity and Authentication Provider models sits in `notification/ProviderDirectory.java` (an anti-corruption layer). The API uses its own terms. |

### MACH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | met | Backend and frontend each have their own Dockerfile and `charts/`. Nothing requires them to be deployed together. |
| MACH-02 | MUST | met | Other components are reached only over HTTP APIs (`ProviderDirectory`, `AppriseMailer`, `SdkSemanticCheck`). The Fuseki dataset belongs to this service. |
| MACH-03 | MUST | partly | The OpenAPI was extended with D16 and fuzzed. Webhook events have no `webhooks` or callbacks object and no AsyncAPI; only the payload schema is described (D44). |
| MACH-06 | SHOULD | met | Stateless; JWT sessions are STATELESS (`SecurityConfig.java:56,74`). Failure counters live in the store. |
| MACH-07 | MUST | met | Every setting comes from the environment (`application.yml:71-106`). `.env` is generated and gitignored. Chart secrets come from `secretKeyRef`. |
| MACH-09 | SHOULD | met | `server.shutdown: graceful` with 30 s per phase. The e-mail executor drains for 20 s (`AppConfig.java:36-37`). Replicas are configurable. |

### MSV
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | met | One Fuseki dataset `schemas`, used only by this service. |
| MSV-04 | MUST | n/a | The service consumes no events. It produces an `eventId` so subscribers can deduplicate. |
| MSV-06 | MUST | met | Each dependency has a timeout: store 2 s/10 s with a 503 answer, Vocabulary Manager 2 s/10 s with 503, webhooks 2 s/30 s with 3 retries, e-mail through `spring.http.client` timeouts. Failure outcomes are defined. |
| MSV-09 | MUST | met | `config/CorrelationId.java` sets the id in the MDC and the response. It is forwarded on webhook, Apprise, IdP and AuthP calls, and the MDC is copied to worker threads. |
| MSV-10 | SHOULD | met | JSON logs (`logback-spring.xml`) and Prometheus metrics on the management port. |

### OWT / OWA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | met | Actuator is on port 8081, not published, and limited by NetworkPolicy. No CORS headers. Errors use fixed problem texts, with `include-stacktrace: never`. Small point: `forward-headers-strategy: framework` (`application.yml:35`) trusts `X-Forwarded-Host` on the directly published port, so a client can steer Location and event URIs. |
| OWT-A04 | MUST | partly | Plain HTTP throughout, including Fuseki basic auth (D38). Secrets never appear in code or logs. Encryption at rest is not addressed. |
| OWT-A07 | MUST | partly | Signature, issuer, audience and expiry are validated (`SecurityConfig.java:153-166`). No credentials in URLs. No rate limiting or lockout on repeated failures. |
| OWT-A08 | MUST | met | Uploads are parsed by Jena RIOT; there is no Java deserialisation into code objects. Images are pinned by digest. The Fuseki jar is checked with SHA-1 only; SHA-512 is published. |
| OWT-A09 | MUST | partly | Writes are logged with the user, and invalid tokens are logged at INFO (`SecurityConfig.java:94`). The 401 and 403 handlers in `exceptionHandling` (lines 105-112) do not log, and they probably win over the logging ones in the resource-server block, so access denials likely go unlogged. Nothing raises an alert. |
| OWT-A10 | MUST | partly | Fails closed (`anyRequest().authenticated()`), and each write is one conditional SPARQL update. But if a store call fails after the update, the client gets 503 while the change is stored and no event or e-mail is sent (`FusekiSchemaRepository.java:292-295`, `SchemaService.java:217-220`). |
| OWA-API8 | SHOULD | met | `info.description` states TLS at the gateway, no CORS, and the limits. Backend default security headers plus the nginx CSP and related headers. |

### REUSE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | met | Spring Security resource server with Nimbus. No own JWT or crypto code. |
| REUSE-02 | SHOULD | partly | SPARQL updates are built by string concatenation, and triples are serialised by hand with home-made blank node labels (`Sparql.java:60-81`, `FusekiSchemaRepository.java:174-186`). Terms are escaped with `NodeFmtLib`, but Jena's `UpdateBuilder`, `ParameterizedSparqlString` or a graph store PUT would do this with the library. |
| REUSE-03 | SHOULD | met | Fuseki, Keycloak and Apprise are used as products. Webhook delivery is built because D24 requires it. |
| REUSE-04 | MUST | partly | RFC 9457, OAuth 2.0/OIDC and JSON are used. The event envelope is its own shape, not CloudEvents (decided by D24). |
| REUSE-05 | SHOULD | partly | The catalogue is checked entry by entry in `REUSE.md`. The upstream SHACL shape files that D19 tells the build to copy are not reused, and no reason is recorded. |
| REUSE-06 | SHOULD | met | `design-notes.md` names the patterns and where they are used. Small point: "Chain of responsibility" is used for a fixed sequence of calls in `SchemaValidator`; that is a pipeline, not a chain. No over-engineering found. |
| REUSE-07 | MUST | partly | `REUSE.md` is present and mostly complete. It leaves out `DefaultPropertyCheck` (a hand-built SHACL structure check) and the hand-written SPARQL serialisation (it says "query texts" only). |
| REUSE-09 | SHOULD | met | No vendored or patched framework code. |

### NFR / SOA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Unbounded: `FusekiWebhookRepository.findAll` (no LIMIT, runs per event), number of subscriptions, one virtual thread per subscription (`WebhookEventDispatcher.java:118`), participant list up to 100k entries (`ProviderDirectory.java:33,65-89`). Bounded: e-mail executor, Tomcat threads, page size, uploads. Every compose container and the chart have limits. |
| NFR-06 | MUST | partly | RPO 24 h and RTO 30 min, with backup and restore commands (`operations.md`). Only the dump was run ("730 quads"); the restore was never tested. No availability target beyond "availability of the store host". |
| NFR-08 | SHOULD | partly | Structured logs with a correlation id, and per-operation HTTP metrics from actuator. No W3C trace context is passed on (admitted in DEVIATIONS). |
| NFR-11 | SHOULD | met | Configuration comes only from the environment. No host paths. One image works for every environment (the UI renders its config at start). |
| NFR-12 | SHOULD | met | `operations.md` gives a design load and names Fuseki as the only stateful part. The figures are estimates, not measurements. |
| NFR-13 | MUST | not met | `QUALITY.md` has no table of NFR targets with measured values or reasons for not measuring them. |
| SOA-05 | SHOULD | partly | Reads do not depend on the Vocabulary Manager. Writes answer 503 when it is down (`SdkSemanticCheck.java:81-87`), but the contract lists 503 only for the store. |

### API
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | `backend/openapi/` holds only `schema_openapi.yaml`. No CDM ships next to it. |
| API-02 | SHOULD | not met | Schemas are defined locally (frozen OpenAPI) with no reference to the CDM. |
| API-03 | SHOULD | met | Written by hand upstream and transformed by `tools/make_openapi.py`. No springdoc. |
| API-10 | SHOULD | met | `/schemas`, `/versions`, `/webhooks`. |
| API-11 | SHOULD | met | GET reads, POST creates, PATCH revokes, DELETE removes. |
| API-15 | SHOULD | met | No British spellings in property names. |
| API-19 | SHOULD | met | Business names throughout. |
| API-22 | SHOULD | partly | The example `name: 'Application Shape'` breaks the spec's own PascalCase pattern. `webhookId: 12345678-1234-...` is a placeholder. |
| API-28 | SHOULD | met | Documents and collections. The PATCH on status works as a controller. |
| API-30 | SHOULD | met | `/schemas/{schemaName}`. |
| API-35 | SHOULD | met | Backend clients set Accept (`WebhookEventDispatcher.java:165`, `ProviderDirectory.java:75`). The UI sets it in `client.ts:63`. |
| API-49 | SHOULD | met | `info.description` states the business purpose. |
| API-50 | SHOULD | partly | The identifier is `name` and `webhookId`, not `id` or `code` (frozen contract, D5). |
| API-51 | SHOULD | n/a | No reference properties. |
| API-54 | SHOULD | not met | No identifier schema types with an Id suffix. |
| API-55 | SHOULD | n/a | No standard business identifier applies. |
| API-58 | SHOULD | met | Closed lists (`status`, `schemaType`) have enums. |
| API-60 | SHOULD | met | Path parameters are required. Optional query parameters have defaults. |
| API-62 | MUST | n/a | No Kafka. |
| API-79 | SHOULD | n/a | No Kafka. |
| API-80 | SHOULD | n/a | No Kafka. |

### CODE
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | met | Methods are focused. Service methods orchestrate. |
| CODE-09 | MUST | met | No flag-driven merged methods. |
| CODE-11 | MUST | partly | Interfaces exist for the repositories, the publisher, the notifier and the semantic check. `SchemaService` still depends on the concrete `UploadCheck` and `SchemaValidator`, and the notifier depends on the concrete `AppriseMailer` and `ProviderDirectory`. |
| CODE-14 | MUST | met | Identifiers are in English. |
| CODE-15 | MUST | met | Comments are in English. |
| CODE-16 | MUST | partly | The SPARQL built by concatenation in `FusekiSchemaRepository.create`/`addVersion` (lines 174-186, 250-265) is hard to read and to review. |
| CODE-17 | MUST | met | Clear names. |
| CODE-20 | MUST | met | Error paths log identifiers: event id, webhook id, schema name. |
| CODE-21 | SHOULD | not met | Uses the Logstash encoder, not the LogWrapper format (admitted). |
| CODE-24 | MUST | met | Levels are mostly right: 4xx at INFO, 5xx at ERROR, webhook failures at WARN. |
| CODE-25 | SHOULD | partly | When Apprise is down, every recipient gets its own ERROR line (`EmailProviderNotifier.java:125`), which floods the log. |
| CODE-30 | SHOULD | met | `correlationId`, `user` and `service` are MDC fields. |
| CODE-32 | SHOULD | partly | Provider e-mails are never logged. `preferred_username` is in every authenticated log line; that is defensible for audit but not stated against the privacy rules. |
| CODE-33 | SHOULD | not met | Uses its own `ProblemException`; there is no shared base exception (the catalogue names none). |
| CODE-34 | MUST | met | One `@RestControllerAdvice`, the security handlers and `ProblemErrorController` all go through `ProblemWriter`. |
| CODE-35 | MUST | met | Spring, Java, Jena (`StoreClient.call`) and SDK exceptions are all mapped. |
| CODE-36 | MUST | met | The `ProblemType` enum maps to status, title and fixed detail. |
| CODE-44 | SHOULD | met | Problems are typed by the enum, not by free text. |
| CODE-45 | SHOULD | partly | The NetworkPolicy lets the `ingress` namespace reach the API directly. No gateway route (D26). |
| CODE-46 | SHOULD | not met | No circuit breaker (admitted). |
| CODE-48 | SHOULD | partly | `StoreClient`, `WebhookEventDispatcher` and `SdkSemanticCheck` build their own HTTP clients and services (admitted). |
| CODE-50 | SHOULD | met | JSON logs go to stdout. |
| CODE-52 | SHOULD | not met | Not the Simpl log format. |
| CODE-54 | MUST | partly | Follows the guidelines overall; see CODE-11, CODE-16 and CODE-48. |
| CODE-55 | SHOULD | partly | Java uses Spotless, TS/Vue use Prettier and vue-tsc. No ESLint, although DEVIATIONS claims it. No lint for YAML, shell, Dockerfiles or Python tools. |

### ARCH
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | No hidden central dependency. |
| ARCH-02 | MUST | met | Depends only on published APIs. |
| ARCH-04 | SHOULD | met | Each runtime dependency is justified by a decision. |
| ARCH-05 | SHOULD | partly | `SchemaVersionMetadata.graphName` exposes a store detail (frozen contract). |
| ARCH-07 | MUST | partly | `replicaCount: 2`, a PodDisruptionBudget and rolling updates. Fuseki is a single point of failure (`operations.md`). |
| ARCH-08 | SHOULD | met | EUPL `LICENSE` and `NOTICE`. |
| ARCH-09 | SHOULD | met | No vendor SDKs. |
| ARCH-11 | SHOULD | met | Generic API, and events allow composition. |
| ARCH-13 | SHOULD | met | `docs/architecture.md` describes protocols. |
| ARCH-14 | SHOULD | met | `charts/values.yaml` sets resources requests and limits. |
| ARCH-17 | MUST | partly | Access control is good. No TLS, and Fuseki basic auth goes over HTTP (D38). |
| ARCH-18 | MUST | partly | Validation and atomic conditional writes are in place. No integrity protection in transit, and webhook payloads are unsigned. |
| ARCH-19 | MUST | partly | Backup is manual, the restore is untested, and there is a single store. |
| ARCH-20 | MUST | met | No personal data is stored. E-mails are read at send time and not logged. |
| ARCH-22 | SHOULD | not met | No registration in a registry or catalogue. |
| ARCH-23 | SHOULD | met | `info.description` and READMEs. |
| ARCH-24 | SHOULD | partly | Own image and chart, but no pipeline. |
| ARCH-25 | SHOULD | met | One capability: schema management. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | met | SchemaPublished and SchemaRevoked events. |
| ARCH-28 | SHOULD | partly | E-mails are asynchronous. Webhooks are synchronous inside the request, about 90 s worst case (D24). |
| ARCH-30 | SHOULD | met | Role table per operation, `automountServiceAccountToken: false`, non-root user, read-only root filesystem. |
| ARCH-31 | SHOULD | met | Token and role checks in the service, NetworkPolicy, input checks. |
| ARCH-33 | SHOULD | partly | Retries only on webhooks. Not retrying store writes is reasoned. |
| ARCH-34 | SHOULD | not met | No circuit breaker. |

### DATA
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | partly | A CDM exists only as input (`input/cdm/schema-manager-be.md`). It is not delivered with the component. |
| DATA-02 | SHOULD | met | Mermaid logical model in `design-notes.md`. |
| DATA-03 | SHOULD | n/a | RDF store with no tables. The note labels its model "DATA-02, DATA-03". |
| DATA-04 to DATA-16 | SHOULD | n/a | These judge the input CDM, which the build does not author. |
| DATA-17 | SHOULD | met | UML class diagram. |
| DATA-19 | SHOULD | partly | Types are partly given. No candidate key (name plus schemaType) is declared. |
| DATA-20 | SHOULD | not met | Associations have no multiplicities. |
| DATA-21 | SHOULD | n/a | No many-to-many associations carrying data. |
| DATA-22 to DATA-25 | SHOULD | n/a | No relational schema. |
| DATA-26 | MUST | not met | Webhook was added to the store model but not to the CDM. |
| DATA-27 | MUST | met | GET /schemas/{schemaName} (D16) was added to the build's OpenAPI. |
| DATA-28 | MUST | partly | `design-notes.md` lists `schemaType` values as RESOURCE, APPLICATION, INFRASTRUCTURE. The right values are RESOURCE and SEARCH. |
| DATA-29 | MUST | not met | CDM and API are not in one repository or versioned together. |

### SEC / OPS / OWASP / UX
| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | met | STRIDE threat model in `security.md`. One premise is false ("administrators" choose webhook targets). |
| SEC-02 | MUST | n/a | The guideline document is not available. |
| SEC-07 | SHOULD | met | Keycloak OIDC tokens are validated. The UI uses PKCE S256. |
| SEC-11 | SHOULD | partly | Logs go to stdout as JSON. No ELK shipping is configured. |
| SEC-12 | SHOULD | not met | No gateway (D26 allows the in-service stand-in). |
| SEC-13 | SHOULD | n/a | Tier 2 is out of scope (D52). |
| SEC-15 | SHOULD | n/a | No agent-to-agent calls. |
| SEC-22 | SHOULD | partly | The Keycloak bootstrap `admin` is a generic account in `start-dev`. Technical accounts for a real deployment are not documented. |
| SEC-23 | SHOULD | met | Rights go through the realm roles GA_SCHEMA_ADMIN and GA_SCHEMA_VIEWER. |
| OPS-01 | SHOULD | met | No OVH services. |
| OPS-02 | SHOULD | met | Synthetic fixtures. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17 | SHOULD | n/a | No GitLab project. |
| OPS-29 | SHOULD | met | `env` and `secretEnv` are chart values. |
| OPS-37 | MUST | not met | No `.gitlab-ci.yml` or other pipeline. Spotless is even skipped in the Dockerfile build. |
| OWASP-01 | MUST | partly | The SSRF (A10) stays open and is reachable by any authenticated user. |
| OWASP-05 | MUST | met | Threat model present, with the flaw noted under SEC-01. |
| OWASP-10 | MUST | partly | Validation failures and bad tokens are logged at INFO. 403s are likely unlogged, and nothing reaches monitoring or alerting. |
| UX-01 | MUST | n/a | The guidelines are not available. |

## 3. Disagreements with the build's own documents

**Reported or implied as met, found not met or partly:**

- **Webhook exposure** (`security.md` assets and trust boundaries, `DEVIATIONS.md` §1, the chart comment). They say target URLs are "chosen by administrators". The code lets any authenticated token subscribe (`SecurityConfig.java:83-84`). The SSRF and slow-write risk is wider than recorded. The fix `security.md` relies on (egress rules) is contradicted by the chart ("Egress stays open").
- **REUSE.md, "SHACL shapes parsing: built none".** D19's upstream shape files are not in the build (`resources/shacl/` is empty). `DefaultPropertyCheck` is a hand-built replacement, and it is in neither REUSE.md nor DEVIATIONS.md.
- **REUSE.md, "SPARQL client: built query texts".** The build also hand-serialises RDF triples and blank nodes into update strings (`Sparql.triples`). That is parsing and serialisation of a standard format (REUSE-02).
- **DEVIATIONS NFR-05, "subscriptions are few".** Nothing bounds them, and every event reads all of them.
- **DEVIATIONS CODE-55, "ESLint".** There is no ESLint in `frontend/package.json` and no ESLint config file.
- **`operations.md`.** The backup and restore read as verified, but only the dump was run. NFR-06 asks for a tested restore.
- **QUALITY.md.** It reports test and fuzz results but no NFR targets with measured values (NFR-13). OPS-37 (no pipeline) is not mentioned anywhere.
- **`design-notes.md` logical model.** It shows wrong `schemaType` values and no keys or multiplicities, but is presented as covering DATA-02 and DATA-03.

**Reported as not met, found better:**

- **OWT-A07** is listed as a deviation (no gateway). The service validates signature, issuer, audience and expiry with the framework. Only rate limiting is missing, so partly rather than not met.
- **ARCH-17 and OWT-A04** are listed as plain deviations. Access control and secret handling are good; only transport encryption is missing (decided by D38). Partly.

## 4. Findings for the next run

1. **Decisions:** reconcile D28 (open subscribe) with D29 and D46 (no allow list). Either restrict POST /webhooks to GA_SCHEMA_ADMIN for Tier 1, or bring back a minimal target check (no private, loopback or link-local addresses; https only outside the local profile). Also give an upper bound on subscriptions, or page GET /webhooks.
2. **Decision D24:** state a cap on the total time a request may wait for delivery. Better, move delivery after the answer, reusing the outbox idea of the dropped D50. As it stands, the decision forces ARCH-28 and NFR-05 findings.
3. **Code writer brief:** when a decision says "copy upstream files" (D19), check that the files are present and loaded, and validate with Jena SHACL against them. List any divergence in DEVIATIONS.
4. **Code writer brief:** build SPARQL with Jena (`UpdateBuilder` or `ParameterizedSparqlString`, and graph store PUT for content graphs) instead of string concatenation.
5. **Engine (CDM and glossary):** copy the CDM and the glossary from step 23 into the component repository next to `openapi/`, and require the builder to add new entities (Webhook, schema key) there. This closes API-01, DATA-26, DATA-29 and DDD-03. Re-scope DATA-04 to DATA-16 to the step that writes the CDM; at step 70 they are not applicable.
6. **Technology stack or build profile:** add a minimal `.gitlab-ci.yml` template (Spotless check, Prettier, tests, Trivy) as a required repository file, so OPS-37 and ARCH-24 can be met.
7. **QUALITY.md template:** require an NFR table (target, measured value, verdict or "not measured because") and a restore drill on the running stack (NFR-06, NFR-13).
8. **Security self-check:** ask the builder to derive the threat-model assets and trust boundaries from the actual `SecurityConfig` role table, not from the decision text, and to log 403s in the handler that actually runs.
9. **Rules:** CODE-21, CODE-52, CODE-33 and SEC-12 depend on Simpl libraries that the reuse catalogue does not list. Add LogWrapper and the shared exception base to the catalogue, or mark these rules not applicable for components that do not use simpl-parent.
