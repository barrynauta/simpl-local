# Contract Management: Contract Manager and Contract UI backend

Two Spring Boot services that establish and manage usage contracts between a Provider and a Consumer.

## Start and stop

```
bash stack.sh up                # build and start everything, wait until healthy
bash smoke.sh                   # end-to-end check of the main flow
bash stack.sh down              # stop and remove containers and volumes
bash stack.sh images            # list the images in use
bash stack.sh store-down-up     # extra Contract Manager on 8599 whose store is unreachable
bash stack.sh store-down-down   # remove it again
```

Needs Docker with Compose v2. Settings and test secrets are in `.env`.

| Service | Host port | Base path |
|---|---|---|
| Contract Manager | 8590 | `/contract/v1` |
| Contract UI backend | 8591 | `/contract-ui/v1` |
| Keycloak (realm `simpl`) | 8593 | |
| Kafka (external listener) | 8595 | |
| Stubs of all neighbours | 8596 | `/<neighbour>/...`, control on `/__calls`, `/__control` |
| MinIO | 8597 | |
| Contract Manager, store down | 8599 | `/contract/v1` |

Test users (password `CM_USER_PASSWORD` in `.env`): `cm-writer` (read and write), `cm-reader` (read), `cm-norole`. Token: `POST /realms/simpl/protocol/openid-connect/token` with `client_id=contract-manager-ui` and `grant_type=password`.

## API

- OpenAPI: `GET /contract/v1/openapi.yaml`, `GET /contract-ui/v1/openapi.yaml`.
- AsyncAPI for the email message: `GET /contract/v1/asyncapi.yaml`.
- Changes against the published files: `docs/api-notes.md`.
- Health: `GET /health` and `GET {base}/health`. Metrics: `GET /actuator/prometheus`.

## Build and test

```
cd backend
./mvnw verify      # unit and integration tests (Docker needed), coverage gate 80%, Spotless, SpotBugs, PMD
./mvnw org.pitest:pitest-maven:mutationCoverage -Dtest='*Test'   # mutation testing of the domain packages
```

Tools in `tools/`: `fuzz.py` (malformed requests, no 5xx allowed), `load.py` (Q1 and Q2 measurement), `backup-restore.sh` (Q4 restore test).

## Layout

| Path | Content |
|---|---|
| `backend/common` | Code shared by both services |
| `backend/contract-manager` | Contract Manager service |
| `backend/contract-ui` | Contract UI backend service |
| `stubs/` | Stub service for all neighbours (E6) |
| `keycloak/`, `postgres/`, `images/` | Realm, database init, patched third-party images |
| `sbom/` | CycloneDX SBOM per service |
| `security/` | Trivy reports |

More: `docs/architecture.md`, `TRACEABILITY.md`, `QUALITY.md`, `REUSE.md`, `DEVIATIONS.md`, `BUILD-LOG.md`, `SECURITY-SCAN.md`.
