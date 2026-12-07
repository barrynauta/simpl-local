# Offboarding service (offboarding-be), factory build run 1

What: the Offboarding service of Simpl-Open (decision D102): off-boards a participant (checks, Offboarding mark, suspend, revoke, Tier 1 accounts, Offboarded, e-mail notice) and runs the forced off-boarding with four eyes. Neighbours run as stubs (WireMock) or as Keycloak itself.

Run:

    ./stack.sh up        # builds and starts everything, returns when healthy
    ./smoke.sh           # main flow 201 COMPLETED, 403 for other1, 401 without token
    ./stack.sh ui-up     # builds and starts only the UI, leaves the backends running
    ./stack.sh down

Ports (host): API 8486 (/v1), management 8487 (/health/liveness, /health/readiness, /metrics), Keycloak 8483, Kafka 8485, stubs 8480, agents admin 8481, short-expiry backend 8484, store-down backend 8489 (`./stack.sh store-down-up`). UI 4733 (http://localhost:4733, log in as operator1 or notary1).

Own tests: `cd backend && mvn verify` (needs Docker for the PostgreSQL test container). JaCoCo report: `backend/target/site/jacoco/index.html`, copy in `reports/jacoco/`.

Test users (realm simpl, client offboarding-tests, password = user name + '-pw'): operator1, operator2, operator3 (IATTR_M), notary1, usermgr1, other1, noroles1.

UI (`ui/`, E109): Vue 3, Vite, TypeScript, PrimeVue unstyled, Tailwind, served by nginx on 4733. nginx proxies `/v1/` to the backend and `/tier1/v2/` to the Identity Provider stub; `config.json` is written at start from OIDC_ISSUER, OIDC_CLIENT_ID, UI_API_BASE and UI_IDP_BASE. Users with IATTR_M get the actions; every other user gets the read-only view. Demo participants: `5a0e0000-0000-4000-8000-00000000000{1,2,3,4}` (Active, Offboarding, Offboarded, governance authority). Browser check: `cd ui/e2e && npm ci && node ui-check.mjs` (uses the Playwright Chromium headless shell).
