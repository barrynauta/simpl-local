# Run a factory build on your own machine

The spec factory generated these three Simpl-Open components (Schema Manager, Off-boarding, Onboarding) from their specifications. Each one comes with a test stack: the service, its user interface, Keycloak with test users and stand-ins for the services it talks to. You only need Docker.

This is an experiment, not a product. Use it to look at the result, never in a real environment.

## What you need

- Git.
- Docker Desktop (Mac or Windows) or Docker Engine with Compose v2 (Linux). Give Docker at least 8 GB of memory.
- Free ports, listed per component below.
- For Onboarding only: bash, curl and Python 3, as on any Mac or Linux machine (on Windows: WSL).

Nothing else: Java, Maven and Node run inside Docker. The first start downloads and builds everything: count 5 to 15 minutes. Later starts take about a minute.

## Schema Manager (run 3)

```
git clone --depth 1 https://github.com/barrynauta/simpl-local.git simpl-schema-manager
cd simpl-schema-manager/simpl-spec-factory/components/schema-manager/runs/run3/build
cp .env.example .env
docker compose -p schema-manager up -d --build --wait
```

Run 3 passes 183 of 183 tested criteria (factory plus operator, five hand fixes). Run 2, the baseline of the cycle, is still in `runs/run2/build` and starts the same way, without the `cp` line.

When the last command returns, open:

| What | Address | Log in |
|---|---|---|
| User interface | http://localhost:4533 | `ga-admin` / `Password1!` (can change schemas), `ga-viewer` / `Password1!` (read only) |
| API | http://localhost:8296/v1 | a token from Keycloak, client `schema-tests` (see `smoke.sh`) |
| Keycloak (realm `simpl`) | http://localhost:8293 | |
| Mailpit (e-mails the service sends) | http://localhost:8295 | |

Ports used: 4533, 8293, 8295, 8296. Stop with `docker compose -p schema-manager down` (add `-v` to delete the data too).

## Off-boarding (run 7)

```
git clone --depth 1 -b offboarding https://github.com/barrynauta/simpl-local.git simpl-offboarding
cd simpl-offboarding/simpl-spec-factory/components/offboarding/runs/run7/build
cp .env.example .env
docker compose -p offboarding up -d --build --wait
```

The `cp` line gives the stack its test passwords; they are random and only for this local stack.

| What | Address | Log in |
|---|---|---|
| User interface | http://localhost:4733 | `operator1` / `operator1-pw`, `notary1` / `notary1-pw` |
| API | http://localhost:8486/v1 | a token from Keycloak (see `smoke.sh`) |
| Keycloak | http://localhost:8483 | |

Ports used: 4733, 8480, 8481, 8483 to 8487. Stop with `docker compose -p offboarding down` (add `-v` to delete the data too).

## Onboarding (run 6)

```
git clone --depth 1 -b onboarding-run2 https://github.com/barrynauta/simpl-local.git simpl-onboarding
cd simpl-onboarding/simpl-spec-factory/components/onboarding/runs/run6/build
bash stack.sh up
```

Onboarding starts with a script instead of `docker compose up`: after Keycloak is up, the script loads the test users and roles, then waits until the gateway answers. It also writes `.env` with a random database password the first time. It prints `stack is up` at the end.

| What | Address | Log in (password: user name plus `-Pass1!`) |
|---|---|---|
| User interface | http://localhost:4633 | `applicant1` (applicant), `notary1` (role NOTARY), `manager1` (role T2IAA_M) |
| API, through the real Simpl-Open Tier 1 gateway | http://localhost:8396 | a token from Keycloak, client `onboarding-tests` (see `smoke.sh`) |
| Keycloak (realms `onboarding` and `authority`) | http://localhost:8393 | |
| Mailpit (e-mails the service sends) | http://localhost:8395 | |

Example: `applicant1` / `applicant1-Pass1!`. Ports used: 4633, 4634, 8390, 8393 to 8397. Stop with `bash stack.sh down` (this also deletes the data).

## If something goes wrong

- **"port is already allocated"**: another program uses one of the ports. Stop it, or change the left-hand number of that port in `docker-compose.yml`.
- **The start stops with "unhealthy"**: run `docker compose -p <name> logs <service>` and look at the last lines. Often Docker has too little memory: raise it in Docker Desktop, then run the `up` command again.
- **"set in .env"** (Off-boarding): the `cp .env.example .env` line was skipped.
- **Start again from scratch**: `docker compose -p <name> down -v` (Onboarding: `bash stack.sh down`), then the start command.

## What else is in the folder

Next to the code, every build has its own documents: `TRACEABILITY.md` (which code answers which requirement), `DEVIATIONS.md` (where the build differs from the specifications, and why), `QUALITY.md`, `SECURITY-SCAN.md`, `docs/` and a software bill of materials in `sbom/`. The test results and the factory's verdict are one folder up, in `report/` (start with `report/acceptance.md`).

Tested on a Mac with Docker Desktop, each component from a fresh clone with exactly the commands above (Schema Manager on 13 December 2026, the others on 11 December):

- Schema Manager run 3: all seven services healthy; user interface, log-in, API and Mailpit answer; the build's own `smoke.sh` passes (create, new version, list, read, revoke; 403 for a viewer, 401 without a token).
- Off-boarding: all services healthy in under a minute; the build's own `smoke.sh` passes (off-boarding of a participant, 403 for a user without the role, 401 without a token).
- Onboarding: `stack is up` in under a minute; `smoke.sh` passes the whole flow through the real gateway, up to the certificate download.

Times are with Docker's build cache filled; a first start on a new machine takes longer.
