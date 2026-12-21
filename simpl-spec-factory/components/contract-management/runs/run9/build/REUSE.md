# Reuse (rules REUSE-03 and REUSE-05)

Per capability of `input/reuse-catalogue.yaml`: what this build reuses, and why not where it does not.

| Capability | Catalogue product | Used here | How or why not |
|---|---|---|---|
| identity-provider | Keycloak (OIDC) with the Simpl-Open authenticator plugin | Yes, Keycloak 26.7.2 | Realm `simpl` imported at start (`keycloak/simpl-realm.json`). The Simpl-Open custom authenticator plugin is not added: the build may not read programme source, and password login of the test users is enough for the criteria. Tokens are validated in the services with Spring Security's Nimbus decoder (JWKS, issuer, audience, expiry). |
| api-gateway-authorisation | Spring Cloud Gateway (Tier 1) | No | The component runs on its own (no gateway in the profile). Each service enforces roles and key scopes itself (`GateFilter`), which also holds behind a gateway (defence in depth). |
| secrets-and-keys | OpenBao | No | Not in the build profile. Secrets come from environment variables; the compose file holds test values only (see DEVIATIONS.md). In a deployment they come from OpenBao through the platform's injection. |
| certificate-authority | EJBCA | No | Tier 2 mutual TLS is outside the component's test stack (connector channel is stubbed). |
| relational-store | PostgreSQL | Yes, PostgreSQL 16 | One database and user per service, Flyway migrations. |
| messaging | Apache Kafka | Yes, Kafka 4.3.1 KRaft | Only for the email notification to the Notification Service's topic (D20, D51). |
| rdf-store, graph-index | Fuseki, Neo4j | No | Not needed by contract management. |
| object-storage | MinIO | Yes | Contract clause documents (D25), bucket versioning on. MinIO Java SDK 8.6.0. |
| dataspace-connector | Eclipse EDC behind the adapter | No (stubbed) | The connector is a neighbour; the stack stubs its endpoints (E6). The Contract Manager calls the adapter-facing paths only. |
| http-client | simpl-http-client | No | Not available to the build (no access to programme source or its artefact repository). Spring `RestClient` over the JDK `HttpClient` is used, with timeouts, no redirects and Resilience4j breakers (`NeighbourClient`). The Simpl TLS and revocation checks of that library are therefore not applied: recorded in DEVIATIONS.md. |
| participant-shared-code | participant-common libraries | No | Same reason as above (not available). The shared code of the two services lives in the `common` module. |
| ui-components | participant-fe-components | No | No front end in this run (D1). |
| architectural-patterns | Simpl-Open patterns | Yes | Named in `docs/architecture.md`: microservices, event-driven (Kafka email), asynchronous communication (outbox, task worker), stateless design, least privilege (one key per caller, D50), defence in depth, retries, circuit breakers, graceful degradation (500 with a problem answer, breakers half-open). |
| ticketing | UVdesk (planned) | No | Not relevant. |

Open-source libraries chosen instead of writing code (REUSE-01): Spring Boot 4.0.9 (web, JDBC, actuator,
OpenTelemetry, Kafka, Flyway), Spring Security OAuth2 JOSE (Nimbus) for JWT, Resilience4j 2.4.0 for breakers,
ShedLock 7.12.0 for the single-replica jobs, jsoup 1.23.2 for the HTML allow list, Apache Tika 3.3.0 for
document type detection, Jackson 3 for JSON, java-uuid-generator 5.2.0 for UUIDv7 and UUIDv5, the JDK
`MessageDigest` for SHA-256.
