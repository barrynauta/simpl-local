# Deviations

Places where this build does not follow a rule of `input/rules.json` or the technology stack, with the reason.
Decisions win over rules; those cases name the decision. Reviewed against all rules in a separate pass
(198 met, 119 not applicable at the end of the first pass; the open items are below).

## 1. Backed by a decision

| Rules | What | Decision and reason |
|---|---|---|
| OWA-API7, OWASP-11 | Webhook target URLs are not checked against an allow list (server side request forgery possible). | D29 lets any administrator register any http or https URL and decides no allow list. Mitigation belongs in the network layer (egress rules); see `backend/documents/security.md`. |
| OWT-A04, OWASP-03, ARCH-17, API-24, API-25 | Plain HTTP inside the stack and on the published ports. | D38: local stack without TLS; TLS is expected at the ingress of a real deployment. |
| SEC-12, SEC-13, OWT-A07 | No gateway, no mutual TLS, no Tier 2 access control. | D26 puts token checks in a gateway that is not part of this build; the backend checks tokens and roles itself. Tier 2 is out of scope (D2, D52). |
| REUSE-04, BLG-async-*, ARCH-28, MACH-03 | Events go out as synchronous webhook calls, not over a message broker, and have no separate event contract file. | D24 decides synchronous webhooks with 3 attempts; the payload is fixed by the frozen OpenAPI (`SchemaEvent`). |
| DDD-09, API-20, API-50, API-52 | Resource names and paths follow the frozen OpenAPI (for example the PATCH on `/schemas/{schemaName}` for revoke). | D5: the frozen OpenAPI is the contract. |
| API-46 | Two problem types for 404. | D47 decides `urn:problem-type:iana:notFound` for content reads and `urn:problem-type:simpl:notFound` for the rest. |
| BLG-jsn-null | `next` is null on the last page instead of being left out. | D31. |
| BLG-evo-object, BLG-col-paging, BLG-col-repres, BLG-col-embed, BLG-hyp-links, BLG-uri-format, BLG-doc-patch, BLG-cod-design, BLG-req-valid | Response shapes, paging fields, links and PATCH body as in the frozen OpenAPI. | D5: frozen contract; changing shapes would break clients. |
| DDD-06 | The input CDM has no Webhook class; the build adds one in the store model. | D24 to D29 require webhook subscriptions; the model is in `backend/documents/design-notes.md`. |

## 2. Technology stack

| Item | What | Reason |
|---|---|---|
| keycloak-js 26.2.5 (UI) | Not in the stack. | The stack names no OAuth client for the UI; keycloak-js is the client of the identity provider the build profile runs (PKCE S256). |
| Extra backend libraries | spring-boot-starter-security, oauth2-resource-server, actuator, micrometer-registry-prometheus, aop (for spring-retry), logstash-logback-encoder; tests: testcontainers, awaitility. | Needed for token checks (D26, D27), health checks, metrics at 0 per label, structured JSON logs, the declared spring-retry, and integration tests against a real Fuseki. All versions pinned. |
| java-jwt 4.4.0 | Declared as the stack asks, not used in code. | Spring Security validates the tokens (signature, issuer, audience); a second JWT library in code would duplicate that (REUSE-01). |
| simpl-http-client | Not used. | Its purpose is HTTPS with Simpl TLS and revocation checks of Tier 2. Calls here are plain HTTP in the stack and to webhook URLs; Spring RestClient on the JDK HttpClient is used. |
| Version overrides | tomcat 10.1.63, spring-framework 6.2.19, jackson-bom 2.21.10, micrometer 1.15.12 over the Spring Boot 3.5.14 defaults; Tailwind 4.3.5 over the 4.2.1 pin of @simpl/vue-components. | Security fixes (SECURITY-SCAN.md) and the stack's `^4.3.2` for Tailwind. |
| Keycloak `start-dev` | Development mode with H2. | Local test identity provider of the build profile only. |
| Fuseki image | Built from the official Apache jar (SHA-1 checked) on a pinned JRE image. | No maintained official image exists. |
| @simpl/vue-components | SToastNotification and the form inputs are not used. | Reasons in `frontend/documents/NOTES.md` (private toast injection, untyped props). |

## 3. Rules not met for other reasons

| Rules | What | Reason |
|---|---|---|
| MSV-07, CODE-46, ARCH-34 | No circuit breaker on outgoing calls. | Calls have short timeouts (2 s connect, 10 s read); webhooks have retries and are dropped after 10 failures (D24). A breaker adds little at this size and is not in the stack. |
| ARCH-33 | Retries only for webhooks. | Store writes are not retried: a retried conditional write could apply twice; the client gets 503 and decides. |
| BLG-trace-w3c, NFR-08 | No W3C `traceparent`; correlation uses `X-Correlation-ID`. | No tracing backend in the build profile; the id is logged and passed on to outgoing calls. |
| BLG-prf-lstmod and other caching rules | No ETag, Last-Modified or conditional GET. | Not asked by any decision; content is immutable per version, so clients can cache by URL. |
| NFR-05 | GET /webhooks is not paged. | The frozen OpenAPI declares no paging on it; subscriptions are few and dropped after 10 failures. |
| NFR-09, CODE-55 | Static analysis is Spotless, the compiler and ESLint/Prettier/vue-tsc; no SonarQube run. | No SonarQube server in the build profile; `sonar-project.properties` is ready. |
| CODE-21, CODE-52 | Logs use the Logstash JSON encoder, not the Simpl LogWrapper format. | LogWrapper is not in the reuse catalogue for this build; fields: timestamp, level, logger, message, correlationId, user (`docs/architecture.md`). |
| CODE-12, CODE-48 | Some HTTP clients are built inside the class that uses them. | Each has its own timeouts from configuration; the clients are built once in the constructor. |
| UI CSP | `style-src 'unsafe-inline'`. | PrimeVue in unstyled mode and the theme set inline styles. Scripts stay `'self'` only. |
| UI bundle | About 2.9 MB. | The component library and PrimeVue are bundled whole. |
