# Reuse decisions (REUSE-07)

The reuse catalogue (`input/reuse-catalogue.yaml`) was checked before building (REUSE-05).

## Per capability

| Capability | Reused | Notes |
|---|---|---|
| Identity provider, tokens | Keycloak 26.8.2 (catalogue), OAuth 2.0 / OIDC | Realm `simpl` imported at start. UI uses keycloak-js with PKCE. |
| Token validation, role checks | Spring Security OAuth2 Resource Server (Nimbus JOSE) | The catalogue's Spring Cloud Gateway (Tier 1) is not run; the role table of D27 is enforced in the component instead (D26 option). See DEVIATIONS.md. |
| Triple store | Apache Jena Fuseki 6.3.0 (catalogue), SPARQL 1.1 Query, Update and Graph Store | Image built from the official jar, checksum verified. |
| RDF parsing, writing, SPARQL client | Apache Jena 6.3.0 (RIOT, ARQ, RDFConnection HTTP) | No hand-written parser (REUSE-02). |
| SHACL shapes parsing | Apache Jena SHACL | For SEARCH schemas (D20). |
| Semantic validation | `simpl-semantic-validation-sdk` (Simpl) | Version 1.0.1-SNAPSHOT.45 (the one available), see BUILD-LOG. |
| Version numbers | `simpl-schema-versioning` 1.0.0-SNAPSHOT (Simpl) | `Versioning.initialVersion`, `nextVersion`. |
| File type detection | Apache Tika 3.3.0 | Upload check (D22 step 1). |
| HTTP API, multipart, validation | Spring Boot 3.5.14 (web, validation), Tomcat | |
| Problem responses | RFC 9457 (REUSE-04) | Own small writer so every path (filters, firewall, error page) gives the same body. |
| Retry of webhook calls | Spring Retry `RetryTemplate` | D24 policy. |
| HTTP clients | Spring `RestClient` on the JDK HttpClient | Catalogue's `simpl-http-client` not used: it is not on a public registry; RestClient is the Spring standard. |
| Metrics, health | Spring Boot Actuator, Micrometer Prometheus | |
| Structured logs | Spring Boot structured logging (ECS JSON) | Fields, not escaped strings. |
| E-mail sending | Apprise API (caronc/apprise) + Mailpit (SMTP sink), both pinned by digest and patched in `infra/` | D25, D41. |
| Message broker | Not used | Events are HTTP webhooks per D24 (catalogue Kafka not needed). |
| Relational database | Not used | Technology stack lists PostgreSQL as not used. |
| UI framework | Vue 3, Vite, TypeScript, PrimeVue 4, Tailwind 4, pinia, vue-router, vue-i18n | `@simpl/vue-components` and `participant-fe-components` are not available outside the Simpl registry; PrimeVue components instead. |
| UI serving and API proxy | nginx (nginx-unprivileged) | Same public API as any client (MACH-04). |
| Container builds | Official base images pinned by digest | Maven, Temurin JRE, Node, nginx-unprivileged. |
| SBOM, scanning | CycloneDX Maven plugin, Trivy | |
| API fuzzing | Schemathesis | Against the input and the decided contract. |
| Tests | JUnit 5, AssertJ, Mockito, Testcontainers, Spring Boot Test; Vitest; PIT | |

## Named patterns (REUSE-06)

Layered architecture with ports and adapters, Repository, Aggregate root, State machine (transition
table), Pipes and filters (validation stages), Publish-subscribe with retry, Bulkhead (bounded
executors for webhooks and e-mails), Problem details, Correlation identifier, Reverse proxy. Where
each one sits: `docs/architecture.md`.

## Built instead of reused

| What | Why |
|---|---|
| Default properties check (D19) | The upstream SHACL shape files named in D19 were not available to the build; the check follows the D19 description step by step on the Jena model. |
| Write lock (D54) | One in-process lock is the simplest correct way with one replica; Fuseki has no conditional insert. See DEVIATIONS.md (ARCH-07). |
| Stubs of the Identity Provider, Authentication Provider, Vocabulary Manager | No public images exist (D41, D42). |
