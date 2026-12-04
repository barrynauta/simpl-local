# Onboarding (run 2)

The Onboarding component of Simpl-Open, built from the specs and decisions in `../input`. An organisation asks
to join the data space with an onboarding request. It adds documents and submits. Validation rules check the
documents. A notary approves or rejects, and approval creates the participant at the Identity Provider and
assigns its identity attributes. A template manager defines the procedure per participant type.

## Start and stop

```
bash stack.sh up        # build and start, waits until every health check is green
bash smoke.sh           # end-to-end check with curl
bash stack.sh down      # stop (the database volume is kept)
```

`docker compose up -d --build --wait` does the same as `stack.sh up`.

Other commands of `stack.sh`:

| Command | What it does |
|---|---|
| `images` | lists the images of the stack and their ids |
| `store-down-up` | starts a fourth backend on port 8399 whose store cannot be reached (D55: every store call answers 503) |
| `store-down-down` | stops it again |
| `backup` | writes a `pg_dump` to `./backup` (Q4) |
| `restore FILE` | restores a dump from `./backup` |

## Ports (host)

| Port | Service |
|---|---|
| 8396 | API: `/v1` and `/tier1/v2` |
| 8397 | management: `/health/liveness`, `/health/readiness`, `/metrics` |
| 8394 | API with eIDAS switched off (D68) |
| 8399 | API with an unreachable store (only after `store-down-up`) |
| 4633 | UI |
| 4634 | UI with eIDAS switched off, using the 8394 API |
| 8393 | Keycloak (realm `simpl`) |
| 8395 | Mailpit web UI and read API |
| 8390 | WireMock stubs and admin |

## Test users (E1)

Password is the user name plus `-pw`.

| User | Roles |
|---|---|
| applicant1, applicant2 | APPLICANT |
| newuser1, newuser2 | none (may create a first request, D14) |
| notary1 | NOTARY |
| manager1 | T2IAA_M |
| both1 | NOTARY and T2IAA_M |
| other1 | SD_PUBLISHER |
| eidas1 | none, logs in with authProvider EIDAS |

Tokens for scripts come from the public client `onboarding-tests` with the password grant:
`curl -d grant_type=password -d client_id=onboarding-tests -d username=manager1 -d password=manager1-pw http://localhost:8393/realms/simpl/protocol/openid-connect/token`.

## Layout

| Path | Content |
|---|---|
| `backend/` | Spring Boot 4.2 service (Java 21), Flyway schema, unit and integration tests |
| `ui/` | Vue 3 + Vite + TypeScript UI, PrimeVue unstyled and Tailwind, served by nginx that proxies the API |
| `keycloak/realm-simpl.json` | realm, clients, roles and users imported at start |
| `stubs/` | WireMock mappings, eIDAS test documents and test certificates |
| `images/` | thin layers over the third-party images that apply current OS fixes |
| `compose.yaml`, `stack.sh` | the stack |
| `sbom/` | CycloneDX SBOMs of the backend (Maven) and the UI (npm) |
| `reports/` | Schemathesis runs, Trivy results, JaCoCo summary |
| `backup/` | database dumps |

## Tests

```
cd backend && mvn verify      # unit and integration tests, JaCoCo report in target/site/jacoco/
```

The integration tests need Docker (Testcontainers starts PostgreSQL). They run an in-process WireMock that
loads the same mappings as the stack, and sign real JWTs with a test key.

See `architecture.md` for the design and `api-notes.md` for API behaviour that the contract leaves open.
