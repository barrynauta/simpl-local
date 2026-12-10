# Reuse

One line per entry of `input/reuse-catalogue.yaml`, then the Simpl libraries of the technology stack.

| Catalogue entry | Used? | How, or why not |
|---|---|---|
| identity-provider (Keycloak) | Yes | Keycloak 26.8.2 realm `simpl` issues operator tokens, service tokens (client credentials, five scopes) and the token exchange; the backend validates tokens itself. |
| api-gateway-authorisation (Spring Cloud Gateway) | No, by design of the test stack | The gateway sits in front of the component in an agent; the factory stack calls the backend directly. The backend still enforces token and role itself (defence in depth, ARCH-31). |
| secrets-and-keys (OpenBao) | No, deviation | Secrets come from environment variables (.env in the test stack, a Kubernetes secret in the chart). OpenBao is not part of the build profile; no secret is in configuration files or the jar. |
| certificate-authority (EJBCA) | No, deviation | The test CA and the GA client certificate are made by the `certs` init container (openssl). The backend only reads PEM files. |
| relational-store (PostgreSQL) | Yes | PostgreSQL 16 for attempts, lock, forced requests, outbox and ShedLock (E104). |
| messaging (Kafka) | Yes | Apache Kafka 4.1; e-mails as `EmailNotification` on topic `notifications` (I12). |
| rdf-store (Fuseki) | Not needed | No RDF data. |
| graph-index (Neo4j) | Not needed | No graph data. |
| object-storage (MinIO) | Not needed | No objects. |
| dataspace-connector (EDC) | Not needed here | Contract counts come from each agent's Contract Manager (I10), stubbed by nginx agents. |
| http-client (simpl-http-client) | No, deviation | The outgoing calls need per-call deadlines, response size limits, an mTLS client with a guarded DNS resolver and a certificate binding check, and token exchange. Spring RestClient on Apache HttpClient 5 plus Spring Security OAuth2 client cover this; simpl-http-client was not reachable as a documented artefact in the stack file. |
| participant-shared-code (participant-common*) | No | Not named in the participant management stack file; the participant DTOs this service needs are four fields, mapped strictly in `ParticipantMapper`. |
| ui-components (participant-fe-components, Vue) | No | The UI stack is Angular with eUI (D160); see DEVIATIONS.md for eUI components. |
| architectural-patterns | Yes | Stateless service, outbox (asynchronous e-mail), retries with fixed waits, per-agent circuit breaker, least privilege database roles, defence in depth on tokens, graceful degradation (503 with recovery). |
| ticketing (UVdesk) | Not needed | Planned product, no use case here. |

| Simpl library (technology stack) | Used? | How, or why not |
|---|---|---|
| simpl-parent 3.3.0 | Yes | Maven parent: versions, Spotless, JaCoCo, log4j2 instead of Logback. |
| simpl-spring-boot-starter 3.3.0 | Partly | Kept: ObjectMapper, InstantSource, MicroserviceInfo, PageSerialization, Hibernate properties, TypedJwtBuilder. Excluded: RestExceptionHandler (its problem form has extra members; D4 wants exactly five), AuthorizationHeaderInterceptor (would forward the operator token to neighbours; m4 forbids), Notification (Kafka notification client with a different message shape), AuthService (needs a StringCodec bean and a user lookup this service does not have), LoggingHttp (logs bodies, which may carry personal data). |
| simpl-api-iaa 3.3.0 | No, deviation | Its generated clients cover the published Identity Provider and Users and Roles APIs, not the new operations this feature adds (participant status, credential lists by status, agents, PATCH credential, getUser with service scope). Own small DTOs and RestClient calls are used. |
| simpl-test-lib 3.3.0 | Declared (test scope) | Available to the tests; the tests mainly use Testcontainers, WireMock and Spring test. |
| Micrometer tracing | No, deviation | Removed: with Boot 4.1.2 the bridge clashed with the hand-written W3C traceparent rules (keep incoming trace id, new span id per call). Trace id and span id are handled in `CorrelationFilter` and `TraceHeaders` and written to MDC. |
