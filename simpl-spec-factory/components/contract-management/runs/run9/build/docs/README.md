# Contract Management (contract-manager-be and contract-ui-be), run 9

Two Spring Boot 4.0.9 services on Java 21 that establish and manage usage contracts between a Provider and a
Consumer, built from the specs and decisions in `../input/` (decisions win over the specs).

| Service | Port in the container | Host port | Base path | Role |
|---|---|---|---|---|
| contract-manager (Contract Manager) | 8085 | 8590 | `/contract/v1` | Owns the usage contract: establishment, validation, signing, lifecycle, documents, reporting |
| contract-ui (UI backend) | 8086 | 8591 | `/contract-ui/v1` | Stores the offer presentation for the Consumer user, forwards the user's decision |
| contract-manager-store-down | 8085 | 8599 | `/contract/v1` | Same image with an unreachable store, profile `storedown` (500 checks) |

There is no front end in this run (decision D1).

## Start and stop

```
./stack.sh up               # build and start everything, wait until every container is healthy
./smoke.sh                  # the finish-line flow (needs curl, jq, python3)
./stack.sh down             # stop and remove the containers (volumes stay)
./stack.sh images           # every image of the stack
./stack.sh store-down-up    # start the store-down instance on 8599
./stack.sh store-down-down  # remove it again
```

Compose project `cm-factory-run4`. Every port is published on 127.0.0.1 only.

| Container | Host port | Notes |
|---|---|---|
| keycloak | 8593 | realm `simpl`, client `contract-manager-ui` (public, direct grants, audience `contract-manager`), token lifespan 60 s |
| kafka | 8595 | KRaft, external listener `127.0.0.1:8595`, topic `notifications` |
| stubs | 8596 | neighbour stubs (`stubs/stubs.py`), one prefix per neighbour, `/__calls` and `/__control` |
| minio | 8597 | bucket `contract-clause-documents`, versioning on |
| postgres | internal | databases `contract_manager` and `contract_ui`, one user each |

Users (password `Password1!`): `cm-writer` (CONTRACT_READ, CONTRACT_WRITE), `cm-reader` (CONTRACT_READ),
`cm-norole` (no role). API keys of the test profile are in `docker-compose.yml` (`x-manager-env`).

Token: `curl -d grant_type=password -d client_id=contract-manager-ui -d username=cm-writer -d 'password=Password1!' http://localhost:8593/realms/simpl/protocol/openid-connect/token`

## Build and test

```
./mvnw verify                       # unit and integration tests (Testcontainers Postgres and Kafka), JaCoCo gate 80 %, Spotless check
./mvnw -pl contract-manager,contract-ui org.pitest:pitest-maven:mutationCoverage   # PIT on the domain packages
./mvnw org.cyclonedx:cyclonedx-maven-plugin:makeAggregateBom                        # SBOM, copied to sbom/
python3 tools/openapi_v2.py ../input/specs/api                                      # regenerates the served OpenAPI and AsyncAPI files
```

The integration tests need Docker (Testcontainers) and `python3` (they run `stubs/stubs.py` as the neighbours).

## Layout

| Path | What |
|---|---|
| `common/` | Shared code: gate filter (check order of D60/D63), problem answers (D27), API keys and JWT, neighbour client with circuit breakers, JSON field checks, HTML allow list |
| `contract-manager/` | The Contract Manager: `domain`, `store` (JdbcClient, Flyway), `service`, `web`, `config` |
| `contract-ui/` | The UI backend |
| `stubs/` | Neighbour stubs (connector, VC issuer, signer, wallet, counter-party, consent, consent UI, participant directory) |
| `infra/` | Derived Kafka and Postgres images (security fixes, see `SECURITY-SCAN.md`) |
| `keycloak/`, `postgres/` | Realm import and database init |
| `docs/` | This file, `architecture.md`, `api-notes.md`, `api/` (OpenAPI 2.0.0 and AsyncAPI copies) |
| `sbom/` | CycloneDX 1.6 SBOMs (aggregate and per service) |
| `security/` | Trivy JSON reports before and after |
| Top level | `TRACEABILITY.md`, `REUSE.md`, `QUALITY.md`, `DEVIATIONS.md`, `BUILD-LOG.md`, `SECURITY-SCAN.md` |

## Served documents

* `GET /contract/v1/openapi.yaml` and `GET /contract-ui/v1/openapi.yaml` (API key of the connector, UI backend or monitoring)
* `GET /actuator/prometheus` (monitoring key), every custom counter registered at 0
* `GET /health`, `GET {base}/health`: no credentials, no details (D52)

## Backup and restore (Q4)

Not automated in this run. Procedure for the test stack:

```
docker exec cm-factory-run4-postgres-1 pg_dump -U postgres -Fc contract_manager > cm.dump
docker exec -i cm-factory-run4-postgres-1 pg_restore -U postgres -d <empty database> < cm.dump
```

MinIO keeps object versions (bucket versioning is switched on by the Contract Manager at start).
