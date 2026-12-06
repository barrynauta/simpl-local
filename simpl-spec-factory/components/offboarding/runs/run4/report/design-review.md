# Design review

I reviewed the 153 `review` rules that include step 70, using only the build code, config, docs and the decisions. I read `REUSE.md`, `QUALITY.md` and `DEVIATIONS.md` only after forming my own verdicts. I did not run anything and did not open `tests/` or `report/`.

## 1. In short

**Verdict counts.** MUST: 56 rules reviewed, 28 met, 16 partly, 3 not met, 9 not applicable. SHOULD: 97 rules reviewed, 52 met, 20 partly, 12 not met, 13 not applicable. By prefix, MACH, MSV, OWT, OWA, REUSE and NFR mostly land on met or partly. The rules the build marks as met but that fail on a check:

- API-80 and API-79 (topic naming).
- CODE-11, CODE-45 and CODE-46.
- The "Not applicable" rows in section 2 sit with the infrastructure and Helm rules (ARCH-14, ARCH-22, CODE-45, OPS-*, SEC-12, SEC-13).

**The five most important findings:**

1. **Hand-built infrastructure where the platform offers a library.** The build has its own:
   - retry loop with backoff (`NeighbourHttp.send`), although Resilience4j is already a dependency and has a Retry module;
   - trace-context generator (`CallContext`, hand-made `traceparent`), instead of Micrometer Tracing or OpenTelemetry;
   - query-string parser (`QueryStrings`);
   - route table and gate filter (`Routes`, `RequestGateFilter`) that duplicate Spring MVC mapping;
   - CIDR matcher (`HostPolicy`).
   `REUSE.md` names none of these as build-instead-of-reuse decisions.
2. **Unbounded growth and unbounded per-run resources:**
   - `AgentClient.pinned` (a map keyed by host) and the circuit-breaker registry grow with every host seen.
   - `Jobs.purge()` builds a new DataSource on every run.
   - Only the backend container has a CPU limit. The others have memory limits only.
3. **`QUALITY.md` claims SpotBugs 4.9.3.0 at threshold High, but `backend/pom.xml` has no SpotBugs plugin.** The claim cannot be reproduced from the build.
4. **Management port exposure.** `SecurityConfig.managementChain` is `permitAll()` on port 8081. The compose file publishes it as 8487, and `OFFBOARDING_TEST_CLOCK=true` puts a state-changing `PUT /test/clock` on that port for every backend service. The Dockerfile default is false, but the safe default depends on the compose file.
5. **Configuration and secrets.** `application.yml` carries default secrets and test URLs (`password: ${...:offboarding}`, `http://stubs:8080`). `Jobs.jdbcUrl()` reads `System.getenv` directly and bypasses `OffboardingProperties`.

## 2. Verdicts

Key: M = met, P = partly, N = not met, NA = not applicable.

**DDD**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| DDD-03 | MUST | M | `docs/glossary.md` has a "Model class" column; `docs/data-model.md` maps CDM to API to store. |
| DDD-14 | MUST | M | The API uses its own terms (`offboardings`, `ForcedOffboardingRequest`). The neighbour path `activeContractSummary` stays inside `AgentClient`. |

**MACH**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MACH-01 | SHOULD | M | Own `backend/Dockerfile`, own compose service and image. |
| MACH-02 | MUST | M | Neighbours are reached only over HTTP and Kafka. Grants are per role on the component's own store. |
| MACH-03 | MUST | M | `openapi/offboarding-v1.yaml` is committed source and has no springdoc; `docs/asyncapi.yaml` is present. |
| MACH-06 | SHOULD | M | State is in Postgres: `offboarding_lock`, `outbox`, `SKIP LOCKED`, advisory locks. The token cache and `pinned` map are per instance but harmless. |
| MACH-07 | MUST | P | Env-driven, but `application.yml` defaults include secrets and stub URLs. `Jobs.jdbcUrl` reads the environment directly. Compose holds test secrets. |
| MACH-09 | SHOULD | M | `server.shutdown: graceful`, `timeout-per-shutdown-phase: 20s`, `stop_grace_period: 25s`, `ExitOnOutOfMemoryError`, no fixed replica count. |

