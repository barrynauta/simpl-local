# Contract Management: Contract Manager and Contract UI backend

Two Spring Boot 4 services (Java 21) that establish and manage usage contracts between a Provider and a Consumer (BP07 and the lifecycle stories). Built from `input/` (specs, stories, decisions D1 to D63, E1 to E9, Q1 to Q7). Decisions win over specs.

| Service | Port (host) | Base path | Store |
|---|---|---|---|
| Contract Manager (`contract-manager`) | 8590 | `/contract/v1` | PostgreSQL `contract_manager`, MinIO, Kafka (publish only) |
| Contract UI backend (`contract-ui`) | 8591 | `/contract-ui/v1` | PostgreSQL `contract_ui` |
| Contract Manager with an unreachable store (profile `store-down`) | 8599 | `/contract/v1` | none (store host does not resolve) |

Supporting containers: PostgreSQL 16, Kafka 4.3.1 (host 8595), MinIO (host 8597), Keycloak 26.8.3 (host 8593, realm `simpl`), stubs for every neighbour (host 8596). All images are pinned by digest.

## Run

```
./stack.sh up              # builds the images, starts everything, waits for every health check
./smoke.sh                 # end-to-end check of BP07 on both sides, prints SMOKE OK
./stack.sh store-down-up   # the extra Contract Manager on 8599 whose store is unreachable
./stack.sh store-down-down
./stack.sh images          # every image the stack uses
./stack.sh down
```

Health: `GET http://localhost:8590/health` and `GET http://localhost:8591/health` (no credentials, D52). Liveness only: `/health/liveness`.

Decided contracts are served by the services:

* `GET /contract/v1/openapi.yaml` and `GET /contract/v1/asyncapi.yaml`
* `GET /contract-ui/v1/openapi.yaml`

The same files are in `api/`, produced from the published specs by `api/build_openapi.py`.

## Credentials in the test stack (`.env`)

* Connector key `test-key-connector`, UI backend key `test-key-ui-backend`, monitoring key `test-key-monitoring`, plain key `test-key-plain` (D50).
* The Contract Manager calls the UI backend with `test-key-contract-manager` (UI_API_KEY).
* Keycloak users `cm-writer` (CONTRACT_READ, CONTRACT_WRITE), `cm-reader` (CONTRACT_READ), `cm-norole`, password `Password1!`. Token: `POST http://localhost:8593/realms/simpl/protocol/openid-connect/token` with `grant_type=password`, `client_id=contract-manager-ui`.

## Build and test

```
mvn verify                                   # unit + integration tests (Testcontainers), JaCoCo check >= 80 % per module
mvn -pl contract-manager test-compile org.pitest:pitest-maven:mutationCoverage   # PIT on the domain package
mvn spotless:apply                           # Palantir formatting (CODE-01)
mvn org.apache.maven.plugins:maven-checkstyle-plugin:3.6.0:check -Dcheckstyle.config.location=config/checkstyle.xml
mvn org.cyclonedx:cyclonedx-maven-plugin:makeAggregateBom -DoutputFormat=json   # SBOM, copied to sbom/
```

Integration tests need a Docker daemon (Testcontainers). Reports: `*/target/site/jacoco/`, `contract-manager/target/pit-reports/`.

## Operations

* `ops/backup.sh`: `pg_dump` of both databases plus a copy of the MinIO data into `backups/<time>/`. WAL archiving runs continuously inside the postgres container (Q4).
* `ops/restore-check.sh`: restores the latest backup into empty databases and reads back a usage contract and a document's metadata.

## Layout

```
common/            shared web layer: gate filter (auth, 405, 406, 413, 415, unknown query), problem details, correlation, outbound HTTP with circuit breaker, JSON validation, HTML allow list
contract-manager/  domain (state machine, check order), store (JdbcClient), services, neighbours, jobs (outbox worker, timeout, e-mail publisher), web
contract-ui/       offer store, Contract Manager client, offer timeout job, web
stubs/             python stub for every neighbour (E6), records calls at /<prefix>/__calls
keycloak/          realm import
postgres/          init script (two databases, two users)
api/               decided OpenAPI and AsyncAPI files and their generator
ops/               backup and restore check
reports/trivy/     scan results before and after fixes
sbom/              CycloneDX SBOMs (Maven aggregate and both images)
```

See `docs/architecture.md` and `docs/api-notes.md`.
