# Offboarding service (offboarding-be) and its UI

The Offboarding service of the governance authority agent closes a participant of the data space (BP-OB). It checks
that the participant has no active contracts at its agents and no active resource descriptions in the Catalogue,
marks it Offboarding at the Identity Provider, suspends and then revokes every credential, disables the Tier 1
accounts Onboarding recorded, sets it Offboarded and sends one e-mail through Kafka. A forced off-boarding with
four eyes covers a check that could not be performed.

## Run it

    bash stack.sh up          # build and start everything, waits until healthy
    bash smoke.sh             # end-to-end smoke test
    bash stack.sh images      # every image, one per line
    bash stack.sh store-down-up / store-down-down   # second backend with an unreachable store (port 8489)
    bash stack.sh down        # stop and remove everything, volumes included

| What | Where |
|---|---|
| API | http://localhost:8486/v1 (OpenAPI at /v1/openapi.yaml, public) |
| Management (health, metrics, test clock) | http://localhost:8487 (/health/liveness, /health/readiness, /metrics, /test/clock) |
| Second backend (short lock TTL and request expiry) | http://localhost:8484/v1 |
| UI | http://localhost:4733 |
| Keycloak | http://localhost:8483 (realms simpl and other) |
| Stubs (WireMock, admin at /__admin) | http://localhost:8480 |
| Agents (WireMock admin, credential id fixture `GET /test-fixtures/agent-credential-id/{host}`) | http://localhost:8481 |
| Kafka | 127.0.0.1:8485 (topic notifications) |

Test users: operator1 to operator3 (IATTR_M), notary1, usermgr1, other1, noroles1, operator-clientrole (IATTR_M as a
client role). The password is the user name plus "-pw". Token clients: offboarding-tests, offboarding-tests-short,
offboarding-tests-other-aud.

## Build and test

    cd offboarding-be && mvn verify                 # unit and integration tests, JaCoCo gate 80 % lines
    mvn test-compile org.pitest:pitest-maven:mutationCoverage -DparseSurefireArgLine=false   # PIT on the domain

The integration tests start a real PostgreSQL with Testcontainers (E125). See architecture.md, api-notes.md,
data-model.md, threat-model.md and operations.md in this folder.
