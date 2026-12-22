# Reuse

## Per capability (REUSE-07, decision E6)

| Capability | Reused | Where |
|---|---|---|
| Identity provider | Keycloak (catalogue: identity-provider) | `stack/compose.yaml` |
| Token check, roles | Spring Security, OAuth 2.0 resource server | `SecurityConfiguration` |
| Tier 1 gateway | Not in this stack; the Bridge checks the roles itself (E6, DOME-R23) | `SecurityConfiguration` |
| Secrets | OpenBao (catalogue: secrets-and-keys), KV version 2 over HTTP | `OpenBaoSecretStore` |
| Store | PostgreSQL (catalogue: relational-store), JDBC through Spring's `JdbcClient` | `adapter.out.persistence` |
| Changes of the tables | Liquibase | `db/changelog` |
| Calls to DOME | `simpl-http-client` (catalogue: http-client) under Apache Camel routes | `DomeHttpClient`, `DomeRoutes` |
| Calls inside the agent | Camel HTTP component | `InternalHttpRoute` |
| Circuit breaker, repeated search | Resilience4j through Camel | `DomeRoutes`, `DomeCircuits` |
| Timers of the workers | Camel timer | `WorkRoutes` |
| JSON | Jackson 3 | `JsonBody`, `Tmf620Translator` |
| Problems | RFC 9457 format, written with Jackson | `ProblemWriter` |
| Trace id | W3C Trace Context header | `TraceContext` |
| Metrics, health | Micrometer, Prometheus format, Spring Boot Actuator | `DomeMetrics`, `application.yaml` |
| Logs | Structured logging of Spring Boot, Logstash JSON format | `application.yaml` |
| DOME interface | TM Forum TMF620 version 4 | `Tmf620Catalogue` |
| Stubs | WireMock | `stubs/` |
| Messaging | Not needed: the Bridge sends and reads no events | none |

## Built here, and why

| What | Why |
|---|---|
| Work items with a lease in PostgreSQL | AD-07 asks for persisted work with a lease in the Bridge's own store. A message broker or a scheduler product would add a system the specifications do not have. |
| Reading the request body by hand (`JsonBody`, `TextRules`) | One answer must name every wrong field, without echoing values, and in the order of checks of D23. |
| The memory of the stubs | WireMock scenarios cannot search, page or patch records (E3). |
| `ProblemWriter` instead of Spring's `ProblemDetail` (E6 names it) | Filters, the error valve of Tomcat and the controllers must write the same body, also before Spring MVC is reached. The format on the wire is the same. |

## Patterns (REUSE-06)

| Pattern | Where |
|---|---|
| Ports and adapters | the packages `domain`, `application.port`, `adapter` |
| Anti-corruption layer | `adapter.out.dome` is the only place that knows TMF620 |
| Repository | `adapter.out.persistence` |
| Circuit breaker, bulkhead by channel, bounded retry, time-out | `DomeRoutes`, `DomeCircuits` |
| Transactional outbox, polled, with competing consumers and leases | `work_item`, `WorkRunner` |
| Idempotent receiver | `Offering.answersPublishOf`; the look-up before a second create |
| Saga with a defined outcome for each step | `DeactivationWork` |
| Optimistic concurrency control | `IfMatch`, the `version` columns |
| Aggregate root | `Onboarding`, `Offering` |
