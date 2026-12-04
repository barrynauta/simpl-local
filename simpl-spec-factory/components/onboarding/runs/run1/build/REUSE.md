# Reuse decisions (REUSE-07)

One row per capability the component needs. Catalogue entries are from `input/reuse-catalogue.yaml`; decision E7 names
the remaining choices. Nothing in the security, format or infrastructure rows is built by hand (REUSE-01 to REUSE-03).

| Capability | Reused (product, library, protocol, version) | Built here, and why |
|---|---|---|
| Identity provider, login, roles | Keycloak 26.8.2 (catalogue identity-provider), OpenID Connect; realm `simpl` imported at start (E1) | Only the realm file. The Simpl custom authenticator plugin is not public on our side; eIDAS logins are simulated with the token claim `authProvider` (E1). |
| Token validation | Spring Security 7.1.3 OAuth2 resource server, Nimbus JOSE + JWT 10.9.1 (JWKS, signature, issuer, expiry) | Two small validators on top: audience `onboarding-be` and end-user token only (D26). |
| Gateway authorisation | Spring Cloud Gateway (catalogue api-gateway-authorisation) in production | Not run in the build (E2); the component checks tokens and roles itself (defence in depth). |
| Keycloak admin calls | Keycloak Admin REST API over the framework HTTP client, client credentials of `onboarding-be` | No admin client library: three calls only (assign role, list role users, delete user). |
| Secrets | Environment variables (OpenBao in production, catalogue secrets-and-keys) | Nothing; no secret is in the image or code. |
| Relational store | PostgreSQL 16 (catalogue relational-store), JDBC driver 42.7.14, HikariCP 7.0.2, Hibernate 7.4.15, Spring Data JPA | Schema and repositories only. |
| Schema migration | Flyway 12.4.0 | One migration `V1__schema.sql`. |
| Document storage | PostgreSQL `bytea` (E3) | MinIO (catalogue object-storage) is for connector files and not used here (E3). |
| HTTP API | Spring Web MVC 7.0.11 on Tomcat 11.0.27, OpenAPI 3 contracts as published | Controllers and DTOs follow the published OpenAPI. |
| JSON | Jackson 3.1.8 (strict: unknown properties refused, trailing tokens refused) | Nothing. |
| Error format | RFC 9457 problem details (REUSE-04) | A small mapper to the D4 type list. |
| Input validation | Jakarta Bean Validation (Hibernate Validator 9.1.6) | Domain checks the standard cannot express: plain text (D25), credentialId base58btc (D18, no base58 codec exists in the JDK or framework, so a short decoder of the published Bitcoin alphabet is in `CredentialIdPolicy`), file signatures (D11), validationUri allow list (D22). |
| Base64 | `java.util.Base64` | Nothing. |
| Outgoing HTTP | Spring `RestClient` with the JDK `HttpClient` (HTTP/1.1, no redirects, 2 s connect, 5 s or 10 s read) | simpl-http-client (catalogue http-client) is not reachable from this build (no public artefact we may read); E7 allows the framework client with the same timeouts. |
| Resilience | Resilience4j 2.4.0 circuit breaker and retry (D23) | Configuration only. |
| Scheduling | Spring scheduler with a PostgreSQL advisory lock per job (E7, REUSE-03) | `JobRunner` wraps each run in `pg_try_advisory_lock`. |
| E-mail | Spring Mail with Jakarta Mail (Angus Mail 2.0.5), SMTP; Mailpit 1.34.1 in the build (E6) | Message texts. |
| Messaging | Apache Kafka (catalogue messaging) | Not used: no events in this build (D20, E4). |
| Logging | Logback 1.5.38 with Spring Boot structured logging | A JSON line formatter that adds the business fields (D29). |
| Tracing and correlation | Micrometer Tracing with Brave, W3C `traceparent` propagation (D30) | Nothing. |
| Metrics and health | Spring Boot Actuator, Micrometer 1.17 Prometheus registry | Job counters (runs, items, failures). |
| UI framework | Vue 3.5.46, vue-router 5.6.1, PrimeVue 5.0.6 (unstyled), TailwindCSS 4.3.5, Vite 8.4.1, TypeScript 5.9.3 | participant-fe-components (catalogue ui-components) is the target library; it is not available to this build, so the UI uses its documented stack (Vue, PrimeVue unstyled, TailwindCSS) and simple local components. |
| UI login | keycloak-js 26.2.5 (authorization code with PKCE, public client `onboarding-fe`) | Nothing. |
| UI serving | nginx 1.31.7 (nginx-unprivileged alpine-slim) | Configuration only. |
| Dependency stubs | WireMock 3.13.2 (E6) | Stub mappings only. |
| Tests | JUnit 5, AssertJ, Spring Boot Test, Spring Security Test, Testcontainers 2.0.5 (PostgreSQL), WireMock, JaCoCo 0.8.14, PIT 1.20.4 | Test code only. |
| Formatting | Spotless with Palantir Java Format (CODE-01); Prettier 3.10.1 for the UI (CODE-05) | Nothing. |
| SBOM | CycloneDX Maven plugin 2.9.1, `npm sbom` | Nothing. |

## Named patterns (REUSE-06)

| Pattern (Simpl-Open architectural patterns) | Where |
|---|---|
| Stateless design | every replica serves any call; state in PostgreSQL and Keycloak (`backend`, Q5) |
| Least privilege | role matrix per operation `security/SecurityConfig`; owner check with 404 `request/RequestAccess` |
| Defence in depth | own token validation behind the gateway `security/SecurityConfig`, `security/TokenValidators` |
| Zero trust | every call carries and checks a token; no trusted network path |
| Retries with exponential backoff | `integration/DependencyCaller` (200 ms, 400 ms), e-mail retries `notification/NotificationService` |
| Circuit breaker | `integration/DependencyCaller`, one per dependency |
| Timeout | `integration/DependencyCaller`, `evaluation/ValidationServiceClient` |
| Graceful degradation | operations without a dependency keep working when one is down; store down gives 503 (`common/GlobalExceptionHandler`) |
| Saga with compensation | approval: create participant, assign attributes, delete participant on failure `request/ApprovalService` (D17) |
| State machine | `domain/RequestStateMachine` (D7) |
| Asynchronous processing | rule evaluation on a bounded worker pool `evaluation/EvaluationService`, `config/AsyncConfig` |
| Optimistic locking | `@Version` on requests and templates |
| Leader election by lock | `jobs/JobRunner` (PostgreSQL advisory lock) |
