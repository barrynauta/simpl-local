# Onboarding (Simpl-Open), run 6 build

This folder holds the Onboarding component: a Spring Boot backend (`backend/`), an Angular UI on EUI (`ui/`), and a local stack around them. The real Tier 1 gateway and Keycloak run in front, and stubs stand in for the other Simpl services.

## Start and stop

```
bash stack.sh up        # builds and starts everything, returns when the stack is usable
bash smoke.sh           # finish-line test through the gateway
bash stack.sh down      # stops and removes the stack
bash stack.sh images    # every image the stack uses, one per line
bash stack.sh store-down-up    # backend on 8399 with an unreachable database
bash stack.sh store-down-down
```

`stack.sh up` is idempotent. It writes `.env` on the first run, with a random database password and the test client secrets of the local realm. Secrets come from the environment, never from an image.

## Ports (compose project `ob-factory-run6`)

| Port | What |
|---|---|
| 8396 | Tier 1 gateway: `/onboardingApplicantApi`, `/onboardingManagementApi`, `/identityApplicantApi`, `/auth` |
| 8393 | Keycloak (realms `onboarding` and `authority`) |
| 127.0.0.1:8397 | Backend management port (actuator health and info only) |
| 4633 | UI |
| 4634 | UI against the eIDAS-off backend |
| 8394 | Backend with eIDAS switched off (test variant, called directly by the 4634 UI) |
| 8399 | Backend with an unreachable store (profile `store-down`) |
| 8395 | Mailpit web UI and API (mails sent through Apprise) |
| 8390 | WireMock stubs (Identity Provider, Security Attributes Provider, validators, eIDAS userinfo) |

## Test users

Password: user name plus `-Pass1!`. Client `onboarding-tests` (password grant).

- realm `onboarding`: applicant1, applicant2, newuser1, newuser2, eidas1
- realm `authority`: notary1 (NOTARY), manager1 (T2IAA_M), both1 (both), other1 (no role)

## Build and test

```
cd backend && mvn verify      # unit and integration tests (Testcontainers), JaCoCo line coverage at least 80%, Spotless
cd ui && npm test             # UI unit tests
cd ui && UI_URL=http://localhost:4633 GATEWAY_URL=http://localhost:8396 npm run e2e
```

## Documents

- [Architecture overview and security](ARCHITECTURE.md)
- [API notes](API.md)
- [../TRACEABILITY.md](../TRACEABILITY.md): stories, decisions and regressions to code and tests
- [../REUSE.md](../REUSE.md), [../QUALITY.md](../QUALITY.md), [../DEVIATIONS.md](../DEVIATIONS.md)
- [../BUILD-LOG.md](../BUILD-LOG.md), [../SECURITY-SCAN.md](../SECURITY-SCAN.md)
- SBOM: [../sbom/](../sbom/) (CycloneDX 1.6)
