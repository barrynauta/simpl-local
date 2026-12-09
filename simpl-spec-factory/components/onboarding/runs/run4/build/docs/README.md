# Onboarding (run 4 build)

Backend (`backend/`, Java 21, Spring Boot 4.1.3) and UI (`ui/`, Angular 21 with EUI) of the Simpl-Open Onboarding
component, with a local stack behind the real Tier 1 gateway and the upstream Keycloak realms.

## Start and stop

```
bash stack.sh up               # build and start everything, wait for health, set up the realms
bash smoke.sh                  # end-to-end check through the gateway
bash stack.sh images           # images in use and the pinned base images
bash stack.sh store-down-up    # extra backend on 127.0.0.1:8399 with an unreachable store (answers 503)
bash stack.sh store-down-down
bash stack.sh down             # stop (add --volumes to drop the database)
```

Needs Docker with compose v2, Python 3 with `requests` (realm set-up), curl, jq and openssl (smoke).

## Addresses (all on 127.0.0.1)

| Port | What |
|---|---|
| 8396 | Tier 1 gateway: `/onboardingApplicantApi/...` (realm onboarding), `/onboardingManagementApi/...` (realm authority), Keycloak under `/auth` |
| 4633 | UI |
| 8397 | backend API and actuator, for health checks only |
| 8394 | backend with eIDAS switched off (same store) |
| 4634 | UI pointing at 8394 |
| 8399 | backend with an unreachable store (on demand) |
| 8393 | Keycloak admin (realm set-up only) |
| 8395 | Mailpit read API and web UI |
| 8390 | WireMock stubs and admin API |

Users (password = user name + `-Pass1!`): realm onboarding: applicant1, applicant2, newuser1, newuser2, eidas1;
realm authority: notary1 (NOTARY), manager1 (T2IAA_M), both1 (both), other1 (no role). Token client for tests:
`onboarding-tests`.

## Build and test

```
cd backend && mvn verify       # unit tests (surefire), integration tests with Testcontainers (failsafe), JaCoCo, CycloneDX
cd ui && npm ci && npm test    # 79 unit tests (vitest)
cd ui && npx playwright test   # 38 end-to-end tests against the running stack (UI_URL, default http://localhost:4633)
```

Reports: `backend/target/site/jacoco/index.html`, `backend/target/classes/META-INF/sbom/application.cdx.json` (CycloneDX, written by the Spring Boot parent's cyclonedx-maven-plugin and packaged in the jar; copied to `sbom/`).

## Configuration

All settings are environment variables (see `backend/src/main/resources/application.yml` and `compose.yml`).
The main ones:

| Variable | Meaning |
|---|---|
| ONBOARDING_DB_URL, ONBOARDING_DB_USER, ONBOARDING_DB_PASSWORD | PostgreSQL |
| KEYCLOAK_URL, KEYCLOAK_REALM, KEYCLOAK_CLIENT_ID, KEYCLOAK_CLIENT_SECRET | service account `onboarding-sa` for outgoing calls |
| NOTARY_REALM, NOTARY_ROLE, NOTARY_CLIENT_ID, NOTARY_CLIENT_SECRET, NOTARY_EMAILS | where NOTARY e-mail addresses come from; static fallback list |
| IDENTITY_PROVIDER_URL, SAP_URL, SAP_ASSIGN_PATH, EIDAS_USERINFO_URL | dependencies |
| APPRISE_URL, APPRISE_MAIL_URL, NOTIFICATION_* | notifications |
| ONBOARDING_EIDAS_ENABLED | eIDAS switch (D68) |
| ONBOARDING_MAX_DOCUMENT_BYTES | upload limit (413 above) |
| ONBOARDING_EXPIRY_HOUR_LENGTH, ONBOARDING_*_JOB_INTERVAL, ONBOARDING_RETENTION_PERIOD | timing; the local stack shortens them so expiry can be seen (E6) |
| ONBOARDING_CORS_ALLOWED_ORIGINS | empty by default (D26) |
| ONBOARDING_UI_BASE_URL | links in mails |

## Logs

One JSON object per line on stdout. Key-value pairs of a log call become top-level members. The business log
(logger `business`) has `businessOperation`, `eventTimestamp`, `actor`, `user_id`, `onboarding_request_id`,
`organization_name`, `participant_type`, `applicant_account_id`, `previous_status`, `new_status`,
`creation_date`, `participant_id`. Read it with
`docker compose -p ob-factory-run4 logs --no-log-prefix backend`.

## Documents

- `architecture.md`: building blocks, flows, patterns, security section (threat model with status per threat).
- `api-notes.md`: how the build reads the contract where it leaves room.
- `rules-audit.md`: the rules of `input/rules.json` that are not followed, with reasons.
- `../TRACEABILITY.md`, `../REUSE.md`, `../QUALITY.md`, `../DEVIATIONS.md`, `../SECURITY-SCAN.md`, `../BUILD-LOG.md`.
