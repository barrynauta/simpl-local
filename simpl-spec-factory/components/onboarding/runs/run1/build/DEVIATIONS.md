# Deviations

Every rule of `input/rules.json` this build does not follow, and every decision not implemented as written. Where a
decision overrides a rule, the row names both. Rules that apply only to things this component does not have (Kafka
and CloudEvents, AsyncAPI, ephemeral proofs and OCSP, Modelina) are not listed: there is nothing to follow.

## Decisions overriding rules

| Rule | Decision | What the build does |
|---|---|---|
| BLG-evo-object (top-level JSON object) | D1 (the OpenAPI is the wire format) | The published OpenAPI answers bare JSON arrays for some reference lists (for example GET /participantTypes, GET /onboardingStatus, GET /eidasAttributes, GET /mimeTypes/supported, GET /onboardingProcedureTemplates). The build follows the OpenAPI. |
| BLG-col-repres, BLG-hyp-links (links to child resources) | D1 | Collections carry ids and page metadata, no `href` links, as in the published OpenAPI. |
| OWT-A07 (repeated failures are limited) | E2 (the Tier 1 gateway sits in front) | Token checks run on every call; rate limiting of repeated failures is left to the gateway. |
| OWT-A04 (TLS, encryption at rest) | E5 (TLS terminated outside the component) | The component speaks plain HTTP inside the network. Documents are stored in PostgreSQL without application-level encryption; at-rest encryption is left to the database platform. |
| BLG-trc-header (`BelGov-Trace-Id`) | D30 (W3C traceparent) | Only W3C `traceparent` is read and passed on; it is not echoed. |
| API-01, DATA-26, DATA-27, DATA-28, DATA-29 (CDM and contracts updated with every domain change) | D36 (changes to the published contract listed in the decisions) | The CDM and OpenAPI files are inputs of this build and were not changed. The D36 changes (extra status codes, 404 for not-built operations) live in code, `docs/api-notes.md` and TRACEABILITY.md. MimeType and EidasAttribute are not in the CDM. |

## Decisions not implemented as written

| Decision | What was decided | What the build does, and why |
|---|---|---|
| E7 | HTTP client: `simpl-http-client` where it fits. | Framework `RestClient` on the JDK client with the D23 timeouts, retries and breaker (resilience4j). The library is not reachable from this build (no programme sources may be read). |
| E7, UX-01 | UI: `participant-fe-components`. | Vue 3 with PrimeVue unstyled and Tailwind. Same reason. UX-01 (Simpl UX guidelines) is therefore not proven. |
| D4 | Problem type list. | Adds `methodNotAllowed` for 405, which the list does not have (BUILD-LOG G1). |
| D36 | Operations not built answer 404. | The declared method answers 404 as decided; other methods on those two paths answer 405 (BUILD-LOG G6). |
| Q1, Q2 | Response time and throughput proven with a load test (NFR-03). | Not run. QUALITY.md gives a single-user measurement only. |
| E7 | Secrets from the environment or OpenBao. | Environment only; no OpenBao in the stack. Test secrets sit in `docker-compose.yml` and the test realm, which is test-only. |

## Rules not followed

| Rule | Why |
|---|---|
| OWT-A03, OPS-05, OPS-06, OPS-07, OPS-08, OPS-23, OPS-24, OPS-25, OPS-26, OPS-33, OPS-35, OPS-37, OWASP-12 | No CI pipeline in this build (no GitLab project). The same checks run locally: `mvn verify` runs the tests, Spotless (formatter), PMD (static analysis, fails the build on any finding) and the JaCoCo gate; Trivy scans the filesystem and every image; CycloneDX SBOMs are in `sbom/`. Nothing blocks a merge automatically. No Sonar. |
| OPS-11, OPS-13, OPS-27, OPS-28, OPS-29, OPS-30 | No Kubernetes deployment or Helm chart; the build profile is Docker Compose. |
| OPS-12 | No pipeline secrets exist. |
| ARCH-22 | No service registry in the stack. |
| NFR-03 | No load test (see Q1, Q2). |
| BLG-int-negot | Every text (problem details, mail texts) is English only, as the stories quote it; `Content-Language: en` is sent and `Accept-Language` is ignored. No decision asks for other languages. |
| NFR-10 | WCAG 2.1 AA not audited. The UI uses labels, keyboard-reachable controls and text, but no audit tool was run. |
| CODE-39 | `@throws` is documented on the public service and client methods that throw `ApiException`, but not on every public method (controllers and small helpers rely on the class comment and the global handler). |
| API-03, API-42 | The OpenAPI is an input; the build neither writes nor edits it. |
| OWT-A08 | WireMock stub answers and the validation service answer are parsed as JSON trees and checked, but no signatures or checksums are verified on artefacts; images are pinned by digest, Maven and npm use lock data without checksum verification beyond their defaults. |
