# Reuse decisions (REUSE-07)

Per capability of `input/reuse-catalogue.yaml` and per other need of the component: what was reused, or why it was
built.

| Capability | Catalogue product | Choice in this build |
|---|---|---|
| identity-provider | Keycloak | Reused. Keycloak 26.8.2 in a container, realm `simpl` imported at start (E1). The Simpl custom authenticator plugin is not available outside the programme repositories, which this build may not read; the `authProvider` claim of eIDAS users comes from a user attribute mapper instead. |
| api-gateway-authorisation | Spring Cloud Gateway | Not run in the build (E2). The component validates tokens itself with Spring Security's resource server (D26), so it is safe with or without the gateway. |
| secrets-and-keys | OpenBao | Not run. Secrets come from environment variables (MACH-07, E7); the compose file holds test values only. In production the same variables are filled from OpenBao. |
| certificate-authority | EJBCA | Not needed: the component issues no certificates. The test CA for the https stub and the eIDAS test trust list are made with openssl by `tools/make-test-pki.sh`. |
| relational-store | PostgreSQL | Reused: PostgreSQL 16, one database `onboarding` (E3). Flyway for the schema. |
| messaging | Kafka | Not used: the component publishes and consumes no events (E4, D20). |
| rdf-store, graph-index | Fuseki, Neo4j | Not relevant to onboarding. |
| object-storage | MinIO | Not used: documents are at most 10 MiB and live in PostgreSQL (E3). |
| dataspace-connector | EDC | Not relevant to onboarding. |
| http-client | simpl-http-client | Not reused. The library is published only inside the programme repositories, which this build may not read or download. E7 allows the framework client with the same timeouts: JDK HttpClient with no redirects, explicit timeouts, the JDK trust store plus an extra CA file, and resilience4j retry and circuit breaker per dependency. |
| participant-shared-code | participant-common libraries | Not reused, same reason as simpl-http-client. Nothing in them is needed for the stories. |
| ui-components | participant-fe-components (Vue, PrimeVue unstyled, TailwindCSS) | The library itself is not on public npm; the build uses its foundations from npm as the build profile says: Vue 3, PrimeVue 4 in unstyled mode and TailwindCSS 4. Screens follow the UI digest. |
| architectural-patterns | Simpl-Open patterns | Applied by name: stateless service, retries with backoff, circuit breakers, graceful degradation (503 when the store or a dependency is down), saga with compensation for approval, transactional outbox for mail, least privilege (service account rights, non-root containers), defence in depth (token validation in the component even behind a gateway). |
| ticketing | UVdesk | Not relevant. |

## Other reuse

| Need | Reused | Notes |
|---|---|---|
| Web, security, JDBC, mail, scheduling, metrics | Spring Boot 4.1.3 starters, Micrometer Prometheus | |
| Token validation | Spring Security OAuth2 resource server (Nimbus) | REUSE-01: no own crypto. |
| eIDAS signature check | EU DSS 6.5.1 (dss-jades, dss-validation) | The EU reference library for AdES (D69). |
| Job locking | ShedLock 7 with the JDBC provider | E7: scheduler plus database lock, no extra product. |
| Retry and circuit breaker | resilience4j 2.4 | |
| Media type registry | Apache Tika core 4.2 | For `GET /mimeTypes/supported`. |
| Problem details | own small writer on RFC 9457 | Spring's ProblemDetail is used by the framework errors; one writer keeps the filter-level errors identical. |
| Tests | JUnit 5, AssertJ, Testcontainers PostgreSQL, WireMock, Nimbus JOSE for test tokens | |
| Test stubs | WireMock 3.13 | E6. |
| Mail catcher | Mailpit | E6. |
