# Reuse

One line per capability of `reuse-catalogue.yaml` (D124, REUSE-03, REUSE-05).

| Capability | Catalogue product | Used in this build |
|---|---|---|
| identity-provider | Keycloak | Used: Keycloak 26.2 container, realms `simpl` and `other`, token exchange (E101). The Simpl custom authenticator plugin is not available here and not needed by the service. |
| api-gateway-authorisation | Spring Cloud Gateway (Tier 1 gateway) | Not in the build (D124: platform rule). The service checks tokens itself (defence in depth). |
| secrets-and-keys | OpenBao | Not available in the build environment. Secrets come from environment variables and mounted files (E110). |
| certificate-authority | EJBCA | Not available. A test CA from `infra/certgen` stands in (E110). Revocation goes through the Identity Provider stub, as in AD-05. |
| relational-store | PostgreSQL | Used: PostgreSQL 16 (E104). |
| messaging | Apache Kafka | Used: Apache Kafka 4.0.2 through the plain Kafka client (E105). |
| rdf-store | Apache Jena Fuseki | Not needed by this component. |
| graph-index | Neo4j | Not needed by this component. |
| object-storage | MinIO | Not needed by this component. |
| dataspace-connector | Eclipse EDC behind the EDC Connector Adapter | Not called by this component; the Contract Manager calls it (I11). Stubbed. |
| http-client | simpl-http-client | Not available in the build environment. Apache HttpClient 5 stands in behind the adapter `client/SimplHttpClientAdapter`, with mTLS, the address policy and the credentialId binding. |
| participant-shared-code | participant-common, participant-common-adapter, participant-common-tier2 | Not available in the build environment. The few shared needs (problem bodies, correlation id) are own code in `web/`; no adapter was needed. |
| ui-components | participant-fe-components | Not available in the build environment. The UI uses the same stack (Vue 3, PrimeVue unstyled, Tailwind) with own components in `ui/src/components`. |
| architectural-patterns | Simpl-Open patterns | Used and named: stateless design, least privilege (database roles, scopes), defence in depth, zero trust towards agents (mTLS plus binding), retries, circuit breakers (Resilience4j), transactional outbox, graceful degradation (NOT_POSSIBLE, 503). |
| ticketing | UVdesk | Not needed by this component. |
