# Off-boarding black-box test suite

Tests the Offboarding service over HTTP, from its specifications and decisions. Gherkin and behave; Locust for load.

## Run

| Command | What it does | Report |
|---|---|---|
| `./run.sh api` | every API scenario (not `@ui`, `@wip`, `@store-down`) | `reports/api.json` |
| `./run.sh ui` | every `@ui` scenario in headless Chromium, at `UI_URL`; a new browser context per scenario; screenshots of failures in `reports/screenshots/` (`UI_HEADED=1` shows the browser) | `reports/ui.json` |
| `./run.sh store-down` | scenarios that need a backend without its store, at `STORE_DOWN_API_URL` (`stack.sh store-down-up` first) | `reports/store-down.json` |
| `./run.sh load` | load test for Q101 and Q102, 10 minutes | `reports/load.json` |

Each mode builds its own virtualenv on first use. The exit code is 0 when the run worked, whether scenarios pass or fail.

The stack (backend, second backend, stubs, agents, Keycloak, Kafka, PostgreSQL, test clock) must be running. The suite needs the docker CLI for `@docker` scenarios.

For a quicker run: `.venv/bin/behave --tags="not @ui and not @wip and not @slow and not @docker and not @store-down"`.

Run the scenarios one after another. Some stop containers or move the test clock.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_OFFB-n_ACm` | acceptance criterion |
| `@Dnn`, `@Enn`, `@Qnn` | decision |
| `@OWA...`, `@OWASP-nn`, `@NFR-nn`, `@AD-nn` | rule or architecture decision |
| `@negative` | error or abuse case |
| `@ui` | browser scenario. All its steps start with "in the UI" (`features/steps/ui_steps.py`, `lib/ui.py`) |
| `@a11y` | accessibility check |
| `@wip` | cannot run yet, see COVERAGE.md |
| `@slow` | waits for a timeout, a job or an expiry |
| `@docker` | stops, kills or reads containers, or uses the database |
| `@store-down` | needs the backend without a store |
| `@regression`, `@REG-nnn` | regression scenario from `input/regressions` |

## Environment variables

Defaults follow `build.yaml`. `API_URL` may be given with or without `/v1`.

| Variable | Default |
|---|---|
| `API_URL` | `http://localhost:8486` |
| `SHORT_EXPIRY_API_URL`, `LOCK_TTL_API_URL` | `http://localhost:8484` |
| `STORE_DOWN_API_URL` | `http://localhost:8489` |
| `MANAGEMENT_URL` | `http://localhost:8487` |
| `TEST_CLOCK_URL` | `$MANAGEMENT_URL/test/clock` |
| `TOKEN_URL`, `OTHER_ISSUER_TOKEN_URL` | Keycloak on 8483, realms `simpl` and `other` |
| `TOKEN_CLIENT`, `SHORT_TOKEN_CLIENT`, `OTHER_AUDIENCE_CLIENT` | `offboarding-tests`, `offboarding-tests-short`, `offboarding-tests-other-aud` |
| `PASSWORD_SUFFIX` | `-pw` |
| `UI_URL` | `http://localhost:4733` |
| `STUBS_URL`, `AGENTS_ADMIN_URL` | `http://localhost:8480`, `http://localhost:8481` |
| `KAFKA_BOOTSTRAP`, `KAFKA_TOPIC` | `127.0.0.1:8485`, `notifications` |
| `BACKEND_CONTAINER`, `LOCKTEST_CONTAINER`, `KAFKA_CONTAINER`, `POSTGRES_CONTAINER` | empty: found by published port or compose labels |
| `POSTGRES_OWNER_USER`, `POSTGRES_APP_USER`, `POSTGRES_DB` | `offboarding_owner`, `offboarding`, `offboarding` |
| `DATA_SPACE_NAME`, `AUTHORITY_NAME`, `AUTHORITY_CONTACT`, `GA_TIME_ZONE` | the notice values of the stack (E121) |
| `LOAD_DURATION`, `LOAD_SEED_ATTEMPTS`, `LOAD_FORCED_AGENT_HOST` | `10m`, `1000`, `agent-60.example` |

## Load test

`./run.sh load`, or a short trial: `LOAD_DURATION=30s LOAD_SEED_ATTEMPTS=20 ./run.sh load`.

It first stores `LOAD_SEED_ATTEMPTS` attempts (Q101 asks for 1,000), then runs 5 users at 1 request per second each. The report also says whether 5 requests per second were reached (`throughput`) and whether the default stubs answer in about 100 ms (`stubDelay`). `reports/load.json` holds requests, failures, error rate, p50, p95, p99, the target and `met` per operation. A short run may not reach every forced operation; they are then listed under `missing`.

## Stubs

Each scenario creates its own participants and WireMock mappings, tagged with an owner and removed afterwards. The stubs keep state: a changed status, credential or account is what the next read returns. `python fixtures/validate_stubs.py` checks every stub body against the neighbour contracts in `fixtures/contracts/`.

## What has been checked without the component

- `behave --dry-run`: no undefined steps; every step matches exactly one definition. behave 1.3.3 may print "failed" for a feature that starts with a scenario outline in a dry run; nothing ran and the exit code is 0.
- All API scenarios and a short load run against throwaway WireMock servers posing as the service: setup code ran and the stubs accepted every mapping.
- Not checked: the Kafka, docker, database and Keycloak steps, which need the real stack.
