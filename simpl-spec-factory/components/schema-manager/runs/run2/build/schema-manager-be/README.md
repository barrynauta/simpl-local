# schema-manager-be

Backend of the Simpl-Open Schema Manager: Java 21, Spring Boot 3.5.14, Apache Jena 6.3.0 against
Apache Jena Fuseki. Licence EUPL-1.2.

## Build and test

```
./mvnw verify          # unit and integration tests (Testcontainers with a real Fuseki), Spotless check, JaCoCo (line >= 80%)
./mvnw spotless:apply  # Palantir Java format (CODE-01)
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage   # mutation score of domain and validation
docker build -t schema-manager-be .
```

Docker must run for the integration tests: they build the Fuseki image from `../infra/fuseki`.
The two Simpl libraries (`simpl-semantic-validation-sdk`, `simpl-schema-versioning`) are not on
Maven Central; they are vendored in `local-repo/` as published in the Simpl package registry.

Reports: `target/site/jacoco/index.html`, `target/pit-reports/index.html`,
SBOM `target/classes/META-INF/sbom/application.cdx.json` (CycloneDX).

## Configuration (environment)

| Variable | Default | Meaning |
|---|---|---|
| `FUSEKI_URL` | `http://localhost:3030/schemas` | Dataset URL |
| `KEYCLOAK_JWK_SET_URI` | realm `simpl` on localhost:8293 | JWKS for token signatures |
| `TOKEN_ISSUER` | `http://localhost:8293/realms/simpl` | Required `iss` |
| `TOKEN_AUDIENCE` | `schema-manager` | Required `aud` |
| `VOCABULARY_MANAGER_BASE_URL` | `http://localhost:8086` | Used by the semantic validation SDK |
| `INTERNAL_VOCABULARY_BASE` | `https://authority.example/vocabulary-manager` | Namespaces under `{this}/content` are local vocabularies |
| `NOTIFICATION_ENABLED`, `APPRISE_ENABLED` | `false` | Provider e-mails (D25) |
| `APPRISE_BASE_URL`, `APPRISE_TARGET` | | Apprise API and the target URL template with `{email}` |
| `IDENTITY_PROVIDER_BASE_URL`, `AUTHENTICATION_PROVIDER_BASE_URL` | | Participant directory |
| `WEBHOOK_*` | 3 attempts, 1 s x 1.5, 2 s connect, 30 s read, 10 failures | Event delivery (D24) |
| `MAX_PAGE_SIZE`, `MAX_TEXT_LENGTH` | 100, 1000 | Limits (NFR-04) |

Multipart uploads are limited to 5 MB.

## Layout

`src/main/java/eu/europa/ec/simpl/schemamanager/{api,config,service,domain,validation,store,events,notification}`,
`openapi/openapi.yaml` (decided contract, also served at `GET /v1/openapi.yaml`), `charts/` (Helm),
`documents/` (component notes). See `../docs/architecture.md`.
