# Reuse record (REUSE-07)

| Capability | Reused | How | Built here |
|---|---|---|---|
| Web framework, HTTP server | Spring Boot 4.0.9 (Spring MVC, Tomcat) | configuration and filters | gate filter for the decided error order |
| Authentication and token validation | Keycloak 26.8 (identity), Spring Security OAuth2 JOSE (Nimbus) | `NimbusJwtDecoder` with issuer, audience and zero-skew expiry validators | role and key checks |
| API keys | none (no library fits) | constant-time comparison from the JDK | key allow lists per operation |
| Data store | PostgreSQL 16, Spring JDBC `JdbcClient`, HikariCP, Flyway | parameterised SQL only | repositories |
| Object storage | MinIO, MinIO Java SDK 8.6 | bucket with versioning | upload checks |
| Messaging | Apache Kafka 4.2, Spring Kafka | CloudEvents binary mode headers | message mapping |
| Outgoing HTTP | Spring `RestClient` on the JDK HttpClient | timeouts, no redirects | `Neighbour` wrapper |
| Circuit breaker | Resilience4j 2.3 | count-based window | breaker naming per neighbour and mode |
| Retry with backoff, saga | outbox pattern on PostgreSQL (`FOR UPDATE SKIP LOCKED`) | named pattern (transactional outbox, saga with compensation) | task worker |
| Scheduler with a lock | Spring `@Scheduled`, PostgreSQL advisory lock | named pattern | `SchedulerLock` |
| JSON | Jackson 3 | | body checks |
| HTML allow list | jsoup `Safelist` | `Jsoup.isValid` | the decided tag list |
| File type detection | Apache Tika core | magic bytes | docx container check |
| UUIDv5 and UUIDv7 | java-uuid-generator 5.1 | | |
| Problem details | own writer following RFC 9457 | | `ProblemWriter` |
| Logs | Logback via Spring Boot structured logging | custom `StructuredLogFormatter` extension point | `JsonLogFormatter` (field merge) |
| Metrics, tracing | Micrometer, Prometheus registry, Micrometer Tracing (Brave) | | three counters |
| Health | own small controller (D52 shape: status and groups only) | | `HealthController` |
| Tests | JUnit 5, AssertJ, Testcontainers 2.0, Spring Boot Test, PIT, JaCoCo, Schemathesis, Trivy | | |
| Formatting | Spotless with Palantir Java Format | | |
| SBOM | CycloneDX Maven plugin | | |

Not reused although named in E8:

* **simpl-http-client** for agent-to-agent calls: not available to this build (no upstream code may be read). Spring `RestClient` with the same timeouts and breakers is used instead. Recorded in DEVIATIONS.md.
* **Spring Cloud Gateway and OpenBao** are deployment concerns, not part of the test stack (E8).
* **participant-fe-components**: no front end is built (D1).
