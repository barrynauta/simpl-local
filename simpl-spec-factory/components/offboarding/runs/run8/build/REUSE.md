# REUSE

One row per capability of the reuse catalogue and per catalogue library (D124).

| Capability or library | Catalogue product | Decision in this build |
|---|---|---|
| identity-provider | Keycloak | Used: quay.io/keycloak/keycloak 26.4 in the stack, realms simpl and other, standard token exchange. |
| api-gateway-authorisation | Spring Cloud Gateway (Tier 1) | Not run (stack-only build, D124). The service checks token and role itself (Spring Security resource server). |
| secrets-and-keys | OpenBao | Not run. Secrets come from the environment only (MACH-07); stack.sh generates them per stack. |
| certificate-authority | EJBCA | Not run. A one-shot test CA (stack/certs, OpenSSL) issues the agent and GA certificates. |
| relational-store | PostgreSQL | Used: postgres 16, Liquibase migrations, least-privilege roles. |
| messaging | Apache Kafka | Used: apache/kafka 4.1.1 (KRaft), topic notifications. The Notification Service is not run (E105). |
| rdf-store | Apache Jena Fuseki | Not needed. |
| graph-index | Neo4j | Not needed. |
| object-storage | MinIO | Not needed. |
| dataspace-connector | Eclipse EDC | Not run; the agents' active contract check is a stub (D102). |
| http-client: simpl-http-client | Java library | Not used: not available in the build environment for this stack (only the OkHttp variant 2.x, built for Boot 3). Own code behind the adapter SimplHttpClientAdapter (client/SimplHttpClientAdapter.java, implemented by AgentContractClient with Apache HttpClient 5 and mTLS). |
| participant-shared-code: participant-common, participant-common-adapter, participant-common-tier2 | Java libraries | Not used: not available in the build environment. The participant model the service needs is small (client/ParticipantParser.java). |
| simpl-spring-boot-starter 3.3.0, simpl-api-iaa 3.3.0, simpl-test-lib 3.3.0, simpl-parent 3.3.0 | Simpl libraries of the stack (D160) | Used. Four starter auto-configurations are excluded with reasons in application.yaml (Authorization forwarding, Hibernate-based exception handler, Tier 1 AuthService codec). |
| COMMON_LOGGING 3.2.1 | Simpl logging | Used for JsonTemplateLayout; the service ships its own template that adds correlationId, traceId, spanId and the nested offboarding record (D139). |
| ui-components: participant-fe-components | Vue.js components | Not used: the stack decides Angular with eUI (technology-stack.yaml), and the Vue library does not fit an Angular remote. Own markup in offboarding-fe with eUI base styles (see UI-NOTES.md). |
| ticketing | UVdesk | Not needed. |

## Named patterns used

Stateless service; transactional outbox (e-mail); lease lock in the store (per participant); scheduled jobs under a
database lock (ShedLock); retries with bounded waits; per-agent circuit breaker; deadline propagation; least
privilege (database roles, token scopes); defence in depth (host allow list, blocked ranges, DNS pinning, certificate
binding); graceful degradation (NOT_POSSIBLE instead of a crash).
