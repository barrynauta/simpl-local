# Offboarding: documentation

Documentation of the Simpl-Open Offboarding component: backend `offboarding-be` (Spring Boot 4.1.2, Java 21) and micro-frontend `offboarding-fe` (Angular 21, eUI).

## Index

| File | What it holds |
|---|---|
| [architecture.md](architecture.md) | Components, request flow, check run, attempt sequence, jobs, mTLS agent calls, token exchange |
| [api-notes.md](api-notes.md) | The six operations, the order of request checks, problem types |
| [data-model.md](data-model.md) | CDM, logical model and physical model with grants (D141, D158) |
| [threat-model.md](threat-model.md) | STRIDE per trust boundary, with the controls in code |
| [operations.md](operations.md) | Configuration, health, metrics, logs, availability, backup and runbooks (D124, D157) |
| [glossary.md](glossary.md) | Terms of the decided glossary plus terms the code adds |
| [asyncapi.yaml](asyncapi.yaml) | What the service publishes to Kafka (copy of the decided spec) |

Other files of the build: [../TRACEABILITY.md](../TRACEABILITY.md) (criteria to code and tests), [../REUSE.md](../REUSE.md) (reuse catalogue), [../INTERFACES.md](../INTERFACES.md) (internal contract of the test stack), [../offboarding-be/openapi/offboarding-v1.yaml](../offboarding-be/openapi/offboarding-v1.yaml) (API contract).

## Run the test stack

Run these from the `work/` folder. You need Docker with Compose v2.

```
bash stack.sh up      # builds the backend jar if missing, builds the images, starts and waits for health
bash smoke.sh         # off-boards a fresh participant (201 COMPLETED), checks 403 and 401, and the start time
bash stack.sh down    # stops everything and removes the volumes
```

Extra commands:

- `bash stack.sh store-down-up`: starts `backend-store-down`, a backend whose database is not reachable. Use it to see the 503 answers and the readiness probe going down.
- `bash stack.sh store-down-down`: removes that container again.
- `bash stack.sh images`: lists every image the stack uses (for the security scan).

Ports on the host:

| Port | Service |
|---|---|
| 8486 | backend API (8080 inside) |
| 8487 | backend management: health and metrics (8081 inside) |
| 8484 | `backend-short`, same image with short time limits |
| 8483 | Keycloak, realm `simpl` |
| 8480 | stubs of the neighbours (Identity Provider, Catalogue, Onboarding, Users and Roles) |
| 8481 | admin of the participant agent stubs |
| 8485 | Kafka |
| 4733 | UI |

Authentication and the neighbour services are real products or stubs in this stack, as [../INTERFACES.md](../INTERFACES.md) and [../stack/README.md](../stack/README.md) describe. There is no Tier 1 gateway: the backend checks tokens itself (E101).
