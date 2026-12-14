# Onboarding (run 5 build)

The Onboarding component of Simpl-Open, built from the specs and settled decisions in `input/`: a Spring Boot backend (`onboarding-be` 1.7.2), an EUI/Angular UI (`onboarding-fe`), and a local stack behind the real Tier 1 gateway with the two upstream Keycloak realms.

## Start and stop

```
bash stack.sh up               # build images, start everything, set up the realms, wait for health
bash smoke.sh                  # finish-line smoke test through the gateway
bash stack.sh down             # stop and remove containers and volumes
bash stack.sh images           # list the images and digests in use
bash stack.sh store-down-up    # start the extra backend with an unreachable store on 8399
bash stack.sh store-down-down  # remove it again
bash stack.sh status           # docker compose ps
```

`stack.sh up` runs from a clean state. Its steps:

1. Build the backend and UI images.
2. Start PostgreSQL, Keycloak, the WireMock stubs, Apprise and Mailpit.
3. Wait for Keycloak, then run `scripts/setup-realm.py` (the given script, which sets up the users and the test client) and `scripts/setup-onboarding-extras.py`. The extras script adds the `onboarding-notifier` client, checks both service tokens, and turns on brute-force protection in the authority realm.
4. Start the backend and the gateway, then the eIDAS-off backend and both UIs.
5. Wait for every health URL.

Secrets come from `.env`. They are test values only.

## Ports (host)

| Port | What |
|---|---|
| 8396 | Tier 1 gateway: `/onboardingApplicantApi`, `/onboardingManagementApi`, `/identityApplicantApi`, `/sapApi`, Keycloak under `/auth` |
| 8393 | Keycloak admin (setup scripts only) |
| 127.0.0.1:8397 | Backend API and actuator (health only; in a deployment only the gateway reaches it) |
| 8394 | Backend with `eidas.enabled=false`, same store |
| 8399 | Backend with an unreachable store (profile `store-down`) |
| 4633 / 4634 | UI / UI with the eIDAS switch off (points at 8394) |
| 8395 | Mailpit web and read API |
| 8390 | WireMock stubs and admin |

## Layout

| Path | Content |
|---|---|
| `backend/` | Maven project, Dockerfile, tests (`mvn verify` gives JaCoCo in `target/site/jacoco/`) |
| `ui/` | Angular 21 + EUI 21 app, Dockerfile (nginx-unprivileged), unit and e2e tests; see `ui/UI-NOTES.md` |
| `compose.yaml`, `stack.sh`, `.env` | The stack |
| `iaa-slice/` | Gateway config and realm exports, taken over from `input/specs/environment/iaa-slice/` |
| `stubs/` | WireMock mappings: Identity Provider, SAP, Document Validation API, eIDAS user info, Keycloak-independent helpers |
| `scripts/` | `setup-realm.py`, `setup-onboarding-extras.py`, `smoke.py`, `fuzz.py` |
| `security/` | Trivy JSON results (before and after) |
| `sbom/` | CycloneDX SBOMs (backend Maven, backend image, UI npm, UI image) |
| `docs/` | This README, `ARCHITECTURE.md`, `API.md`, `SECURITY.md` |

Top-level reports: `TRACEABILITY.md`, `REUSE.md`, `QUALITY.md`, `DEVIATIONS.md`, `BUILD-LOG.md`, `SECURITY-SCAN.md`.

## Backend configuration (environment)

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | postgres:5432/onboarding | Store |
| `ONBOARDING_EIDAS_ENABLED` | true | D68 switch (`eidas.enabled`) |
| `ONBOARDING_JOBS_ENABLED` | true | Expiry, stuck evaluations, retention, account deletion |
| `ONBOARDING_STUCK_JOB_INTERVAL`, `ONBOARDING_RETENTION_JOB_INTERVAL`, `ONBOARDING_ACCOUNT_DELETION_JOB_INTERVAL` | PT5M, PT1H, PT1M | Job intervals |
| `ONBOARDING_EXPIRY_JOB_INTERVAL`, `ONBOARDING_EXPIRY_HOUR_LENGTH` | PT5M, PT1H | Test-only override so expiry can be observed (E6); the stack runs the job every 2 s |
| `IDENTITY_PROVIDER_URL`, `SAP_URL`, `EIDAS_USER_INFO_URL`, `KEYCLOAK_URL` | stubs / keycloak | Dependencies |
| `KEYCLOAK_SERVICE_ACCOUNT_CLIENT_ID` / `_SECRET` | onboarding-sa | Backend's own calls (validator, IdP without a caller token) |
| `KEYCLOAK_AUTHORITY_CLIENT_ID` / `_SECRET` | onboarding-notifier | Reads NOTARY users for mail |
| `SIMPL_NOTIFICATION_APPRISE_URL` | http://apprise:8000 | Mail through Apprise to Mailpit |
| `ONBOARDING_UI_BASE_URL` | http://localhost:4633 | Links in mails |

The full list is in `backend/src/main/resources/application.yml`. OpenAPI is served at `/openapi/onboarding-v1.yaml`, `/openapi/onboarding-tier1-v2.yaml` and `/openapi/applicationinfo-v1.yaml`.
