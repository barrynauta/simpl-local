# Design review

I read the code, configuration and documents. I ran nothing from the build. Paths are relative to `build/work/`; Java files are relative to `backend/src/main/java/eu/europa/ec/simpl/domebridge/`.

Assumptions:
- The CDM in `input/specs` counts for the CDM content rules (DATA-04 to 16), but not as something the build delivers (API-01, DATA-29).
- "n/a" means not applicable, or not checkable from what is here.

## 1. In short

160 rules reviewed.

| Level | Met | Partly | Not met | n/a | Total |
|---|---|---|---|---|---|
| MUST | 23 | 25 | 5 | 5 | 58 |
| SHOULD | 53 | 27 | 12 | 10 | 102 |

| Prefix | Met | Partly | Not met | n/a |
|---|---|---|---|---|
| DDD | 1 | 1 | 0 | 0 |
| MACH | 6 | 0 | 0 | 0 |
| MSV | 2 | 2 | 0 | 1 |
| OWT | 1 | 4 | 1 | 0 |
| OWA | 0 | 1 | 0 | 0 |
| REUSE | 2 | 6 | 0 | 0 |
| NFR | 3 | 3 | 0 | 0 |
| PRIN | 3 | 2 | 0 | 0 |
| SOA | 1 | 0 | 0 | 0 |
| API | 9 | 5 | 2 | 5 |
| CODE | 11 | 11 | 3 | 0 |
| ARCH | 16 | 7 | 2 | 0 |
| DATA | 18 | 3 | 6 | 1 |
| SEC | 1 | 3 | 2 | 4 |
| OPS | 2 | 1 | 1 | 2 |
| OWASP | 0 | 3 | 0 | 0 |
| UX | 0 | 0 | 0 | 1 |
| SIMPL | 0 | 0 | 0 | 1 |

**Five most important findings**

1. **The Bridge starts without its outgoing credentials (SEC-X01, MUST).** `OPENBAO_TOKEN` and `SCHEMA_MANAGER_CLIENT_SECRET` default to empty (`application.yaml:122,127`). Nothing checks them at start.
2. **The OpenBao token is never renewed.** The stack issues a periodic token of 768 hours (`stack/openbao/init.sh:6`). The code has no renewal. After about 32 days, reading and deleting secrets would fail. The OpenBao client is hand-written (`OpenBaoSecretStore`), and so is the OAuth client-credentials client (`ServiceAccountToken`).
3. **Refused access is largely invisible.** Only changing operations are audited (`TraceAndAuditFilter`). A 401 or 403 on a read or a search is not logged. Audience is not checked and failures are not limited.
4. **Transport and HTTP defaults are loose.** DOME base and token URLs may be `http`, so the client secret could travel in clear. The database URL sets no `sslmode`. The HTTP firewall is opened widely and TRACE is allowed (`SecurityConfiguration.java:119-135`). I found no bypass, but a defence layer is gone.
5. **The CDM is not delivered with the API (API-01 MUST, DATA-29 MUST).** The glossary points to a `CDM.md` that the build does not contain.

## 2. Verdicts

### DDD, MACH, MSV

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | met | `backend/documents/glossary.md` has terms, definitions, CDM class and schema mapping. |
| DDD-14 | MUST | partly | TMF620 bodies are built in `application/PublicationMapper.java` as well as `adapter/out/dome`. |
| MACH-01 | SHOULD | met | Own image and chart. |
| MACH-02 | MUST | met | Other systems are reached over HTTP only. |
| MACH-03 | MUST | met | `backend/openapi/dome-bridge-v1.yaml` covers the business operations. |
| MACH-06 | SHOULD | met | State is in PostgreSQL. Memory holds only schemas and circuits. |
| MACH-07 | MUST | met | Settings come from the environment. Fixed dev passwords exist only in the test stack. |
| MACH-09 | SHOULD | met | `server.shutdown: graceful`, two replicas, stop grace periods. |
| MSV-02 | MUST | met | Own database. |
| MSV-04 | MUST | n/a | No events are consumed. |
| MSV-06 | MUST | partly | `documents/architecture.md` has the table. Keycloak key fetch is "library default": `SecurityConfiguration.java:86` sets no time limit. |
| MSV-09 | MUST | partly | `traceparent` goes to DOME and the Schema Manager, not to OpenBao or Keycloak. The schema timer thread keeps one id for ever (`TraceContext.correlationId` puts it, nothing removes it). |
| MSV-10 | SHOULD | met | Logstash JSON and Prometheus. |

