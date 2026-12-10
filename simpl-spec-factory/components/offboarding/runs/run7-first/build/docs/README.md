# Offboarding (Simpl-Open), build of run 7

What is here:
- `offboarding-be/`: Spring Boot 4.1.2 backend on simpl-parent 3.3.0 (Java 21, PostgreSQL with Liquibase, Kafka).
- `offboarding-fe/`: Angular 21 UI on @eui/deps-base 21.4.4 (yarn, Jest), served by nginx.
- `docker-compose.yml`, `stack.sh`, `stack/`: the test stack (Keycloak, PostgreSQL, Kafka, WireMock neighbours, nginx agents with mTLS, two extra backends).
- `smoke.sh`: the finish-line smoke test.

Documents:
- [architecture.md](architecture.md), [api-notes.md](api-notes.md), [data-model.md](data-model.md), [threat-model.md](threat-model.md), [operations.md](operations.md), [glossary.md](glossary.md), [asyncapi.yaml](asyncapi.yaml).
- At the top level: TRACEABILITY.md, REUSE.md, QUALITY.md, DEVIATIONS.md, BUILD-LOG.md, SECURITY-SCAN.md, `sbom/`.

Quick start: `./stack.sh up && ./smoke.sh`. API on http://localhost:8486/v1, management on http://localhost:8487, UI on http://localhost:4733.
