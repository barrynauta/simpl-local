# Reuse decisions

Rules REUSE-05, REUSE-06 and REUSE-07. One row per capability of `input/reuse-catalogue.yaml`, then the
capabilities the decisions name that the catalogue does not list, then the named patterns.

## Capabilities of the reuse catalogue

| Capability | Catalogue product | Used in this build | Why, or why not |
|---|---|---|---|
| identity-provider | Keycloak with the Simpl-Open authenticator | Reused: Keycloak 26.4.7 with the upstream realms `onboarding` and `authority` (IAA slice) | Login, tokens and roles come from Keycloak. The backend reads the token claims; it issues no tokens. The Simpl custom authenticator plugin is not in the slice image (eIDAS login is simulated by user eidas1 with claim idp=eidas) |
| api-gateway-authorisation | Tier 1 gateway (Spring Cloud Gateway) | Reused: tier-1-gateway 3.0.5, profile authority, upstream route table | Token signature, audience and role per path are checked by the gateway; the backend trusts it, as upstream (E2) |
| secrets-and-keys | OpenBao | Not used | The build profile asks for secrets from the environment; the local stack has no OpenBao. In a deployment the environment variables are filled from OpenBao. Listed in DEVIATIONS.md |
| certificate-authority | EJBCA | Not used directly | Certificates for D78 are issued by the Identity Provider (stubbed); Onboarding only passes the CSR and downloads the PEM |
| relational-store | PostgreSQL | Reused: PostgreSQL 16 | Requests, templates, rules, document content (E3) |
| messaging | Kafka | Not used | Decision E4: no broker. Mails go through Apprise (D20); evaluation runs in-process after commit |
| rdf-store | Jena Fuseki | Not needed | Onboarding has no RDF data |
| graph-index | Neo4j | Not needed | No catalogue queries |
| object-storage | MinIO | Not used | The build profile keeps document content in the database (E3) |
| dataspace-connector | Eclipse EDC | Not needed | Onboarding takes no part in contract negotiation or data transfer |
| http-client | simpl-http-client | Not used; Spring RestClient instead | The build profile names Spring RestClient. The calls go to tier 1 services over plain HTTP inside the cluster; simpl-http-client targets Tier 2 mutual TLS with revocation checks. Listed in DEVIATIONS.md |
| participant-shared-code | participant-common libraries | Not used | Not available to the build (no upstream code may be read or pulled), and Onboarding is an authority-side component |
| ui-components | participant-fe-components (Vue) | Not used; EUI (Angular) instead | The build profile names EUI with generated API clients (E7), as upstream Onboarding. Listed in DEVIATIONS.md |
| architectural-patterns | Simpl-Open patterns | Reused, see below | Stateless backend, least privilege, defence in depth (gateway plus loopback binding), retries, graceful degradation |
| ticketing | UVdesk (planned) | Not needed | No support flow in scope |

## Other capabilities named by the decisions

| Capability | Reused product or library | Instead of |
|---|---|---|
| Notifications (D20) | Apprise API container, delivering to Mailpit | own SMTP code |
| Schema migration | Flyway | hand-run SQL |
| Persistence | Spring Data JPA, Hibernate | own SQL mapping |
| Scheduler (E7) | Spring `@Scheduled` plus PostgreSQL advisory locks | own scheduler or a lock table |
| JSON | Jackson 3 | hand-written parsing |
| MIME detection (R16, D30) | Apache Tika 3.3.3 | own magic-byte checks |
| Error format (D4) | Spring `ProblemDetail` (RFC 9457) | own error envelope |
| Structured logs | Spring Boot structured logging with a custom formatter | own logger |
| Health checks | Spring Boot Actuator | own endpoints |
| Token claims | Spring Security OAuth2 JOSE (`JwtDecoder` without signature, as upstream E2) is not used; claims are read with Jackson from the token payload | Own signature checks (none are done, by design) |
| Keycloak admin calls | Keycloak admin REST API through RestClient | Keycloak admin client library |
| UI framework | Angular 21 with EUI, OpenAPI Generator clients | hand-written HTTP calls |
| Auth in the UI | keycloak-js (PKCE, tokens in memory) | own OAuth code |
| Stubs | WireMock 3 | own fake servers |
| SBOM | CycloneDX Maven plugin, Trivy | none |

## Named patterns (REUSE-06)

| Pattern | Where in the build |
|---|---|
| API gateway and trusted subsystem | Tier 1 gateway in front; backend trusts the gateway's checks |
| Layered architecture | `web`, `service`, repositories |
| Snapshot on create | document slots and rule executions copied from the template |
| Composite | validation rule trees and composite precedence |
| Strategy | evaluation per rule type |
| Transactional after-commit callback | evaluation start, mails |
| Retry with backoff | notifications through Apprise |
| Timeout, fail fast, graceful degradation | RestClient timeouts; 503 problem when a dependency or the store is down |
| Leader election by advisory lock | background jobs |
| Problem details (RFC 9457) | all errors |
| Externalised configuration | environment variables only |
| Health endpoint monitoring | actuator liveness and readiness |
| Defence in depth, least privilege | loopback-only ports, non-root images, no role elevation in the backend |
