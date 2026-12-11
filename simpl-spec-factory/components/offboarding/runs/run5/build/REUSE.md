# Reuse

Reuse catalogue: `input/reuse-catalogue.yaml` (engine rules REUSE-03 and REUSE-05). Decision D124: for a library that is not available in the build environment, say so and name the own code behind an adapter. Code paths are relative to `work/`.

## One row per capability

| Capability | Need in this build | Choice | Where |
|---|---|---|---|
| Identity provider for operator login and tokens | Tier 1 login, roles, token exchange | Reused: Keycloak 26.5 (the product in the catalogue), realms `simpl` and `other`, imported at start. The Simpl custom authenticator plugin is not used. | `keycloak/realm-simpl.json`, `keycloak/realm-other.json`, `docker-compose.yml` |
| Role and token validation | Check the operator token | Own thin class on Spring Security's JWT decoder (library reuse), no filter chain | `backend/.../support/TokenValidator.java` |
| Relational store | Attempts, forced requests, lock, outbox | Reused: PostgreSQL 16 as a container. The shared Helm chart is not used (no Kubernetes here). Flyway for migrations. | `docker-compose.yml`, `postgres/init.sh`, `backend/src/main/resources/db/migration/V1__offboarding.sql` |
| Messaging | The e-mail notice | Reused: Apache Kafka (one KRaft broker), plain `kafka-clients` producer behind a transactional outbox. | `docker-compose.yml`, `backend/.../jobs/Jobs.java` |
| Certificates for mutual TLS to agents | Test CA, agent server certificates, GA client certificate | Not reused: EJBCA is not run. A small script makes a test CA with openssl. This is test material only. | `certgen/gen.py` |
| HTTP client | Calls to neighbours and agents with timeouts, retries, TLS | Own code on Apache HttpClient 5 and the JDK HttpClient (see library line below) | `backend/.../clients/NeighbourHttp.java`, `AgentClient.java` |
| Circuit breaker and retries | Per-agent breaker, retry waits | Library: Resilience4j circuit breaker; retries own code in the clients | `backend/.../clients/AgentClient.java` |
| Metrics | Prometheus metrics | Library: Micrometer with the Prometheus registry, served by a JDK HttpServer | `backend/.../ops/ManagementServer.java` |
| Logs | Structured JSON logs | Library: logstash-logback-encoder | `backend/src/main/resources/logback-spring.xml` |
| Trace context | W3C traceparent | Library: OpenTelemetry API and SDK trace | `backend/.../support/Tracing.java` |
| User interface | Participant list, dialogs | Reused libraries from npm: PrimeVue (unstyled) and TailwindCSS. The catalogue package `participant-fe-components` is not available. | `ui/` |
| Gateway authorisation | Tier 1 route rule for IATTR_M | Not applicable to a stack-only build (D124). The service validates the token itself (ARCH-31). | `QUALITY.md` |
| Secrets and keys | Secret storage | Not used. Test values are in `docker-compose.yml`. | `docker-compose.yml` |
| Neighbour components | Identity Provider, Catalogue, Onboarding, Users and Roles, Contract Managers, Notification Service | Stubs (D102, E102): WireMock | `stubs/`, `docker-compose.yml` |
| Architectural patterns | Retry, circuit breaker, stateless design, transactional outbox, least privilege, defence in depth | Patterns named in `architecture.md` and applied as named in the catalogue | `docs/architecture.md` |

## One line per reuse-catalogue library and product

| Catalogue entry | Status | Why |
|---|---|---|
| identity-provider (Keycloak) | used | Product named in the catalogue, run in a container. |
| api-gateway-authorisation (Spring Cloud Gateway) | not used | Rules SEC-12 and SEC-13 are not applicable to a stack-only build (D124). Own token validation instead. |
| secrets-and-keys (OpenBao) | not used | No secrets store in the stack; test values only. |
| certificate-authority (EJBCA) | not used | Not run in a stack-only build; a test CA from `certgen` replaces it. |
| relational-store (PostgreSQL, shared Helm chart) | used (product); chart not used | PostgreSQL runs as a compose service. The Helm chart is for Kubernetes. |
| messaging (Apache Kafka, shared Helm chart) | used (product); chart not used | Kafka runs as a compose service. |
| rdf-store (Apache Jena Fuseki) | not used | No RDF data in this component. |
| graph-index (Neo4j) | not used | No semantic query index in this component. |
| object-storage (MinIO) | not used | No files exchanged. |
| dataspace-connector (Eclipse EDC behind the adapter) | not used | Contract negotiations are read by the Contract Manager; the service only calls the Contract Manager (I10). |
| http-client (simpl-http-client) | not available in the build environment | Own code behind the clients `NeighbourHttp` and `AgentClient` (Apache HttpClient 5, mutual TLS, address checks, breaker). No adapter class carries the library name, see DEVIATIONS.md. |
| participant-shared-code (participant-common, participant-common-adapter, participant-common-tier2) | not available in the build environment | Own small classes in `support/` and `domain/`. |
| ui-components (participant-fe-components) | not available in the build environment | PrimeVue unstyled and TailwindCSS from npm with own components in `ui/src`; texts from `texts.json`. |
| architectural-patterns | used | Named in `docs/architecture.md`. |
| ticketing (UVdesk) | not used | Planned in the catalogue; not needed here. |