**MSV**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| MSV-02 | MUST | M | `V1__schema.sql` and the per-role grants (`DatabaseGrantsTest`). |
| MSV-04 | MUST | NA | The component only produces. It sets an `eventId` header for the downstream consumer's deduplication (`Jobs.publishQueued`). |
| MSV-06 | MUST | M | `call-timeout`, `retry-waits`, `Deadline`, a breaker per agent host, and an outcome of `NOT_POSSIBLE` or 503. |
| MSV-09 | MUST | M | `CorrelationFilter`, MDC, header on every outbound neighbour call, and Kafka headers. It is deliberately withheld from agents (privacy). |
| MSV-10 | SHOULD | M | `logback-spring.xml` (Logstash JSON); the Prometheus `/metrics`; `offboarding_*` counters. |

**OWT / OWA**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| OWT-A02 | MUST | P | Only `health` and `prometheus` are exposed. The management port is `permitAll` and published (8487), and the test-clock admin endpoint is switched on in compose. |
| OWT-A04 | MUST | P | The stack serves plain HTTP (E106); mTLS is used to agents; no custom crypto beyond a SHA-256 hash for `credentialId`. |
| OWT-A07 | MUST | P | `SecurityConfig.jwtDecoder` checks signature, issuer, audience and expiry; tokens are in headers only. There is no rate limit on repeated 401s. |
| OWT-A08 | MUST | M | The agent server certificate is bound to a credential id (`peerCredentialId`). JSON is parsed into trees, not into typed objects. |
| OWT-A09 | MUST | P | `offboarding_refused_calls` is counted and the user id is logged. No alert rule is delivered, and failed-auth detail is not logged. |
| OWT-A10 | MUST | M | The system fails closed (`NOT_POSSIBLE`, 503). Start and end entries, the recovery job and void entries leave no half-done state. |
| OWA-API8 | SHOULD | P | The spec declares an https server. CORS is disabled by default, but the API states no CORS decision. The stack uses HTTP. |

**REUSE**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| REUSE-01 | MUST | M | Spring Security resource server with `NimbusJwtDecoder`; the audience validator is a three-line addition. |
| REUSE-02 | SHOULD | P | Jackson and `java.time` are used. Own `QueryStrings` split/decode, own CIDR parsing in `HostPolicy`, and own base58 (no common library, acceptable). |
| REUSE-03 | SHOULD | P | Postgres, Kafka and Keycloak are reused. A table-based lock (`offboarding_lock`) and a hand-made outbox sit beside advisory locks. The outbox is a named pattern; the TTL lock is arguable. |
| REUSE-04 | MUST | M | OAuth 2.0 and OIDC, RFC 9457 problem details, OpenAPI. |
| REUSE-05 | SHOULD | P | Each catalogue entry is handled in `REUSE.md`. The unreachable libraries are justified. |
| REUSE-06 | SHOULD | P | Outbox, circuit breaker and bulkhead-like bounded pools are named. The retry loop is home-grown despite a standard Retry module. |
| REUSE-07 | MUST | P | `REUSE.md` exists and is mostly true, but it omits the hand-built items listed in section 1, finding 1. |
| REUSE-09 | SHOULD | M | No vendored or forked framework code. |

**NFR**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| NFR-05 | SHOULD | P | Bounded: Tomcat thread/connection limits, `ThreadPoolExecutor` with `ArrayBlockingQueue`, `maxItems`, `LIMIT ?`. Unbounded: `pinned`, the breaker registry, and a per-run DataSource. CPU limit on the backend only. |
| NFR-06 | MUST | N | No availability target, RTO or RPO. `operations.md` says "not set"; there is no restore procedure. |
| NFR-08 | SHOULD | P | Structured logs with a correlation id and metrics exist. Trace context is hand-generated and no spans are exported. |
| NFR-11 | SHOULD | P | Container image, env config. Hard-coded stack defaults in `application.yml`. |
| NFR-12 | SHOULD | P | Design load is described in `Q105` of the decisions; the build docs do not restate it. State is documented. |
| NFR-13 | MUST | NA | Judged in step 70 report (not read). |

