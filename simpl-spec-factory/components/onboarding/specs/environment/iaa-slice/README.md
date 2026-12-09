# IAA slice for the Onboarding test environment (run 4)

Decisions E1 (two realms as upstream) and E2 (the real Tier 1 gateway in front, the component checks no token and no role itself). Frozen from `simpl-demo/real-stack/iaa` (Simpl-Open R4.1, authority-iaa-chart v1.9.25) on 9 December 2026, and tested the same day with a dummy backend: tokens from both realms pass, a user without the role gets 403, no token and a forged token get 401, and the backend receives `/v1/...` with the caller's bearer token.

## Files

| File | What |
|---|---|
| `compose.slice.yml` | Keycloak 26.4.7 and tier-1-gateway 3.0.5 (profile `authority`). Merge into the build's compose file; the backend service must be reachable as `ONBOARDING_URL` (default `http://backend:8080`) |
| `gateway.yml` | Gateway application config: primary realm `authority`, applicant realm `onboarding` |
| `keycloak/authority-realm.json`, `keycloak/onboarding-realm.json` | Upstream realms. Authority realm patched only so a password grant works without the Simpl Keycloak plugin (see the header of the source's patch script) |
| `setup-realm.py` | Adds the E1 test users and the public test client `onboarding-tests`. Run once after Keycloak is up (`KEYCLOAK_ADMIN_URL`, default `http://localhost:8393`). Idempotent |

## How calls go

- Host and tests call only the gateway: `http://localhost:8396`.
- Applicants (realm `onboarding`: applicant1, applicant2, newuser1, newuser2, eidas1) call `/onboardingApplicantApi/v1/...` and `/onboardingApplicantApi/tier1/v2/...`.
- Management users (realm `authority`: notary1 NOTARY, manager1 T2IAA_M, both1, other1 without a role) call `/onboardingManagementApi/v1/...`. A call without a token goes to the management prefix.
- Tokens: `http://localhost:8396/auth/realms/<realm>/protocol/openid-connect/token`, client `onboarding-tests`, password grant, password = user name + `-Pass1!`.
- The gateway strips the prefix: the backend receives `/v1/...` and `/tier1/v2/...` with the caller's `Authorization` header. The backend only decodes the claims: roles from `client-roles`, eIDAS login from `idp` equal to `eidas` (as upstream iaa-common `TierOneAuthInfoJwtCodec`).
- Containers reach Keycloak as `http://keycloak:8080` (for example the backend's client-credentials token of D22, client `onboarding-sa` in realm `onboarding`).

## Rules

- Do not change the gateway image, its profile or its route table: it is the upstream role table (E2).
- The backend port must not be published to the host in the gateway set-up (threat model S1). Tests that must reach the backend directly (store-down, eIDAS-off variants) use their own extra backend services and say so.
- Same port inside and outside (8396): Keycloak's issuer is `http://localhost:8396/auth`, so the gateway's signature and issuer checks pass for tokens fetched from the host.