### OWT, OWA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | partly | Errors are clean and actuator is limited. Firewall and TRACE are loosened (`SecurityConfiguration.java:119-135`). |
| OWT-A04 | MUST | partly | Libraries do the crypto. `http` is accepted for DOME, no `sslmode`, OpenBao default `http` (`values.yaml:42`). |
| OWT-A07 | MUST | not met | Signature, issuer and expiry only (`SecurityConfiguration.java:87`). No audience, no failure limit. |
| OWT-A08 | MUST | met | DOME answers are size limited and read as trees. Base images are pinned by digest. |
| OWT-A09 | MUST | partly | Audit covers changing calls. Refused reads and searches are not logged. No alert rule. |
| OWT-A10 | MUST | partly | Fails closed. An unexpected error in the deactivation or in the look-up branch (`PublicationWork`, `lookupAttempts > 0`) is outside the catch block. The item then retries after every lease, without end. |
| OWA-API8 | SHOULD | partly | The contract says "inside the agent only" and lists an `https` server. It states nothing on CORS or security headers. |

### REUSE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | partly | Token validation uses Spring Security. Secret reading (`OpenBaoSecretStore`) and token fetching and caching (`ServiceAccountToken`, `ClientCredentials`) are own code. Spring Vault and the Spring OAuth2 client exist. |
| REUSE-02 | SHOULD | partly | `ProblemErrorValve.java:29` builds JSON by string joining. `TraceContext.java:14` parses `traceparent` by regex. `JsonBody` hand-validates the contract. |
| REUSE-03 | SHOULD | partly | Own work queue with leases and retry delays (`JdbcWorkItemRepository`). A JDBC scheduler library could use the same store. |
| REUSE-04 | MUST | met | RFC 9457, ETag and If-Match, OAuth 2.0, W3C trace context. |
| REUSE-05 | SHOULD | partly | `simpl-http-client` is used for DOME only. Internal calls use Camel HTTP (`InternalHttpRoute.java:17`) with no reason recorded. |
| REUSE-06 | SHOULD | partly | Patterns are named, but "bulkhead" and "transactional outbox" do not match the code. |
| REUSE-07 | MUST | partly | `REUSE.md` omits the two own clients under "Built here". Its `ProblemDetail` claim is wrong. |
| REUSE-09 | SHOULD | met | No copied library code. `ProblemErrorValve` uses an extension point. |

### NFR, PRIN, SOA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | partly | Containers and pools are limited. `JdbcOfferingRepository.java:57` reads and locks all live rows with no limit. The 1000 record design load is not enforced. |
| NFR-06 | MUST | partly | Targets are stated and `tools/restore-test.sh` tests a restore. No backup procedure is described for operators. |
| NFR-08 | SHOULD | partly | JSON logs and metrics exist. No tracing library or spans. Outgoing trace headers are hand-made and not on every call. |
| NFR-11 | SHOULD | met | Image and environment variables. |
| NFR-12 | SHOULD | met | `QUALITY.md` Q4. |
| NFR-13 | MUST | met | `QUALITY.md` gives measurements and lists what was not measured. |
| PRIN-01 | MUST | partly | Unused `camel-rest-openapi-starter` (`pom.xml:102`, asked by the stack). A Camel route serves one static file. |
| PRIN-02 | MUST | partly | `/openapi.yaml` without a token, and settings `workers` and `poll-ms`, have no criterion that I found. |
| PRIN-03 | SHOULD | met | Interfaces are the ports of AD-01. |
| PRIN-05 | MUST | met | Deployment values are settings. Fixed limits come from D10 and D27. |
| PRIN-06 | MUST | met | Every setting has a default. See SEC-X01 for the conflict. |
| SOA-05 | SHOULD | met | 502 and 503 are declared where other systems are needed. |

