# Deviations

Every rule of `input/rules.json`, every decision and every line of the technology stack that this
build does not follow as written, with the reason. Rules that do not apply to this component are
listed at the end, so their absence is not read as a silent miss.

## Rules not followed

| Rule | What the build does instead | Reason |
|---|---|---|
| ARCH-07 (no single point of failure, more than one replica) | The backend runs as one replica. Writes are serialised by an in-process lock (`service/WriteLock`) so the D54 rules hold under concurrent requests. | Fuseki has no conditional insert that the store client can use as a compare-and-set over several graphs. A store-side lock or a lease in the store would allow replicas; not built in the budget. Reads scale; the UI is stateless. |
| NFR-04 (call rate limit), OWT-A07 (repeated failures are limited) | No rate limit and no lockout in the component. Size, page and field limits are enforced (QUALITY.md). | Per D26 the Tier 1 gateway fronts the service and carries the rate limits; Keycloak handles login failures (brute force detection is a realm setting). The gateway is not run in this stack. |
| OWA-API7, OWASP-11 (outgoing calls to client URLs are restricted by an allow list) | Webhook `targetUrl` is checked for syntax only (absolute http or https URL with a host, at most 2048 characters). No allow list, no private address block. Redirects are not followed. | Decision D29 decides syntax-only checking, and D46 (the allow list) was dropped. The decisions win over the rules. Recorded as an owner finding in the decisions (SSRF risk). |
| OWT-A04, OWASP-03, ARCH-17 (TLS in transit, encryption at rest) | Plain HTTP inside the compose network and on the host ports; the Fuseki TDB2 volume is not encrypted. | Local evaluation stack on one machine, as the build profile defines it (http URLs for API, Keycloak and UI). TLS belongs to the platform ingress and the volume encryption to the cluster storage class in a real deployment. |
| OWT-A03 (scan blocking on HIGH in the pipeline), OPS-06, OPS-33, OPS-35, OPS-37 (pipeline with SAST gate, linters, formatter checks, blocking merges) | No CI pipeline in this build. `mvn verify` fails on Spotless violations and on line coverage below 80%; Prettier check is clean; Trivy was run by hand (SECURITY-SCAN.md). `sonar-project.properties` and `pipeline.variables.sh` are prepared for the Simpl pipeline. | The factory build runs on one laptop without a GitLab runner or SonarQube server. |
| OWASP-07 (no known vulnerabilities above the threshold) | 2 CRITICAL in spring-webmvc 6.2.19 remain in the backend, and HIGH findings in the Keycloak and Apprise test images. | No fixed version within Spring Boot 3.5.14 (technology stack) and no fixed packages for the test images. Each finding with its reason: SECURITY-SCAN.md. |
| MACH-07 (secrets from the environment, not the code) | The test stack holds known test credentials: Keycloak bootstrap admin `admin`/`admin` in `docker-compose.yml` and the D39 test users with `Password1!` in `infra/keycloak/simpl-realm.json`. The backend itself has no secret: it reads the issuer and the JWKS from the environment. | The build profile and D39 fix these test users and passwords. A real deployment injects them from the platform secret store. |
| BLG-col-repres (collection items carry links to the child resources) | The schema list items have the fields of the OpenAPI and no `href`. | The OpenAPI is the wire contract (source hierarchy rank 2) and has no link field; D30 decides the list fields. |
| BLG-rep-struct (structured data in JSON) | Schema content is returned as `text/turtle`. | The OpenAPI and D16, D17 decide Turtle. |
| API error handling (problem types of the contract only) | 405 answers use `urn:problem-type:simpl:methodNotAllowed`, a type the contract does not list. | The contract declares no 405 and no type for it; the name follows the contract's `simpl:` pattern. |

## Decisions not implemented exactly as written

| Decision | What the build does | Reason |
|---|---|---|
| D26 (the service does not validate tokens; the gateway does) | The build takes the option D26 offers, "copies its role table into the component": the backend validates the JWT (signature, issuer, audience, expiry) with Spring Security OAuth2 Resource Server and checks the D27 role table. | The Tier 1 gateway is not part of the stack. Without validation in the component the 401 and 403 answers of D26 and D27 cannot exist. No validator is written by hand (REUSE-01). |
| D38 (backend at localhost:8080, UI at localhost:4200) | The backend listens on 8080 inside its container with base path `/v1`; the host ports are 8296 (API) and 4533 (UI). | The build profile fixes the host ports; it wins over D38 for ports. |
| D41 (the harness stubs Apprise and records each call) | The real Apprise API (`APPRISE_BASE_URL`) relays e-mails to Mailpit; tests read the e-mails from the Mailpit API. The Identity Provider and Authentication Provider are stubbed (`infra/stubs`). | The build profile names Mailpit as the mail stub and gives its API to the tests. |
| D54 (upstream does each write as one atomic conditional update in the store) | The outcome rules of D54 hold (tested with 20 parallel requests per case), but by an in-process lock, not a conditional update in the store. | See ARCH-07 above. |
| D23 (semantic validation by simpl-semantic-validation-sdk; the owner question names version 1.0.2-SNAPSHOT.61) | The build uses `simpl-semantic-validation-sdk` 1.0.1-SNAPSHOT.45.1dca947d. | That is the version available to the build (vendored in `schema-manager-be/local-repo/`). The technology stack names no version. |

## Technology stack lines not followed

| Line | What the build does | Reason |
|---|---|---|
| frontend `@simpl/vue-components ^2.31.0` | Not used. The pages use PrimeVue and Tailwind. | The package is only in the Simpl package registry, which this build cannot reach (run 1 found the same). No decision names a replacement, so this stays an open deviation for step 70. |
| Libraries beyond the list | Backend: `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` (token validation, see D26), `spring-boot-starter-actuator` and `micrometer-registry-prometheus` (MACH-08 health, NFR-08 metrics), Testcontainers (tests), JaCoCo, PIT, CycloneDX (build plugins). Frontend: `keycloak-js` (OIDC login), `@primeuix/themes` and `primeicons` (PrimeVue theme and icons), Vitest coverage, Vue Test Utils, jsdom. | These are additions for capabilities the list does not cover, not replacements of listed libraries. Writing them by hand would break REUSE-01 to REUSE-03. |
| Backend `java-jwt 4.4.0` | On the class path as required, but token validation uses Spring Security (Nimbus). | Spring Security validates signature, issuer, audience and expiry in one maintained library; using two JWT libraries for one job adds risk. |
| Frontend version ranges | Exact versions inside the ranges are pinned (`package.json`), for example vue 3.5.47, primevue 4.5.5, vite 8.4.2. | OWT-A03 asks for pinned versions. All are within the ranges of the technology stack. |
| Spring Boot managed versions | Tomcat, Jackson, Micrometer and Spring Framework raised to patch releases through the parent's version properties. | Security fixes (SECURITY-SCAN.md). The parent stays 3.5.14. |

## Rules that do not apply

| Rules | Why not |
|---|---|
| API-62, API-65 to API-74 (Kafka and CloudEvents) | The component uses no Kafka. Events go to webhook subscribers over HTTP with the body D24 decides. |
| MSV-04 (idempotent event consumers) | The component consumes no events. |
| MSV-08 (sagas) | No business flow spans services with a transaction; e-mails and webhook calls are best effort after the store change (D24, D25). |
| CODE-03, CODE-04 (Angular, ESLint) | The UI is Vue; Prettier applies (CODE-05). |
| BLG-int-conlang, BLG-int-negot (Content-Language, Accept-Language) | Responses carry no internationalised content; problem texts are English only. |
| BLG-lng-task (long-running tasks) | No operation is long-running. |
