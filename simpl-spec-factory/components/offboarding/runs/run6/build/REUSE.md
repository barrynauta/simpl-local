# Reuse

One line per entry of the reuse catalogue (`input/reuse-catalogue.yaml`, rules REUSE-03, REUSE-05, D124), and per Simpl library of `input/technology-stack.yaml`. Checked against `offboarding-be/pom.xml` and `offboarding-fe/package.json`.

## Reuse catalogue

| Capability | Product | Used? | Why |
|---|---|---|---|
| identity-provider | Keycloak (OIDC) with the Simpl authenticator plugin | Used | Keycloak 26.4 runs in the stack (realm `simpl`); the backend validates its tokens and gets service and exchanged tokens from it; the UI logs in with keycloak-js. The Simpl custom authenticator plugin is not installed: not available in the build environment, and the flows here need only standard OIDC. |
| api-gateway-authorisation | Spring Cloud Gateway (Tier 1 gateway) | Not used | Not available in a stack-only build (D124, D158: SEC-12, SEC-13 not applicable). The backend checks tokens and role itself in `config/SecurityConfig` (E101), so it is safe with or without a gateway. |
| secrets-and-keys | OpenBao | Not used | Not available in the build environment. Secrets come from environment variables; the Helm values name a Kubernetes secret, which OpenBao can fill in deployment. |
| certificate-authority | EJBCA | Not used | Not available in the build environment. The `certs` init container (`stack/certs`) makes a test CA and the agent and GA certificates. In deployment EJBCA issues them; the code only reads PEM files (`OFFBOARDING_TLS_*`). |
| relational-store | PostgreSQL | Used | PostgreSQL 16 holds attempt entries, forced requests, the lock, the outbox and job locks (E104). |
| messaging | Apache Kafka | Used | Apache Kafka 4.0 (KRaft); the outbox relay publishes `EmailNotification` to topic `notifications` (I12). |
| rdf-store | Apache Jena Fuseki | Not used | No RDF data in this component. |
| graph-index | Neo4j | Not used | No graph data; the Catalogue owns its index. |
| object-storage | MinIO | Not used | No files are stored or exchanged. |
| dataspace-connector | Eclipse EDC behind the EDC Connector Adapter | Not used | The service does not exchange data; contract state is asked from each agent's Contract Manager (I10), which talks to the adapter on its own side (I11). |
| http-client | simpl-http-client | Not used | Not in `pom.xml`; treated as not available in the build environment (E110 allows the framework client then). Own code behind an adapter named after the library's role: `client/HttpCaller` (JDK HttpClient, time limits, retries) plus `client/AgentChecker` and `client/AddressGuard` for mTLS, certificate binding and address checks. Swap in simpl-http-client when it is reachable. |
| participant-shared-code | participant-common, participant-common-adapter, participant-common-tier2 | Not used | Not in `pom.xml`, not listed in the technology stack's Simpl libraries; treated as not available in the build environment. The parts needed (participant read, Tier 2 call) are own code in `client/Neighbours` and `client/AgentChecker`. |
| ui-components | participant-fe-components (Vue.js, PrimeVue, TailwindCSS) | Not used | The technology stack fixes Angular 21 with eUI for this micro-frontend (Simpl shell, module federation); a Vue component library cannot be used inside it. The UI uses `@eui/deps-base`. |
| architectural-patterns | Simpl-Open architectural patterns | Used | Stateless service with state in PostgreSQL; event-driven notice through an outbox and Kafka; least privilege (insert-only role, retention role); defence in depth (own token checks, address guard, certificate binding); retries and per-agent circuit breakers; graceful degradation (NOT_POSSIBLE, 503 before the mark, recovery job). |
| ticketing | UVdesk | Not used | Status planned upstream; no ticketing in this component. |

## Simpl libraries of the technology stack

| Library | Used? | Why |
|---|---|---|
| simpl-parent 3.3.0 | Used | Maven parent of `offboarding-be`; manages Spring Boot 4.1.2 and the versions. |
| simpl-spring-boot-starter 3.3.0 | Used, partly | On the class path for common configuration. Its Tier 1 gateway header codec (`AuthServiceAutoConfiguration`) is excluded in `application.yaml`, because the service validates tokens itself (E101). |
| simpl-api-iaa 3.3.0 | Declared, not used in code | In `pom.xml` (with build-time tooling excluded). The code calls the Identity Provider and Users and Roles through its own JSON client in `client/Neighbours`, because the new operations of this feature (status, tier1Users, credential reason) are not in the published generated clients. |
| simpl-test-lib 3.3.0 | Declared (test scope) | In `pom.xml`; the tests use JUnit 5 and an own `StubServer`. |