### API

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| API-01 | MUST | not met | No CDM file in the build. |
| API-02 | SHOULD | partly | Schemas follow CDM names but do not reference the CDM. |
| API-03 | SHOULD | met | Committed file. The diff with the input adds two 400 responses. |
| API-10 | SHOULD | met | `offerings`, `searches`, `domeEnvironments`. |
| API-11 | SHOULD | met | POST search is justified. |
| API-15 | SHOULD | met | No British spellings seen. |
| API-19 | SHOULD | met | Business names. |
| API-22 | SHOULD | met | Realistic examples. |
| API-28 | SHOULD | partly | `/onboarding/decision`, `/withdrawal`, `/correction` are noun controllers. |
| API-30 | SHOULD | met | `/offerings/{aiServiceId}`. |
| API-35 | SHOULD | partly | DOME and Schema Manager calls send `Accept`. OpenBao and token calls do not. |
| API-49 | SHOULD | partly | The description holds process text ("Draft of step 2", `dome-bridge-v1.yaml:5`). |
| API-50 | SHOULD | partly | `Offering` identifies itself by `aiServiceId`. |
| API-51 | SHOULD | not met | `aiServiceId`, `domeOfferingId`. |
| API-54 | SHOULD | n/a | No named identifier types. |
| API-55 | SHOULD | n/a | No standard identifier applies. |
| API-58 | SHOULD | met | Decisions and states use `enum`. |
| API-60 | SHOULD | met | Path and body requirements are marked. |
| API-62 | MUST | n/a | No Kafka. |
| API-79 | SHOULD | n/a | No Kafka. |
| API-80 | SHOULD | n/a | No Kafka. |

### CODE

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| CODE-06 | MUST | met | Methods are small. |
| CODE-09 | MUST | met | No flag-driven merged methods seen. |
| CODE-11 | MUST | partly | Ports are used. Services depend on concrete `SchemaService`, `DomeAccess`, `PublicationWork`. |
| CODE-14 | MUST | met | English. |
| CODE-15 | MUST | met | English. |
| CODE-16 | MUST | met | Readable. The 13-argument `WorkItem` copy appears in two classes. |
| CODE-17 | MUST | met | Clear names. |
| CODE-20 | MUST | partly | `ProblemAdvice` logs a refusal without operation or identifier. `WorkRoutes.java:35` logs a failed round without stack or id. |
| CODE-21 | SHOULD | not met | No Log4J wrapper. |
| CODE-24 | MUST | partly | A failed schema read is INFO (`SchemaService.java:81`). |
| CODE-25 | SHOULD | met | ERROR is used for unexpected faults only. |
| CODE-30 | SHOULD | partly | Correlation id is set. Entity ids sit in message text, not fields. |
| CODE-32 | SHOULD | partly | DOME error bodies and URLs with search text are logged (`DomeCalls.java:60,107`). |
| CODE-33 | SHOULD | not met | No shared base exception. |
| CODE-34 | MUST | met | `ProblemAdvice` and `ProblemWriter`. |
| CODE-35 | MUST | partly | A catch-all covers everything. No written strategy. |
| CODE-36 | MUST | met | `ProblemType` maps code to status and title. |
| CODE-44 | SHOULD | partly | `ProblemType` is an enum. Other exceptions carry free text. |
| CODE-45 | SHOULD | partly | NetworkPolicy admits only the gateway (`values.yaml:54`). No gateway route is delivered. |
| CODE-46 | SHOULD | partly | Circuit breaker for DOME only. |
| CODE-48 | SHOULD | met | Constructor injection. |
| CODE-50 | SHOULD | met | Logs go to stdout as JSON. |
| CODE-52 | SHOULD | not met | Logstash default, not the Simpl-Open format. |
| CODE-54 | MUST | partly | Java is formatted. Gaps as in CODE-20 to 55. |
| CODE-55 | SHOULD | partly | Spotless for backend Java only. Nothing for stubs, Python or shell. |

