# Onboarding component (Simpl-Open), factory build run 1

## What it is

The Onboarding component lets an organisation apply to join a data space. An applicant creates an onboarding request
for one participant type, uploads the documents the onboarding procedure template asks for, fetches eIDAS attributes
when logged in with eIDAS, and submits. Validation rules run on submit. A NOTARY reviews the request and approves it
(the participant is created in the Identity Provider and gets its identity attributes), rejects it or asks for a
revision. An onboarding template manager (role T2IAA_M) maintains the templates, rules and MIME types. Background jobs
expire inactive requests, recover stuck evaluations, delete old rejected requests and process account deletions.

The behaviour follows `input/decisions/decisions.md` (D1 to D36, E1 to E7, Q1 to Q8). Terms follow the glossary.

## Run it

Needs Docker with Compose v2 (Docker Desktop or OrbStack), about 4 GB of free memory.

```
./stack.sh up          # build and start; returns when every service is healthy
./smoke.sh             # main flow end to end (needs curl and jq)
./stack.sh down        # stop and remove containers and volumes
```

| What | URL (host) |
|---|---|
| API (onboarding v1, tier1 v2, version) | http://localhost:8396/v1, http://localhost:8396/tier1/v2 |
| Health and metrics | http://localhost:8397/health/liveness, /health/readiness, /metrics |
| UI | http://localhost:4633 |
| Keycloak (realm simpl) | http://localhost:8393, token endpoint /realms/simpl/protocol/openid-connect/token |
| Mailpit read API | http://localhost:8395/api/v1/messages |
| WireMock (stubs and admin) | http://localhost:8390/__admin |
| Backend with unreachable store | http://localhost:8399 (`./stack.sh store-down-up`) |

Test users (test realm only, password = user name + `-pw`): applicant1, applicant2 (APPLICANT), newuser1, newuser2 (no
role), notary1 (NOTARY), manager1 (T2IAA_M), both1 (NOTARY and T2IAA_M), other1 (SD_PUBLISHER), eidas1 (no role,
authProvider EIDAS). Get a token with the public client `onboarding-tests` (password grant).

## Build and test the backend alone

```
cd backend
mvn verify            # unit and integration tests (Testcontainers PostgreSQL, WireMock), Spotless, PMD, JaCoCo gate 80 %
mvn org.pitest:pitest-maven:mutationCoverage   # mutation score of the domain package
```

Reports kept in `reports/jacoco/` (coverage) and `reports/pit/` (mutations). SBOMs in `sbom/`.

## Backup and restore

`scripts/backup.sh [dir]` writes a `pg_dump` custom-format file (daily, kept 30 days). `scripts/restore.sh <file>` stops
the backend, recreates the database from the dump and starts the backend again. See `QUALITY.md` (Q4).

## Layout

| Path | Content |
|---|---|
| `backend/` | Spring Boot 4 service (Java 21, Maven) |
| `ui/` | Vue 3 + Vite + TypeScript UI, PrimeVue unstyled and TailwindCSS, served by nginx |
| `keycloak/realm-simpl.json` | realm, clients, roles and test users (E1) |
| `wiremock/mappings/` | stubs of the Identity Provider, Security Attributes Provider, Users and Roles, Tier 1 authentication provider, validation service (E6) |
| `images/` | thin derived images of PostgreSQL, WireMock and Mailpit with current OS packages |
| `docs/` | this README, `architecture.md`, `api-notes.md` |
