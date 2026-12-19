# Reuse

Every capability of `input/reuse-catalogue.yaml` and what this build does with it.

| Capability | Catalogue product | Used? | How, or why not |
|---|---|---|---|
| identity-provider | Keycloak | Yes | Keycloak 26.8.3 in the stack, realm `simpl` with roles CONTRACT_READ and CONTRACT_WRITE; both services verify its tokens (JWKS, issuer, audience). The Simpl custom authenticator plugin is not needed for password logins in tests. |
| api-gateway-authorisation | Spring Cloud Gateway (Tier 1) | No | Platform component in front of the services; not part of a component build. The services check credentials themselves (DEVIATIONS V6). |
| secrets-and-keys | OpenBao | No | Platform infrastructure. Secrets reach the services as environment variables, which is how the platform injects them (DEVIATIONS V7). |
| certificate-authority | EJBCA | No | Tier 2 mutual TLS is terminated by the connector and platform; the services do not handle certificates. |
| relational-store | PostgreSQL | Yes | PostgreSQL 16, one database and one user per service, Flyway migrations. |
| messaging | Apache Kafka | Yes | Kafka 4.3.1; the Contract Manager publishes e-mail notifications to the Notification Service topic (D20, D51). |
| rdf-store | Apache Jena Fuseki | No | No RDF data in this component. |
| graph-index | Neo4j | No | No catalogue index in this component. |
| object-storage | MinIO | Yes | Contract clause documents (D25), bucket versioning on. |
| dataspace-connector | Eclipse EDC behind the adapter | Yes, as a neighbour | The Contract Manager calls the connector adapter (stubbed in tests) and is called by it. |
| http-client | simpl-http-client | No | Not available from a public Maven repository and no source may be read in this build. Outgoing calls use Spring RestClient with the JDK client, timeouts and a circuit breaker; TLS and revocation checks would be added by swapping the request factory. Recorded as an open reuse item. |
| participant-shared-code | participant-common libraries | No | Same availability reason; the small shared parts (problem details, correlation, gate) live in the `common` module. |
| ui-components | participant-fe-components | Not applicable | No user interface is built here (backend services only). |
| architectural-patterns | Simpl-Open patterns | Yes | Microservices, stateless services, asynchronous processing (transactional outbox), event-driven notification, least privilege per key (D50), defence in depth. |
| ticketing | UVdesk (planned) | Not applicable | No support tickets in scope. |

Libraries (versions pinned in `pom.xml`): Spring Boot 4.0.9, ShedLock 7.12.0, Resilience4j 2.4.0, jsoup 1.24.1 (allow list), Apache Tika 3.3.3, MinIO client 8.6.0, java-uuid-generator 5.2.0, Nimbus JOSE via spring-security-oauth2-jose, Testcontainers 2.0.5.