**SOA, API, CODE, ARCH, DATA, SEC, OPS, OWASP, UX**

| Rule | Level | Verdict | Evidence |
|---|---|---|---|
| SOA-05 | SHOULD | M | Reads (GET) need only the store; agent calls degrade to `NOT_POSSIBLE`. |
| API-01 | MUST | M | `docs/data-model.md` has a CDM next to `docs/openapi.yaml`. |
| API-02 | SHOULD | M | Schemas reuse the CDM names (mapping table). |
| API-03 | SHOULD | M | Committed source, no springdoc. |
| API-10, 11, 28, 30 | SHOULD | M | `/participants/{id}/offboardings` is a collection. POST creates; GET reads. Detail paths use `{offboardingId}`. |
| API-15, 19, 22, 49, 50, 51, 54, 55, 58, 60 | SHOULD | M | Spec-supplied, hand-written contract; `info.description` states business purpose; enums and `required` are present. |
| API-35 | SHOULD | M | `Accept: application/json` is sent in `NeighbourHttp` and `AgentClient`. |
| API-62 | MUST | M | `docs/asyncapi.yaml` is present. |
| API-79, 80 | SHOULD | N | The topic is `notifications`, unprefixed. No Helm values or namespace prefix. |
| CODE-06, 09 | MUST | P | Mostly small methods. `OffboardingService` and `Recorder` mix lock, check and record in long flows. |
| CODE-11 | MUST | N | Concrete collaborators (stated in `DEVIATIONS.md`). |
| CODE-14, 15, 16, 17 | MUST | M | English identifiers and comments; one naming oddity (`static_` in `Routes.Operation`). |
| CODE-20, 24, 25, 30 | MUST/SHOULD | P | Error paths log only the exception class and attempt id, which diagnoses poorly. Levels are sensible; MDC context is set. |
| CODE-21, 50, 52 | SHOULD | P | JSON to stdout via Logstash; the Simpl wrapper format is not confirmed. |
| CODE-32 | SHOULD | M | Recipient and body are not logged. |
| CODE-33, 34, 35, 36, 44 | MUST/SHOULD | M | One `@RestControllerAdvice`, `ApiException`, a `ProblemType` enum. The shared Simpl base exception is not used (not available). |
| CODE-45 | SHOULD | NA | No Helm chart; the gateway is out of scope. |
| CODE-46 | SHOULD | M | The breaker is per agent host. Neighbour calls (IdP, Catalogue) have none. |
| CODE-48, 54, 55 | MUST/SHOULD | P | Constructor injection throughout. Formatters (Spotless, Prettier) are not configured. |
| ARCH-01, 02, 04, 05, 08, 11, 13, 23, 24, 25, 26 | SHOULD/MUST | M | Single capability; own image and store; EUPL stated in the OpenAPI; business-oriented API. |
| ARCH-07 | MUST | P | Design allows more than one replica (locks in the store, `SKIP LOCKED`). The stack runs one backend replica, plus `backend-short` as a second instance. |
| ARCH-09 | SHOULD | M | No cloud SDKs. |
| ARCH-14 | SHOULD | N | No Helm chart. |
| ARCH-17, 18, 19, 20 | MUST | P | Confidentiality weakened by plain HTTP (see OWT-A04). Integrity good. Availability has no backup procedure (NFR-06). Privacy: recipient cleared once sent, not logged. |
| ARCH-22, 27, 28, 30, 31, 33, 34 | SHOULD | M | Roles and DB grants, checks in the service plus gateway-ready design, retries and breaker exist. No service registry entry (ARCH-22 N). |
| DATA-01, 02, 03 | SHOULD | M | `docs/data-model.md` has CDM, logical and physical parts. |
| DATA-04 to DATA-16 | SHOULD | P | The CDM is a UML class diagram and uses business names. It still lists `id`, `requestedAt` and `status` attributes, and mixes `isAuthority`/`recovered` booleans (DATA-05, 11). |
| DATA-17 to DATA-25 | SHOULD | P | Logical and physical models are tables and prose, not UML class diagrams (DATA-17, 22). |
| DATA-26 to DATA-29 | MUST | M | CDM and API live together in `docs/`. |
| SEC-01 | MUST | M | `docs/threat-model.md` (STRIDE). |
| SEC-02 | MUST | NA | Document not available. |
| SEC-07 | SHOULD | M | The API declares OAuth2; Keycloak tokens are validated. |
| SEC-11, 12, 13, 15 | SHOULD | NA | No ELK, gateway or shared mTLS client in this build (not reachable). |
| SEC-22, 23 | SHOULD | NA | No admin accounts or roles hierarchy to configure. |
| OPS-01 | SHOULD | M | No OVH managed services. |
| OPS-02 | SHOULD | M | Synthetic fixtures. |
| OPS-03, 17, 29 | SHOULD | NA | No production data, no GitLab, no agent-level chart. |
| OPS-37 | MUST | N | No pipeline (`DEVIATIONS.md`). |
| OWASP-01 | MUST | P | Covered by OWT-A02 to A10 above. |
| OWASP-05 | MUST | M | `threat-model.md`. |
| OWASP-10 | MUST | P | Refusals are logged and counted; no alert is shipped. |
| UX-01 | MUST | NA | UX guidelines not available. |