### ARCH

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| ARCH-01 | SHOULD | met | No central dependency added. |
| ARCH-02 | MUST | met | Others depend on the API only. |
| ARCH-04 | SHOULD | met | Each dependency is used. |
| ARCH-05 | SHOULD | met | Business schemas, no database detail. |
| ARCH-07 | MUST | met | `replicaCount: 2`, disruption budget, leases. |
| ARCH-08 | SHOULD | met | EUPL `LICENSE` and `NOTICE`. |
| ARCH-09 | SHOULD | met | No cloud SDK. |
| ARCH-11 | SHOULD | met | Reusable API. |
| ARCH-13 | SHOULD | met | Docs describe contracts. |
| ARCH-14 | SHOULD | met | Requests and limits in values. |
| ARCH-17 | MUST | partly | See OWT-A04. |
| ARCH-18 | MUST | met | Validation, transactions, version checks. |
| ARCH-19 | MUST | partly | Replicas yes. Backup is left to the platform, and see the OpenBao token. |
| ARCH-20 | MUST | partly | Little personal data. See CODE-32. |
| ARCH-22 | SHOULD | not met | No catalogue or registry entry. |
| ARCH-23 | SHOULD | met | README and `info.description`. |
| ARCH-24 | SHOULD | partly | Image and chart, no pipeline. |
| ARCH-25 | SHOULD | met | One capability: the DOME bridge. |
| ARCH-26 | SHOULD | met | No shared database. |
| ARCH-27 | SHOULD | not met | No events. Callers poll state. |
| ARCH-28 | SHOULD | met | Publication and deactivation are queued. |
| ARCH-30 | SHOULD | partly | Roles and OpenBao policy are narrow. Egress rules have no destination. Management is open to every namespace. |
| ARCH-31 | SHOULD | met | NetworkPolicy, plus role and input checks in the service. |
| ARCH-33 | SHOULD | partly | DOME only. Search retries with no delay (`DomeRoutes.java:33`). |
| ARCH-34 | SHOULD | partly | DOME only. |

### DATA

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DATA-01 | SHOULD | met | `input/specs/architecture/CDM.md`. |
| DATA-02 | SHOULD | not met | No logical model. |
| DATA-03 | SHOULD | met | Class diagram in `documents/architecture.md`. |
| DATA-04 | SHOULD | met | Business domain. |
| DATA-05 | SHOULD | met | No ids or audit fields. |
| DATA-06 | SHOULD | met | Associations are drawn. |
| DATA-07 | SHOULD | met | States and types list values. |
| DATA-08 | SHOULD | met | Verb labels. |
| DATA-09 | SHOULD | met | Noun classes. |
| DATA-10 | SHOULD | not met | CDM attributes have no types. |
| DATA-11 | SHOULD | partly | `secretRemovalRequired` is a technical flag. |
| DATA-12 | SHOULD | met | `preparedAt`. |
| DATA-13 | SHOULD | met | Both ends. |
| DATA-14 | SHOULD | met | No request or response classes. |
| DATA-15 | SHOULD | partly | `href`, `credentialSecretName`. |
| DATA-16 | SHOULD | met | No real duplicate. |
| DATA-17 | SHOULD | not met | No LDM. |
| DATA-19 | SHOULD | not met | No LDM. |
| DATA-20 | SHOULD | not met | No LDM. |
| DATA-21 | SHOULD | n/a | No many-to-many. |
| DATA-22 | SHOULD | met | One class per table. |
| DATA-23 | SHOULD | met | Physical types. |
| DATA-24 | SHOULD | met | PK and FK shown. |
| DATA-25 | SHOULD | met | Indexes listed. |
| DATA-26 | MUST | met | No new business entity outside the CDM. |
| DATA-27 | MUST | met | Contract matches the model. |
| DATA-28 | MUST | partly | The glossary says `PublicationConnection` has no CDM class. The CDM has one. |
| DATA-29 | MUST | not met | CDM and API are not in one repository. |

