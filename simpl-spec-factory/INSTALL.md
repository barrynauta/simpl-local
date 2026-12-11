# Run a factory build on your own machine

The spec factory generated these Simpl-Open components from their specifications. Each one comes with a test stack: the service, its user interface, Keycloak with test users and stand-ins for the services it talks to. You only need Docker.

This is an experiment, not a product. Use it to look at the result, never in a real environment.

## What you need

- Git.
- Docker Desktop (Mac or Windows) or Docker Engine with Compose v2 (Linux). Give Docker at least 8 GB of memory.
- Free ports, listed per component below.

Nothing else: Java, Maven and Node run inside Docker. The first start downloads and builds everything: count 5 to 15 minutes. Later starts take about a minute.

## Schema Manager (run 2)

```
git clone --depth 1 -b schema-manager https://github.com/barrynauta/simpl-local.git simpl-schema-manager
cd simpl-schema-manager/simpl-spec-factory/components/schema-manager/runs/run2/build
docker compose -p schema-manager up -d --build --wait
```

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

## If something goes wrong

- **"port is already allocated"**: another program uses one of the ports. Stop it, or change the left-hand number of that port in `docker-compose.yml`.
- **The start stops with "unhealthy"**: run `docker compose -p <name> logs <service>` and look at the last lines. Often Docker has too little memory: raise it in Docker Desktop, then run the `up` command again.
- **"set in .env"** (Off-boarding): the `cp .env.example .env` line was skipped.
- **Start again from scratch**: `docker compose -p <name> down -v`, then the `up` command.

## What else is in the folder

Next to the code, every build has its own documents: `TRACEABILITY.md` (which code answers which requirement), `DEVIATIONS.md` (where the build differs from the specifications, and why), `QUALITY.md`, `SECURITY-SCAN.md`, `docs/` and a software bill of materials in `sbom/`. The test results and the factory's verdict are one folder up, in `report/` (start with `report/acceptance.md`).

Tested on 11 December 2026: Schema Manager from a fresh clone with exactly these commands (Docker Desktop on a Mac), all services healthy, log-in and API answer. Off-boarding: the configuration was checked from a fresh clone; its full start was not repeated there because the factory's own copy was using the same ports.
