# Black-box test suite: Offboarding service (offboarding-be)

Python, behave and requests. HTTP only. The stack must be running (`bash stack.sh up` in the build).

## Run

| Command | What it runs | Report |
|---|---|---|
| `./run.sh api` | all API scenarios (not `@ui`, `@wip`, `@store-down`) | `reports/api.json` |
| `./run.sh store-down` | `@store-down` scenarios (start the backend with `stack.sh store-down-up` first) | `reports/store-down.json` |
| `./run.sh ui` | all `@ui` scenarios in Chromium, each login in a fresh context | `reports/ui.json` |
| `./run.sh load` | the load test | `reports/load.json` |

`run.sh` creates `.venv` on first use. It exits 0 when the run itself worked, also when scenarios fail.
The api run needs the docker CLI for the `@docker` faults. It takes a long time: many criteria measure real waits.

One scenario or tag: `.venv/bin/behave --tags="@AC_OFFB-9_AC7"`. Dry run: `.venv/bin/behave --dry-run`.
behave 1.3 shows "1 failed" feature in the dry-run summary although no step is undefined.

## Tags

- `@AC_<story>_<ACn>` criterion, `@D..` `@E..` `@Q..` decision, `@OFFB-n` story, `@REG-nnn` `@regression` regression
- `@negative` error and abuse cases, `@slow` waits for real times, `@docker` stops or restarts containers
- `@ui` browser scenarios (`features/steps/ui_steps.py`, `lib/ui.py`), `@a11y` axe checks; `UI_URL` defaults to `http://localhost:4733`
- `@store-down` needs the backend without its store, `@wip` cannot run against this stack
- Rule ids as is, for example `@OWA-API5`, `@BLG-err-problem`

axe runs with the rule `label-content-name-mismatch` switched on (REG-003). Screenshots of failed UI scenarios are in `reports/ui-failures/`.

`zz_restore.feature` runs last: it drops the database and restores it.

## Environment variables

Defaults come from the build profile.

| Variable | Default |
|---|---|
| `API_URL` (`/v1` is added once) | `http://localhost:8486` |
| `SHORT_EXPIRY_API_URL`, `LOCK_TTL_API_URL` | `http://localhost:8484` |
| `STORE_DOWN_API_URL` | `http://localhost:8489` |
| `MANAGEMENT_URL`, `TEST_CLOCK_URL` | `http://localhost:8487`, `.../test/clock` |
| `TOKEN_URL`, `OTHER_ISSUER_TOKEN_URL` | Keycloak on 8483, realms `simpl` and `other` |
| `TOKEN_CLIENT`, `SHORT_TOKEN_CLIENT`, `OTHER_AUDIENCE_CLIENT` | `offboarding-tests`, `-short`, `-other-aud` |
| `STUBS_URL`, `AGENTS_ADMIN_URL` | `http://localhost:8480`, `http://localhost:8481` |
| `KAFKA_BOOTSTRAP`, `KAFKA_TOPIC` | `127.0.0.1:8485`, `notifications` |
| `COMPOSE_PROJECT` | `offb-factory-run8` |
| `BACKEND_CONTAINER`, `LOCKTEST_CONTAINER`, `KAFKA_CONTAINER`, `POSTGRES_CONTAINER` | used only if the container belongs to `COMPOSE_PROJECT`, else looked up in that project |
| `POSTGRES_INIT_SQL` | path of `init.sql` in the postgres container; default: found under `/docker-entrypoint-initdb.d` |
| `POSTGRES_OWNER_USER` | `offboarding_owner` |

Users are those of decision E101. The password is the user name with `-pw`.

## Load test

`./run.sh load` runs `load/setup.py` and then Locust (`load/locustfile.py`): 10 minutes, about 5 requests
and 1 off-boarding per second. Setup installs its own stub mappings for ids starting `10ad0000-`, checks them
through the service and seeds 1000 attempts. `LOAD_DURATION` (for example `30s`) and `LOAD_SEED` change that
(short runs seed 20). `run.sh` removes the load mappings when the run ends.
`reports/load.json` holds p50, p95, p99 and error rate per operation, with the Q101 targets.

## Layout

`features/` scenarios, `features/steps/` one step library, `lib/` stubs, tokens, Kafka, containers and schema
checks, `fixtures/` contracts and e-mail texts. Every scenario creates its own participants and removes its
stub mappings afterwards. Neighbour calls are read from the stub journals, filtered by participant.
