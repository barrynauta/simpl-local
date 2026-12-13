# Schema Manager backend (schema-manager-be)

The Simpl-Open Schema Manager keeps the resource description schemas (schemaType RESOURCE) and the federated
search schema (schemaType SEARCH) of a data space, with their versions, and tells subscribers when a schema is
published or revoked.

- Java 21, Spring Boot 3.5.14, Maven wrapper, Apache Jena 6.3.0, store Apache Jena Fuseki (dataset `schemas`).
- Contract: `openapi/schema_openapi.yaml` (served at `GET /v1/openapi.yaml`).
- Base path `/v1` on port 8080; health and Prometheus metrics on port 8081 (`/actuator/health/liveness`,
  `/actuator/health/readiness`, `/actuator/prometheus`).

## Build and test

```
./mvnw verify          # unit and integration tests (Testcontainers runs Fuseki), JaCoCo, Spotless check
```

Docker must run for the integration tests. The coverage report is `target/site/jacoco/index.html`; the build
fails below 80 percent line coverage. The CycloneDX SBOM is `target/classes/META-INF/sbom/application.cdx.json`.

## Run

The whole stack (Fuseki, Keycloak, stubs, Apprise, Mailpit, UI) starts with `bash ../stack.sh up`.
Configuration comes from the environment:

| Variable | Meaning | Default |
|---|---|---|
| OIDC_ISSUER | expected token issuer | http://localhost:8293/realms/simpl |
| OIDC_JWK_SET_URI | JWK set of the identity provider | issuer + /protocol/openid-connect/certs |
| OIDC_AUDIENCE | expected audience | schema-manager |
| FUSEKI_DATASET_URL, FUSEKI_USERNAME, FUSEKI_PASSWORD | store | http://localhost:3030/schemas, none |
| VOCABULARY_MANAGER_BASE_URL | Vocabulary Manager (semantic validation SDK) | http://localhost:8086/v1 |
| INTERNAL_VOCABULARY_BASE | public base URL of local vocabularies | https://authority.example/vocabulary-manager |
| WEBHOOK_CONNECT_TIMEOUT, WEBHOOK_READ_TIMEOUT, WEBHOOK_MAX_ATTEMPTS, WEBHOOK_INITIAL_BACKOFF, WEBHOOK_BACKOFF_MULTIPLIER, WEBHOOK_MAX_FAILURES | event delivery (D24) | 2s, 30s, 3, 1s, 1.5, 10 |
| NOTIFICATION_ENABLED, APPRISE_ENABLED, APPRISE_BASE_URL, APPRISE_MAIL_URL | Provider e-mails (D25) | false, false, http://localhost:8000, mailto template |
| IDENTITY_PROVIDER_BASE_URL, AUTHENTICATION_PROVIDER_BASE_URL | Provider lookup (D25, D41) | localhost |
| MAX_PAGE_SIZE, MAX_TEXT_LENGTH | limits | 1000, 4000 |

## Layout

| Package | Role |
|---|---|
| `api` | controllers, request checks, problem details (RFC 9457) |
| `application` | use cases: SchemaService, WebhookService |
| `domain` | schema, version, lifecycle (D13), problem types |
| `validation` | upload, Turtle syntax, semantic (SDK), default property and SHACL checks (D19 to D23) |
| `store` | Fuseki repositories with SPARQL and conditional updates (D54) |
| `events` | webhook event delivery (D24) |
| `notification` | Provider e-mails through Apprise (D25) |
| `config` | security, settings, correlation id, health |

See `documents/design-notes.md` and `../docs/` for the design.
