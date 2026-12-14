# REUSE

Reuse choices for the Offboarding service (offboarding-be) and its participant list UI. One row per
capability of the project's reuse catalogue (`input/reuse-catalogue.yaml`), as D124 requires: used,
or not available in the build environment, with the own code behind an adapter named after the
library. Then the named patterns of REUSE-06 and where they are applied.

## Capabilities

| Capability | Catalogue product | Status in this build | Where / why |
|---|---|---|---|
| identity-provider | Keycloak (OpenID Connect) | used | Keycloak 26.2 in the stack, realm `simpl` and `other` (E101, E111). The service validates bearer tokens itself with NimbusJwtDecoder. |
| api-gateway-authorisation | Spring Cloud Gateway | not applicable | D124: SEC-12/SEC-13 gateway rules are not applicable to a stack-only build. The service enforces the IATTR_M role in its own SecurityFilterChain. |
| secrets-and-keys | OpenBao (Vault) | not available in the build environment | the test stack passes secrets as environment variables and PKCS#12 files under `certs/`; a Vault is not run. |
| certificate-authority | EJBCA | not available in the build environment | the build generates a test CA with openssl in `scripts/gen-certs.py`; EJBCA is not run. |
| relational-store | PostgreSQL | used | PostgreSQL 16 for the append-only store and the lock/outbox tables (E104, E125). |
| messaging | Apache Kafka | used | Apache Kafka 3.9.0 for the outbox relay to topic `notifications` (E105). The Notification Service itself is not run. |
| rdf-store | Apache Jena Fuseki | not applicable | offboarding stores no RDF. |
| graph-index | Neo4j | not applicable | offboarding does not query the federated catalogue index. |
| object-storage | MinIO | not applicable | offboarding exchanges no files. |
| dataspace-connector | Eclipse EDC | not applicable | offboarding reads contract state through the agent, not through the connector. |
| http-client | simpl-http-client | not available in the build environment | own adapters: `client.NeighbourHttpClient` (Spring RestClient) and `client.AgentHttpClient` (java.net.http with mTLS, truststore and the certificate-binding check). |
| participant-shared-code | participant-common, participant-common-adapter, participant-common-tier2 | not available in the build environment | own code; the shared Tier 1 JWT codec comes from simpl-spring-boot-starter instead. |
| ui-components | participant-fe-components (Vue.js) | overridden by D160 | D160 and the technology stack pick Angular with @eui/deps-base and keycloak-angular; see DEVIATIONS.md. |
| architectural-patterns | microservices, event-driven, asynchronous, stateless, least privilege, defence in depth, zero trust, retries, circuit breakers, graceful degradation | used | applied throughout: stateless service, transactional outbox, per-agent circuit breaker, bounded retries, ShedLock jobs. |
| ticketing | UVdesk | not applicable | planned capability, not part of this build. |

## Simpl libraries reused

| Library | Version | Used for |
|---|---|---|
| simpl-parent | 3.3.0 | parent POM, dependency and plugin management. |
| simpl-spring-boot-starter | 3.3.0 (managed) | common configuration, security codecs, structured log format. |
| simpl-api-iaa | (managed) | the published EmailNotification message model for the outbox. |
| simpl-test-lib | (managed) | test support. |

## Named patterns (REUSE-06)

| Pattern | Where |
|---|---|
| Transactional outbox | `store.JdbcOffboardingStore` writeStartAndOutbox / writeEndAndRelease; `service.OutboxRelayService` relays to Kafka. |
| Scheduled job lock | ShedLock in `config.SchedulingConfig`; every job runs under a lock (D140). |
| Circuit breaker | `client.AgentCircuitBreaker` per agent host, 5 consecutive failures (D147). |
| Retry with bounded waits | `client.NeighbourHttpClient` and `client.AgentHttpClient` (D126, D133). |
| RFC 9457 problem details | `web.Problems` and `web.GlobalExceptionHandler`; URN `urn:problem-type:simpl:offboarding:*`. |
| W3C trace context | `web.CorrelationFilter` and `observability.TraceContext` (traceparent, traceId, spanId). |
| Append-only event log | `attempt_start` and `attempt_end` are insert-only (AD-12, AD-24). |
| Four-eyes approval | `service.ForcedRequestService` create and confirm by two operators (AD-20). |
