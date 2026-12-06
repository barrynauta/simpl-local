# Reuse

| Need | Reused | Version | Notes |
|---|---|---|---|
| Web, security, JDBC, actuator | Spring Boot | 4.2.0 | resource server for token checks; JdbcTemplate, no JPA |
| Schema migration | Flyway | Boot managed | owner role migrates, app role gets SELECT and INSERT on attempt tables |
| Circuit breaker | Resilience4j circuitbreaker | 2.4.0 | one breaker per tier2Fqdn |
| Agent HTTP client | Apache HttpClient 5 | 5.6.5 | pinned DnsResolver, hostname verifier plus credentialId binding |
| Address ranges | Spring Security IpAddressMatcher | Boot managed | |
| Kafka | kafka-clients | Boot managed | lz4-java 1.11.4 and snappy-java 1.1.10.9 forced (Trivy) |
| JSON logs | logstash-logback-encoder | 9.0 | nested markers |
| Metrics | Micrometer Prometheus | Boot managed | |
| Tests | JUnit 5, AssertJ, Spring test, WireMock 3.13.2, Testcontainers 2 | | |
| Quality | JaCoCo 0.8.16, PIT 1.30.2, SpotBugs plugin 4.9.8.2, CycloneDX 2.9.1 | | |
| UI | Vue 3.5.47, vue-router 5.6.1, PrimeVue 5.0.6 (unstyled), Tailwind 4.3.5, Vite 8.4.1, keycloak-js 26.2.5 | | reuse catalogue `ui-components`: the Simpl component library itself is not available here; PrimeVue unstyled with Tailwind is used directly, as the catalogue names |
| UI tests | Vitest 5.1.2, jsdom, Playwright 1.65.2 | | |
| Identity | Keycloak | 26.5 | realm import, standard token exchange |
| Stubs | WireMock | 3.13.2 | own extension for E113 |

Not reused: no Simpl library code was available or read (upstream sources were out of bounds).
