# Reuse

E8 lists what is reused. This build writes only the business logic of the two services.

## Products reused

| Concern | Reused product | How |
|---|---|---|
| Identity and roles | Keycloak 26.8.3 | Realm `simpl` (`keycloak/realm-simpl.json`); services are OAuth2 resource servers (JWT, audience, `realm_access.roles`). |
| Relational store | PostgreSQL 16 | One database per service, Flyway migrations, plain SQL through Spring `JdbcClient`. |
| Message broker | Apache Kafka (KRaft) | Email notifications to the Notification Service as CloudEvents 1.0 in binary mode (CloudEvents Java SDK). |
| Object store | MinIO | Contract Clause documents, bucket versioning on. |
| Scheduler lock | ShedLock (JDBC) | One replica runs each timeout job at a time (Q5). |
| Resilience | Resilience4j circuit breaker | One breaker per neighbour (D32). |
| HTML allow list | jsoup `Safelist` | Refuses, never cleans, content from the other party (D30). |
| File type detection | Apache Tika core | Content type of uploads must match the declared type (D25). |
| Ids | uuid-creator | UUID v7 for events, v5 for lifecycle message ids (D43). |
| Observability | Micrometer, OpenTelemetry bridge, Logback structured logging | Prometheus metrics, W3C trace context, JSON logs. |

## Services reused through stubs (E6)

Connector, VC Issuer, Signer Service, wallet, counter-party Contract Manager, Consent Management, Consent UI and participant directory. The services call them only on the paths of INTERFACES and E6.

## Patterns reused (Simpl-Open)

- **Saga with commit points (D33)**: accept issues, signs and stores the VC, calls the connector, and only then commits. A failure before the commit leaves no change.
- **Circuit breaker and timeouts (D32)** on every neighbour.
- **Retry after commit (D32)**: connector notifications are sent after the commit, with 3 retries.
- **Graceful degradation**: usage contract details without the consent assertion when Consent Management is down (D23).
- **Scheduler with a lock**: offer timeout and establishment timeout, keyset paging so every item gets a turn.
- **Optimistic locking**: a version column on the usage contract; a lost race answers 409.

## Not reused, with reason

- **simpl-http-client** (E8): not reachable for this build (DEVIATIONS 2).
- **Spring Cloud Gateway, OpenBao**: deployment only (E8).
