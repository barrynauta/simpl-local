# Reuse

What this build reuses, from where, and under which licence. No upstream source code of the programme was read or copied. Everything below is either an input of this run (`input/`) or an ordinary public library or image.

## Inputs taken over from `input/`

| Item | From | Where in `work/` | Changes |
|---|---|---|---|
| Published OpenAPI (onboarding v1, tier1 v2, application info) | `input/specs/api/onboarding-be/` | `backend/src/main/resources/static/openapi/`, `ui/openapi/` | None; served as-is at `/openapi/*.yaml`. The UI generates its clients from them |
| Consumed API descriptions (Identity Provider, SAP, Document Validation) | `input/specs/consumed-api/` | `stubs/mappings/`, `ui/openapi/` | Stubs written against them |
| IAA slice: gateway config, realm exports, `setup-realm.py` | `input/specs/environment/iaa-slice/` | `iaa-slice/`, `scripts/setup-realm.py` | None. Additions live in `scripts/setup-onboarding-extras.py` |
| Threat model draft | `input/specs/security/THREAT-MODEL-DRAFT.md` | `docs/SECURITY.md` | Taken over with a status per row for this build |
| Stories and decisions | `input/` stories and decisions | `docs/ob5_digest_{A,B,C}.md` (working digests), `TRACEABILITY.md` | Summarised |

## Backend libraries (Maven, versions pinned; full list in `sbom/sbom-backend-maven.cdx.json`)

| Library | Version | Licence | Use |
|---|---|---|---|
| Spring Boot (webmvc, validation, data-jpa, actuator, restclient, opentelemetry, flyway) | 4.1.3 (Spring Framework 7.0.11) | Apache-2.0 | Application framework |
| Hibernate ORM | 7.4.15.Final | Apache-2.0 | JPA |
| Flyway (+ PostgreSQL module) | managed by Boot 4.1.3 | Apache-2.0 | Schema migrations |
| PostgreSQL JDBC | 42.7.14 | BSD-2-Clause | Driver |
| Jackson 3 (`tools.jackson`) | 3.1.8 | Apache-2.0 | JSON |
| Nimbus JOSE + JWT | 10.11 | Apache-2.0 | Decode bearer token claims (no signature check, E2) |
| ShedLock (spring, jdbc-template) | 7.12.0 | Apache-2.0 | One job runner across instances |
| Apache Tika core | 4.3.0 | Apache-2.0 | Supported MIME list, content detection |
| Micrometer tracing / OpenTelemetry API | 1.7.3 / 1.62.0 | Apache-2.0 | traceId and spanId in the MDC |
| Logback | 1.5.38 | EPL-2.0 or LGPL-2.1 (dual) | Logging back end (JSON formatter is our own) |
| Test: JUnit 5, AssertJ, Testcontainers 2.0.5, WireMock 3.13.2 | managed / pinned | EPL-2.0, Apache-2.0, MIT | Tests only |
| Build: JaCoCo 0.8.16, CycloneDX 2.9.3, Spotless 3.12.0 with Palantir format 2.103.0 | pinned | EPL-2.0, Apache-2.0 | Build only |

Licence check of the 136 runtime components: 113 Apache-2.0, 10 BSD-3-Clause, 6 EPL-2.0, 5 BSD-2-Clause, 3 MIT, 1 CC0. The 4 that also list LGPL-2.1 or GPL-2.0-with-classpath-exception are dual-licensed with EPL-2.0. Nothing is copyleft-only or source-available.

**Replaced for licence reasons:**

- Liquibase 5.0.4 (FSL-1.1-ALv2, source-available) is replaced by Flyway.
- novacrypto Base58 (GPL-3.0) is replaced by a 20-line decoder in `service/Base58.java`.

## UI libraries (npm, exact versions in `ui/package-lock.json`)

Angular 21.2.27, EUI 21.5.1 (`@eui/*`, EUPL-1.1), keycloak-js 26.2.5 and RxJS are used, plus openapi-generator-cli 2.44.1 (generator 7.28.0), Vitest 4.1.12, Playwright 1.65.2 and angular-eslint for the build and tests. The 31 production packages are MIT (21), Apache-2.0 (4), EUPL-1.1 (3), BSD-3-Clause, BSD-2-Clause and 0BSD. The 822 packages including dev tools are all permissive or EUPL; no GPL, AGPL or source-available licence.

## Images (pinned by digest in `compose.yaml` and the Dockerfiles)

| Image | Use |
|---|---|
| `maven:3.9-eclipse-temurin-21`, `eclipse-temurin:21-jre-alpine` | Backend build and runtime |
| `node:22-alpine`, `nginxinc/nginx-unprivileged:1.30-alpine` | UI build and runtime |
| `postgres:16-alpine` | Store |
| `quay.io/keycloak/keycloak:26.4.7`, `tier-1-gateway:3.0.5` | IAA slice (fixed by the profile) |
| `caronc/apprise:1.2`, `axllent/mailpit:v1.28`, `wiremock/wiremock:3.13.2` | Mail relay, mail sink and stubs (test stack) |

## Written for this build

The backend code is our own: problem handler, JSON log formatter, evaluation engine, eIDAS catalogue and parser, content-type check, Base58 decoder, jobs and clients. So are the UI application code, the WireMock mappings, `stack.sh`, `smoke.sh`, `scripts/smoke.py`, `scripts/fuzz.py` and `scripts/setup-onboarding-extras.py`.
