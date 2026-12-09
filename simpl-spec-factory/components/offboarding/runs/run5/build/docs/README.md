# Offboarding service (offboarding-be), run 5

This service lets a GA operator (governance authority operator) off-board a participant from the data space. It runs the checks, marks the participant, suspends and revokes its credentials, disables its Tier 1 accounts, sets it OFFBOARDED, records every off-boarding attempt and publishes one e-mail notice.

The decisions behind the build are in `input/decisions/decisions.md`. Terms follow `glossary.md` in this folder.

## Start

From the `work/` folder:

```
./stack.sh up        # builds the images, generates the test CA, starts everything and waits until healthy
./smoke.sh           # the finish-line check
./stack.sh down      # stop (keeps data)
./stack.sh clean     # stop and delete volumes
```

`stack.sh` also has `images` (list the images of the stack), `store-down-up` and `store-down-down` (a backend with an unreachable store, for fault tests).

After `./stack.sh up`, recreate the agents container and run `./smoke.sh` again (E119): the agent proxies must re-resolve their upstreams.

`smoke.sh` waits up to 60 seconds for readiness (E123). It then checks: operator1 gets 201 with result COMPLETED, other1 (no IATTR_M) gets 403, and a call without a token gets 401.

## Ports (from build.yaml)

| Host port | What |
|---|---|
| 8486 | API, base `http://localhost:8486/v1` |
| 8487 | Management: `/health/liveness`, `/health/readiness`, `/metrics` (and `/test/clock` because the stack sets OFFBOARDING_TEST_CLOCK=true) |
| 4733 | UI (see `work/ui`) |
| 8483 | Keycloak, token endpoint `http://localhost:8483/realms/simpl/protocol/openid-connect/token` |
| 8485 | Kafka external listener (topic `notifications`) |
| 8480 | WireMock "stubs" (Identity Provider, Catalogue, Onboarding, Users and Roles) |
| 8481 | WireMock "agents" admin and the credential id fixture |
| 8484 | Second backend, same store, with OFFBOARDING_FORCED_REQUEST_EXPIRY=PT20S and OFFBOARDING_LOCK_TTL=PT20S |
| 8489 | Backend with an unreachable store (`./stack.sh store-down-up`) |

Nothing else is exposed. Inside the stack the ports of E106 apply (API 8080, management 8081, Keycloak 8180, PostgreSQL 5432).

## Get a token and call the API

```
TOKEN=$(curl -s http://localhost:8483/realms/simpl/protocol/openid-connect/token \
  -d grant_type=password -d client_id=offboarding-tests \
  -d username=operator1 -d password=operator1-pw | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])')
curl -s -X POST http://localhost:8486/v1/participants/5a0e0000-0000-4000-8000-000000000001/offboardings \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"reason":"The participant has left the data space."}'
```

Test users (E101): operator1, operator2, operator3 (IATTR_M), notary1, usermgr1, other1, noroles1. Password is the user name plus `-pw`.

## Other documents

| File | Content |
|---|---|
| architecture.md | Components, flows, Mermaid component diagram |
| api.md | Endpoints, order of checks, problem format |
| data-model.md | CDM, logical model, physical model |
| threat-model.md | STRIDE per interface |
| operations.md | Availability, RTO, RPO, backup, restore, load, jobs, metrics, logs |
| asyncapi.yaml | The decided AsyncAPI (exact copy) |
| glossary.md | Terms |
| ../TRACEABILITY.md, ../REUSE.md, ../QUALITY.md, ../DEVIATIONS.md, ../BUILD-LOG.md | Build records |

The UI is a separate build in `work/ui` (Vue 3, Vite, PrimeVue, TailwindCSS, served by nginx on port 4733). See `ui.md` in this folder.
