# Schema Manager (Simpl-Open), build run 2

The Schema Manager lets the Governance Authority manage resource description schemas and the
federated search schema: create, add versions, list, read and revoke. It sends schema events to
webhook subscribers and e-mails Providers.

## Start, stop, check

```
bash stack.sh up               # build and start everything, wait until healthy, run the UI e2e checks
bash smoke.sh                  # main flow as ga-admin, 403 for ga-viewer, 401 without a token
bash stack.sh down             # stop (the store volume is kept)
bash stack.sh images           # images of the stack
bash stack.sh store-down-up    # a second backend on port 8299 whose store is unreachable
bash stack.sh store-down-down
```

| What | Where |
|---|---|
| API | http://localhost:8296/v1 (decided OpenAPI: http://localhost:8296/v1/openapi.yaml) |
| UI | http://localhost:4533 |
| Keycloak (realm simpl) | http://localhost:8293 (users ga-admin, ga-viewer, ga-norole, participant; password `Password1!`) |
| Mailpit | http://localhost:8295 |
| Backend with store down | http://localhost:8299/v1 (after `stack.sh store-down-up`) |

The backend reaches a webhook receiver on the host at `http://host.docker.internal:8298`.

## Layout

| Path | Content |
|---|---|
| `schema-manager-be/` | Backend: Java 21, Spring Boot 3.5.14, Apache Jena 6.3.0. `./mvnw verify` runs all tests and JaCoCo. |
| `schema-manager-fe/` | UI: Vue 3, Vite, TypeScript, PrimeVue, Tailwind, served by nginx that proxies `/v1`. |
| `infra/` | Fuseki image, Keycloak realm, stubs of the Identity Provider, Authentication Provider and Vocabulary Manager. |
| `docker-compose.yml`, `stack.sh`, `smoke.sh` | The stack. |
| `docs/` | Architecture overview, API notes, interfaces of the stubs. |
| `sbom/` | CycloneDX SBOMs of both components and of the four images built here. |
| `security-scan/` | Trivy reports before and after the fixes, Schemathesis output. |
| `tools/build_openapi.py` | Builds the decided OpenAPI from the input contract and the decisions. |

## Reports

`TRACEABILITY.md`, `REUSE.md`, `QUALITY.md`, `DEVIATIONS.md`, `BUILD-LOG.md`, `SECURITY-SCAN.md`.
