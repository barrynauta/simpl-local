# Offboarding component (factory run 3)

This folder holds the Offboarding service (`backend/`, offboarding-be), its UI (`ui/`) and a test stack.
The stack runs the service against Keycloak, PostgreSQL, Kafka and WireMock stubs of the neighbours.

## Run the stack

All commands run from `work/`.

| Command | What it does |
|---|---|
| `./stack.sh up` | Builds and starts the stack (`docker compose up -d --build --wait`). |
| `./stack.sh down` | Stops the stack and keeps the volumes. |
| `./stack.sh clean` | Stops the stack and removes the volumes. |
| `./stack.sh images` | Lists every image the stack uses. |
| `./stack.sh store-down-up` | Starts `backend-store-down`, a backend whose store cannot be reached (port 8489). |
| `./stack.sh store-down-down` | Removes that container again. |

The compose project is `offb-factory-run3`.

## Host ports

| Port | Service |
|---|---|
| 8486 | Offboarding API (`/v1`), backend instance 1 |
| 8487 | Management port of instance 1 (`/health/liveness`, `/health/readiness`, `/metrics`, `/test/clock`) |
| 8484 | Backend instance 2 (`backend-short`, forced-request expiry PT20S) |
| 8489 | Backend with the store down (profile `store-down`) |
| 8483 | Keycloak (realms `simpl` and `other`) |
| 8480 | WireMock `stubs`: Identity Provider, Catalogue, Onboarding, Users and Roles |
| 8481 | WireMock `agents` admin port (participant agents, reached over mTLS inside the stack) |
| 8485 | Kafka external listener |
| 4733 | UI |

## Test users

Realm `simpl` (and the same names in realm `other`, for the wrong-issuer case). The password is the user name plus `-pw`.

| User | Use |
|---|---|
| operator1, operator2, operator3 | GA operators with role IATTR_M |
| operator-clientrole | IATTR_M as a client role only (E114) |
| other1, usermgr1, notary1, noroles1 | Callers without IATTR_M (refused with 403) |

Test clients: `offboarding-tests` (password grant), `offboarding-tests-short` (5-second tokens), `offboarding-tests-other-aud` (another audience). UI client: `offboarding-ui`.

## Check that it works

- `./smoke.sh`: one off-boarding on a fresh participant (201, COMPLETED, OFFBOARDED, 1 credential revoked, 1 account disabled), a 403 and a 401.
- `python3 e2e/probe.py`: error paths (401, 400, 405, 406, 413, 415, 404), the forced flow with four eyes, and the e-mail notice reaching SENT.

## Own tests

- Backend: `cd backend && mvn verify`. Unit tests, integration tests with Testcontainers and WireMock, the JaCoCo report in `backend/target/site/jacoco/` and a line coverage gate of 80 percent.
- UI: `cd ui && npm test` (vitest, coverage in `ui/coverage/`).

## Other documents

[architecture.md](architecture.md), [api-notes.md](api-notes.md), [operations.md](operations.md), [data-model.md](data-model.md), [threat-model.md](threat-model.md), [glossary.md](glossary.md), [asyncapi.yaml](asyncapi.yaml).
