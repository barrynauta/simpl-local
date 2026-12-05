# Reuse (REUSE-07)

| Capability | Reused | Built myself and why |
|---|---|---|
| Identity provider, tokens | Keycloak 26.8.2 (catalogue identity-provider), OAuth 2.0 client credentials and RFC 8693 token exchange | nothing |
| Token validation | Spring Security 7 OAuth2 resource server (Nimbus JOSE) | audience check, a 5-line validator |
| HTTP API | Spring Boot 4.1.3, Spring MVC, embedded Tomcat | nothing |
| Problem details | RFC 9457 shape; written by a small Problems class because the contract fixes the exact members and URN types | Problems.java |
| Persistence | PostgreSQL 16 (catalogue relational-store), Spring JDBC JdbcClient, HikariCP, Flyway | nothing |
| Job locking | PostgreSQL advisory locks with the Spring scheduler (E110) | 10 lines in Jobs.runLocked |
| Messaging | Apache Kafka 4.1 (catalogue messaging), spring-kafka; transactional outbox pattern | nothing |
| Outbound HTTP to agents | Apache HttpClient 5.6 (custom DnsResolver for the pinned address), JSSE for mTLS | address range check (Cidr, 30 lines): no library in the stack offers it |
| Outbound HTTP to neighbours | JDK java.net.http.HttpClient | nothing |
| Circuit breaker | Resilience4j 2.4 CircuitBreaker | retry loop with the decided waits (1 s, 2 s) and the checks deadline, 20 lines |
| JSON | Jackson 3 (Spring Boot default) | nothing |
| credentialId (D104) | JDK SHA-384 | base58btc encoder, 15 lines: no multibase library in the stack |
| Metrics, health | Spring Boot Actuator, Micrometer Prometheus | nothing |
| Structured logs | Spring Boot structured logging (ECS JSON) | nothing |
| Test CA | OpenSSL in a build-time container (stands in for EJBCA, E110) | gen.sh |
| Stubs | WireMock 3.13.2 | default mappings |
| Tests | JUnit 5, Mockito, AssertJ, Spring Test, Testcontainers 2, WireMock | nothing |
| User interface | Vue 3.5, Vue Router, Vite 8, TypeScript, PrimeVue 5 unstyled, Tailwind 4 (catalogue ui-components; the Simpl participant-fe-components library itself is upstream source and was not read) | the screens and dialogs SC1, SC2, D1, D2; a 10-line text helper over texts.json |
| UI login | oidc-client-ts 3.5 (authorization code with PKCE) against Keycloak | nothing |
| UI serving and proxy | nginx-unprivileged 1.31 with its envsubst templates | a 5-line start script writing config.json |
| UI browser check | playwright-core 1.65 with the cached Chromium headless shell | ui/e2e/ui-check.mjs |

Named patterns (REUSE-06): transactional outbox (Store outbox, Jobs.relay); append-only audit record (offboarding_entry); lease lock with owner token (participant_lock); circuit breaker and bounded retry (CheckRunner); fail closed (any non-200 answer gives NOT_POSSIBLE); read back after a lost answer (markOffboarding, markOffboarded); recovery job (Jobs.recover); four-eyes (ForcedRequestService, OffboardingService.confirm).