## 3. Disagreements with the build's own documents

- **QUALITY.md says SpotBugs ran at threshold High with 0 findings.** There is no SpotBugs plugin in `pom.xml`. Treat the claim as not reproducible.
- **REUSE.md lists "retries with backoff" under reused patterns.** The retry is hand-written in `NeighbourHttp.send` and `AgentClient.callWithRetries`. Only the circuit breaker comes from Resilience4j.
- **REUSE.md is silent on** the hand-built query parser, route table, trace-context generator and CIDR matcher. REUSE-07 is therefore partly met, not met.
- **DEVIATIONS.md lists ARCH-07 as not met.** I rate it partly: the design supports more than one replica, and the stack shows two instances sharing a store.
- **DEVIATIONS.md lists REUSE-02 as a deviation for the unreachable libraries.** I accept the reason, but REUSE-02 is also hit by the home-grown parsers.
- **DEVIATIONS.md says "135 MUST" were reviewed by group.** It does not mention NFR-06 consequences for ARCH-19, which I rate partly.
- **Where I am more lenient than the build:** CODE-11 (concrete Spring beans are normal; rating it not met follows the letter of the rule).

## 4. Findings for the next run

1. **Pin the Resilience4j retry and Micrometer Tracing as catalogue entries.** The catalogue should say "retries and breakers: Resilience4j; trace context: Micrometer Tracing or OpenTelemetry" so hand-written versions need a stated reason.
2. **Require a "built instead of reused" table in `REUSE.md`.** One row for every class over about 50 lines that does parsing, routing or networking.
3. **Add an unbounded-collection check at step 50.** Grep for static or field `Map`/`List` caches with no eviction, and for per-run resource construction (DataSource, HttpClient).
4. **Make the claim in `QUALITY.md` checkable.** Each tool claim must name the config file or the command and its output file. A claim with no matching config fails.
5. **Default-safe management port.** Add a rule: any state-changing endpoint on the management port must be absent from the compose file's default profile, or behind an explicit test profile.
6. **Decide what to do with missing platform pieces** (Helm, pipeline, gateway, ELK): the rules API-80, ARCH-14, CODE-45, OPS-17, OPS-29 and OPS-37 should be marked not applicable in the input for a stack-only build, so they stop showing as deviations.
7. **Give NFR-06 a default.** The brief should supply availability, RTO and RPO, or say the build must state a proposed value and mark it provisional.
8. **CDM style.** The next brief should say that logical and physical models must be UML class diagrams, and that CDM attributes must exclude ids and audit fields unless the decisions say otherwise.
