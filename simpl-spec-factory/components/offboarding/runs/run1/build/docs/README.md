# Offboarding service (offboarding-be), factory build run 1

What: the Offboarding service of Simpl-Open (decision D102): off-boards a participant (checks, Offboarding mark, suspend, revoke, Tier 1 accounts, Offboarded, e-mail notice) and runs the forced off-boarding with four eyes. Neighbours run as stubs (WireMock) or as Keycloak itself.

Run:

    ./stack.sh up        # builds and starts everything, returns when healthy
    ./smoke.sh           # main flow 201 COMPLETED, 403 for other1, 401 without token
    ./stack.sh down

Ports (host): API 8486 (/v1), management 8487 (/health/liveness, /health/readiness, /metrics), Keycloak 8483, Kafka 8485, stubs 8480, agents admin 8481, short-expiry backend 8484, store-down backend 8489 (`./stack.sh store-down-up`). The UI port 4733 is not served: the UI was not built (see BUILD-LOG.md).

Own tests: `cd backend && mvn verify` (needs Docker for the PostgreSQL test container). JaCoCo report: `backend/target/site/jacoco/index.html`, copy in `reports/jacoco/`.

Test users (realm simpl, client offboarding-tests, password = user name + '-pw'): operator1, operator2, operator3 (IATTR_M), notary1, usermgr1, other1, noroles1.
