# Offboarding service (offboarding-be) and its UI

This folder holds the build of the Simpl-Open Offboarding service, the stories OFFB-1 to OFFB-12, OFFB-25 and
OFFB-26 (API) and OFFB-18 to OFFB-20 and OFFB-27 (UI). The neighbours run as stubs.

## Start and stop

```
./stack.sh up        # writes random secrets to .env on first run, then docker compose up -d --build --wait
./smoke.sh           # 201 COMPLETED, 403 for other1, 401 without token
./stack.sh images    # images and digests in use
./stack.sh down
./stack.sh store-down-up / store-down-down   # backend with an unreachable store on port 8489
```

`docker compose up -d --build --wait` alone also works; it then uses the local test defaults for the secrets.

## Ports (host)

| Port | What |
|---|---|
| 8486 | API, base `http://localhost:8486/v1`, OpenAPI at `/v1/openapi.yaml` |
| 8487 | management: `/health/liveness`, `/health/readiness`, `/metrics` |
| 8484 | second backend, forced request expiry PT20S |
| 8489 | backend with an unreachable store (only after `store-down-up`) |
| 4733 | UI, `/identity-provider/participants` |
| 8483 | Keycloak, realms `simpl` and `other` |
| 8485 | Kafka external listener, topic `notifications` |
| 8480 | WireMock `stubs` (Identity Provider, Catalogue, Onboarding, Users and Roles) |
| 8481 | WireMock `agents` admin, fixture `GET /test-fixtures/agent-credential-id/{host}` |

## Users

Password is the user name plus `-pw`: operator1 to operator3 (IATTR_M), notary1 (NOTARY), usermgr1 (T1UAR_M),
other1 (SD_PUBLISHER), noroles1. Test clients: `offboarding-tests` (password grant), `offboarding-tests-short`
(5 second tokens), `offboarding-tests-other-aud` (another audience); realm `other` has the same users.

## Build and tests

- Backend: `cd backend && mvn verify` (JUnit 5, Testcontainers Postgres, WireMock; JaCoCo report in
  `backend/target/site/jacoco/`). Mutation tests: `mvn org.pitest:pitest-maven:mutationCoverage`. SpotBugs:
  `mvn com.github.spotbugs:spotbugs-maven-plugin:check`.
- UI: `cd ui && npm ci && npx vitest run && npx vite build`; end-to-end check against the running stack:
  `node e2e/offboard.e2e.mjs`.
- Fuzzing: Schemathesis against `http://localhost:8486/v1` (see QUALITY.md).

More: [architecture.md](architecture.md), [api-notes.md](api-notes.md), and the reports in the folder above.
