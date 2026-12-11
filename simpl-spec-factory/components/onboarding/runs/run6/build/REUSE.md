# Reuse decisions (REUSE-07)

Per capability of `input/reuse-catalogue.yaml`, what this build reuses, or why it does not.

| Capability | Catalogue offers | This build | Why |
|---|---|---|---|
| identity-provider | Keycloak with the Simpl-Open plugin | **Reused**: Keycloak 26.4.7, realms `onboarding` and `authority` of the IAA slice | E1, build profile |
| api-gateway-authorisation | Tier 1 gateway (Spring Cloud Gateway) | **Reused**: tier-1-gateway 3.0.5, profile `authority`, route table unchanged | E2; token and role checks stay at the gateway, as upstream |
| secrets-and-keys | OpenBao | **Not used** in the local stack: secrets come from the environment (`.env` written by stack.sh, never in an image) | E7 settled: environment, as upstream's compose. OpenBao injects the same variables in a real deployment |
| certificate-authority | EJBCA | Not needed: the credential phase belongs to the Identity Provider (D18) | Out of the component's scope |
| relational-store | PostgreSQL | **Reused**: PostgreSQL 16 | E3 |
| messaging | Kafka | **Not used** | E4: no broker; notifications are mails (D20) |
| rdf-store, graph-index, object-storage, dataspace-connector | Fuseki, Neo4j, MinIO, EDC | Not needed | Onboarding has no such data; document content stays in PostgreSQL (build profile) |
| http-client | simpl-http-client | **Not used**: Spring RestClient on the JDK HTTP client, no redirects, fixed timeouts | E7 settled: Spring RestClient, as upstream. The library is not on a public Maven repository this build may use |
| participant-shared-code | participant-common libraries | **Not used** | Their models belong to the participant agents; Onboarding keeps its own language (DDD-14). Not on a public Maven repository |
| ui-components | participant-fe-components (Vue) | **Not used**: Angular with EUI and clients generated from the OpenAPI | E7 settled: UI on EUI, as upstream onboarding-fe |
| architectural-patterns | stateless design, retries, circuit breaking, graceful degradation, least privilege | **Reused as patterns**: stateless backend (state in PostgreSQL), mail retries with backoff, timeouts on every call, 503 on dependency failure, database lock so one replica runs each job | |
| ticketing | UVdesk (planned) | Not needed | |

## Libraries and products reused instead of building

| Need | Reused | Version |
|---|---|---|
| Web, data, scheduling | Spring Boot (webmvc, restclient, data-jpa, actuator, validation) | 4.1.3 |
| Schema migration | Flyway (PostgreSQL module) | from Spring Boot 4.1.3 |
| One job run across replicas | ShedLock with the JDBC lock provider | 7.12.0 |
| Token claims parsing | Nimbus JOSE + JWT | 10.11 |
| Content type detection | Apache Tika core | 3.3.3 |
| JSON logs | logstash-logback-encoder | 9.0 |
| Trace context (W3C traceparent) | Micrometer Tracing with the OpenTelemetry bridge | from Spring Boot 4.1.3 |
| Notifications | Apprise API, delivering to SMTP (Mailpit in the stack) | 2.4.0 |
| Error format | RFC 9457 problem details (Spring ProblemDetail) | |
| Stubs of other services | WireMock | 3.13.2 |
| Test database | Testcontainers PostgreSQL | 2.0.5 |
| SBOM | CycloneDX Maven plugin, Trivy for image SBOMs | 2.9.3 |

## Built here, because nothing reusable covers it

- The onboarding domain: requests, templates, validation rules, evaluation, the state machine and the jobs.
- `util/Base58`: base58btc decoding for the credentialId check (D18). It is 70 lines, with no dependency.
- The eIDAS attribute catalogue (23 attributes), taken from the decisions.
