# Reuse

Choices against `input/reuse-catalogue.yaml` and decision E7. The build rule was: use the catalogue product
when it fits; when it does not, say why.

| Capability | Catalogue product | Used? | Notes |
|---|---|---|---|
| identity-provider | Keycloak | Yes | Keycloak 26.8.2, realm `simpl` imported at start (E1). The Simpl custom authenticator plugin is not added: eIDAS logins are simulated by the `authProvider` claim of the test user `eidas1`. |
| api-gateway-authorisation | Spring Cloud Gateway (Tier 1) | No | Not in this component's stack (E2). The backend validates tokens itself and enforces roles per operation, so it is safe with or without the gateway in front. |
| secrets-and-keys | OpenBao | No | The stack passes secrets through environment variables (E7 allows environment or OpenBao). Nothing secret is baked into an image. Test secrets are in `compose.yaml` and the realm file only. |
| relational-store | PostgreSQL | Yes | PostgreSQL 16 (E3), with a thin layer that applies current Alpine fixes (`images/postgres`). |
| messaging | Apache Kafka | No | E4: no broker in this build; notifications are mails through an outbox (D20, D71). |
| http-client | simpl-http-client | No | It is distributed only through the programme's repositories, which this build may not read. The framework `RestClient` (JDK HTTP client) is used with explicit connect and read timeouts, Resilience4j retries and circuit breakers (D23), and the JVM truststore for TLS. |
| participant-shared-code | participant-common libraries | No | Same reason as above; nothing in them was needed that the framework does not give. |
| ui-components | participant-fe-components | Partly | The library itself is not reachable for this build. The UI uses its underlying stack instead: Vue 3, PrimeVue in unstyled mode and Tailwind CSS, all from npm, so a later switch to the library is a swap of components, not a rewrite. |
| architectural-patterns | Simpl-Open patterns | Yes | Stateless service, retries, circuit breakers, graceful degradation (503 when the store is down), least privilege (non-root images, route table), defence in depth (token checks in the backend plus the UI guard). |
| certificate-authority, rdf-store, graph-index, object-storage, dataspace-connector, ticketing | | Not needed | Onboarding does not use these capabilities. |

## Libraries (not in the catalogue)

| Need | Library | Why this one |
|---|---|---|
| eIDAS signature check | EU DSS 6.5.1 | Required by D69 (the Commission's Digital Signature Service). |
| Scheduler lock | ShedLock 7.12.0 (JDBC) | E7 asks for the framework scheduler with a database lock. |
| Resilience | Resilience4j 2.4.0 | Timeouts, retries and circuit breakers for D23. |
| JSON logs | logstash-logback-encoder 9.0 | One JSON line per event (D29, D56). |
| Mail | Spring Boot mail (Jakarta Mail) | E7: the framework SMTP client. |
| Tests | JUnit 5, AssertJ, Testcontainers 2.0.5, WireMock 3.13.2, Nimbus JOSE | Real PostgreSQL, the same stub mappings as the stack, real signed tokens. |
| UI | Vue 3.5, vue-router 4.6, PrimeVue 4.5 (MIT, unstyled), Tailwind 4.3, keycloak-js 26.2, Vite 8 | Build profile; PrimeVue 5 was not taken because it adds a licence manager dependency. |
