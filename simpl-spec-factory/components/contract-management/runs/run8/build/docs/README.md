# Contract Management (build run 8)

Two backend services built from the frozen input set and the decisions D1 to D67, E1 to E9 and Q1 to Q7. There is no user interface (D1).

| Service | Port (container) | Port (test host) | Base path | Contract |
|---|---|---|---|---|
| Contract Manager | 8085 | 8590 | /contract/v1 | /contract/v1/openapi.yaml (2.0.0), /contract/v1/asyncapi.yaml |
| Contract UI backend | 8086 | 8591 | /contract-ui/v1 | /contract-ui/v1/openapi.yaml (2.0.0) |

Health without credentials: `GET /health` on both services (also under the base path). Metrics: `GET /actuator/prometheus`.

## Run it

```
bash stack.sh up          # builds the jars when sources changed, starts everything, waits for health
bash smoke.sh             # main flow, 401 and 403 checks
bash stack.sh down        # stop (volumes kept)
bash stack.sh images      # every image of the stack
bash stack.sh store-down-up / store-down-down   # second Contract Manager on 8599 without a reachable store
ops/backup.sh [dir]       # both databases and the document bucket
ops/restore.sh <dir>      # restore, restart, wait for health
```

Requirements: Docker with Compose v2, Java 21 is not needed on the host when the jars are present (the wrapper `./mvnw` builds them otherwise), Python 3 for the smoke test.

The stack: PostgreSQL 16 (databases `contract_manager` and `contract_ui`, WAL archiving on), Kafka 4.2 (topic `notifications`), MinIO (bucket `contract-clause-documents`, versioned), Keycloak 26.8 (realm `simpl`, users cm-writer, cm-reader, cm-norole), one stub service for every neighbour (E6), the two services. All values for the test environment are in `test.env`.

## Build and test

```
./mvnw verify             # unit and integration tests (Testcontainers), JaCoCo check 80%, Spotless check, SBOM
./mvnw -pl contract-manager,contract-ui org.pitest:pitest-maven:mutationCoverage   # PIT on the domain packages
```

The integration tests start PostgreSQL, Kafka, MinIO and the stub image with Testcontainers and run the real Spring Boot application against them. Tokens come from a local JWKS endpoint inside the test JVM.

## Layout

| Path | What |
|---|---|
| `common/` | Shared web layer: request gate (credentials, routing, 401 to 413 order), problem answers, correlation id, JSON body checks, HTML allow list, outgoing calls with timeouts and circuit breakers, health, scheduler lock, JSON log formatter |
| `contract-manager/` | Usage contract establishment, validation, signing, lifecycle, listing, statistics, document upload, background tasks |
| `contract-ui/` | Presentation copy of usage contract offers, decision forwarding, offer timeout |
| `stubs/` | Stateful neighbour stubs (connector, VC Issuer, Signer, wallet, counter-party, consent, participant directory, Contract UI stand-in) |
| `keycloak/` | Realm import |
| `ops/` | Database init, backup and restore |
| `tools/` | OpenAPI generator for the 2.0.0 contracts, load measurement |
| `docs/` | This file, architecture, API notes |
| `sbom/`, `security-scan/`, `reports/` | CycloneDX SBOMs, Trivy results, fuzz and load reports |

See also [architecture.md](architecture.md), [api-notes.md](api-notes.md), and in the root TRACEABILITY.md, QUALITY.md, DEVIATIONS.md, REUSE.md, SECURITY-SCAN.md and BUILD-LOG.md.