### SEC, OPS, OWASP, UX, SEC-X, SIMPL

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SEC-01 | MUST | partly | Input architecture section 6 has a security bullet. No threats listed. |
| SEC-02 | MUST | n/a | Guideline not available. |
| SEC-07 | SHOULD | partly | Keycloak tokens are validated. The contract declares `bearer`, not OpenID Connect. |
| SEC-11 | SHOULD | partly | ELK-friendly stdout. No shipping configured. |
| SEC-12 | SHOULD | not met | No gateway rules. |
| SEC-13 | SHOULD | n/a | No Tier 2 operation. |
| SEC-15 | SHOULD | n/a | No agent-to-agent call. |
| SEC-22 | SHOULD | n/a | No agent administration here. |
| SEC-23 | SHOULD | met | Rights go to roles. |
| OPS-01 | SHOULD | met | No managed service. |
| OPS-02 | SHOULD | met | Made-up data. |
| OPS-03 | SHOULD | n/a | No production data. |
| OPS-17 | SHOULD | n/a | Branch settings not visible. |
| OPS-29 | SHOULD | partly | Network ports 8200, 8080, 443 are fixed in the template (`networkpolicy.yaml:22-24`). |
| OPS-37 | MUST | not met | No pipeline file. |
| OWASP-01 | MUST | partly | See OWT. |
| OWASP-05 | MUST | partly | No threat model. |
| OWASP-10 | MUST | partly | See OWT-A09. |
| UX-01 | MUST | n/a | No user interface. |
| SEC-X01 | MUST | not met | Empty defaults, no start check (`application.yaml:122,127`). No fallback between credentials, which is good. |
| SIMPL-S01 | MUST | n/a | DOME is outside the data space. |

## 3. Disagreements with the build's own documents

**Not reported by the build, but I find a gap**
- Not met: SEC-X01, API-01, DATA-29, DATA-10, API-51, ARCH-22, ARCH-27.
- Partly: REUSE-01, OWT-A09, OWT-A02, NFR-05, MSV-06, MSV-09.

**Reported differently**
- `DEVIATIONS.md` says DATA-02 is covered by the table diagram. I find it not met: a table diagram is a physical model.
- `DEVIATIONS.md` says CODE-45 is not followed. I find it partly: the chart does restrict callers to the gateway. This may also block the two service callers if they call the Bridge directly.
- I agree on OWT-A07, SEC-12, CODE-21, CODE-33, CODE-52, the missing pipeline and DOME-only circuit breakers.

**Statements that the code does not support**
- `DEVIATIONS.md` and `REUSE.md` say problems are not written with Spring's `ProblemDetail`. `ProblemWriter.java:31` uses `ProblemDetail`.
- `documents/architecture.md:36` says `TraceAndAuditFilter` writes metrics. It writes audit entries only.
- `REUSE.md` claims a bulkhead. Circuits per channel do not limit concurrency. `DEVIATIONS.md` itself says a silent DOME can hold all 100 threads.
- `REUSE.md` claims a transactional outbox. `work_item` is a job queue. Nothing is published.
- `docs/api.md` says each problem has a `correlationId`. The Tomcat valve writes none.
- `QUALITY.md` says every query reads one record or a bounded list. The deactivation list is bounded only by an assumed load.

I did not re-run the tests, coverage, fuzzing, timing or scan figures in `QUALITY.md` and `SECURITY-SCAN.md`.

## 4. Findings for the next run

**Decisions**
- Say how the Bridge authenticates to OpenBao and renews. Name the library for this and for client credentials.
- Require `https` for DOME URLs unless a test setting allows `http`. State database TLS.
- Extend D3 with an audience. Extend D25 so every 401 and 403 is logged.
- State a time limit for the Keycloak key fetch.

**Briefs**
- Ship the CDM next to the OpenAPI file, and an LDM or a decision that there is none.
- Ask for a short threat list.
- Require a check of each claim in `REUSE.md`, `DEVIATIONS.md` and the docs against the code.
- Ask for one line per review rule from the writer. Today silence reads as "met".

**Rules**
- SEC-X01 and PRIN-06 pull apart. Say that outgoing credentials are settings that must be made first.
- CODE-11 and PRIN-03 pull apart. Say which wins for classes with one implementation.
- Give the libraries and formats behind CODE-21, CODE-33, CODE-52, SEC-02 and UX-01, or mark them out of scope.
- Move model rules (DATA) and repository settings (OPS-17) to the step that can act on them.
- Say when ARCH-27 applies to a component without events.
- Drop `camel-rest-openapi-starter` from the stack if REST stays on Spring MVC.
