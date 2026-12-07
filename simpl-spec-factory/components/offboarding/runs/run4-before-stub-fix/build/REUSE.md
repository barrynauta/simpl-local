# Reuse decisions (REUSE-01 to REUSE-07)

One line per catalogue entry of `input/reuse-catalogue.yaml`.

| Catalogue entry | Decision in this build |
|---|---|
| identity-provider (Keycloak) | Reused: Keycloak 26.8.2 container, realms simpl and other imported at start (E101, E111); tokens validated with Spring Security's resource server (REUSE-01). The custom authenticator plugin is not needed for password and client-credential test logins. |
| api-gateway-authorisation (Tier 1 gateway) | Not run (E101): the component validates every token itself (ARCH-31). |
| secrets-and-keys (OpenBao) | Not run: secrets come from environment variables and mounted files (E110); OpenBao is the production source. |
| certificate-authority (EJBCA) | Not called: a test CA generated at stack start by `stack/certgen` stands in (E110). |
| relational-store (PostgreSQL) | Reused: PostgreSQL 16 (E104), Flyway migrations, Spring JdbcClient. |
| messaging (Kafka) | Reused: Apache Kafka KRaft broker, topic notifications (E105); Spring Kafka producer with idempotence. |
| rdf-store (Fuseki) | Not applicable: the component stores no RDF. |
| graph-index (Neo4j) | Not applicable: no graph data. |
| object-storage (MinIO) | Not applicable: no files or objects. |
| dataspace-connector (EDC) | Not applicable: the contract check calls the Contract Manager summary of the agent over HTTPS (contract-manager OpenAPI), not the connector. |
| http-client (simpl-http-client) | Not reused: the library is not published to a public Maven repository reachable by this build. Used the JDK HttpClient (neighbours) and Apache HttpClient 5 (agents, for mTLS with a pinned address) with the E107 timeouts and retries. Listed in DEVIATIONS.md. |
| participant-shared-code (participant-common) | Not reused: not available from a public repository; the few shared types (participant status, roles) are local enums with the same values. Listed in DEVIATIONS.md. |
| ui-components (participant-fe-components, PrimeVue unstyled, Tailwind) | Partly reused: PrimeVue 4 unstyled and TailwindCSS from npm (E109); participant-fe-components itself is not on the public npm registry. |
| architectural-patterns | Reused: stateless service, outbox (AD-13), retries with backoff, circuit breaker (Resilience4j), graceful degradation (NOT_POSSIBLE), least privilege (database roles, one scope per token). |
| ticketing (UVdesk) | Not applicable: the component opens no tickets. |
