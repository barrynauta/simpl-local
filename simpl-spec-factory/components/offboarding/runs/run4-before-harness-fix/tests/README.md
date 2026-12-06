# Black-box test suite of the Offboarding component (run 4)

Python, behave and requests. The suite talks to the running stack only: the API, the management port, Keycloak, Kafka,
the WireMock stubs and the docker CLI. It reads no source of the service. It never starts or stops the stack
(`bash stack.sh up` does that).

## How to run

```
bash run.sh api         # all scenarios except @wip, @store-down and @ui
bash run.sh store-down  # the scenarios that need the backend with an unreachable store (port 8489)
bash run.sh load        # Locust load test (decisions Q101 and Q102)
bash run.sh ui          # browser scenarios (@ui, @a11y): Playwright, Chromium; report in reports/ui.json
```

Each mode makes its own virtualenv in `.venvs/<mode>`, writes its report to `reports/<mode>.json` and always exits 0.
Read the report to see the result: behave JSON for `api` and `store-down`, `reports/load.json` for `load`.

Short forms: `SKIP_SLOW=1 bash run.sh api` leaves out the scenarios tagged `@slow` (waits of 20 s to 3 minutes, container
restarts). `LOAD_DURATION=60s bash run.sh load` makes a short load run (the default is 10m, as Q102 says).
To run one scenario: `.venvs/api/bin/python -m behave features -n "part of the title"` (set `PYTHONPATH` to this folder).
`.venvs/api/bin/python -m behave --dry-run features` lists every step and shows undefined steps.

## Order and side effects

Scenarios create their own participants (UUIDs) and their own stub mappings and remove them afterwards. Nothing resets the store.
Some scenarios change the stack: they kill, stop or pause the backend, Kafka or PostgreSQL and restore them in a finalizer.
The scenarios tagged `@restore` and `@shutdown` (feature 12) restart the backend and run last. Do not run two suites against the same stack at the same time.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | the acceptance criterion the scenario checks, for example `@AC_OFFB-4_AC2` |
| `@D..`, `@E..`, `@Q..` | the decision or quality target the scenario checks |
| `@API-..`, `@OWASP-..`, `@NFR-..`, `@MACH-..`, `@AD-..` | a rule id where the rule is observable from outside |
| `@negative` | the scenario expects a refusal or an error answer |
| `@ui` | browser scenario (steps start with `[UI]`, run with `run.sh ui`, left out of `run.sh api`) |
| `@a11y` | browser scenario with an axe-core check for WCAG 2.1 level AA |
| `@manual` | not automated (none at the moment; the reason is in COVERAGE.md) |
| `@wip` | not yet runnable, skipped (none at the moment) |
| `@slow` | waits for 10 s to 3 minutes of real time or restarts a container |
| `@store-down` | needs the backend on `STORE_DOWN_API_URL` |
| `@short-expiry` | needs the backend on `SHORT_EXPIRY_API_URL` (forced request expiry of 20 s) |
| `@fault`, `@crash`, `@restore`, `@shutdown` | the kind of fault the scenario injects |

## Environment variables

All have the defaults of the build profile (`harness/config.py`).

| Variable | Default |
|---|---|
| `API_URL` | `http://localhost:8486` |
| `MANAGEMENT_URL` | `http://localhost:8487` |
| `TOKEN_URL`, `TOKEN_CLIENT` | `http://localhost:8483/realms/simpl/protocol/openid-connect/token`, `offboarding-tests` |
| `SHORT_TOKEN_CLIENT`, `OTHER_AUDIENCE_CLIENT`, `OTHER_ISSUER_TOKEN_URL` | `offboarding-tests-short`, `offboarding-tests-other-aud`, the `other` realm token URL |
| `KAFKA_BOOTSTRAP`, `KAFKA_TOPIC` | `localhost:8485`, `notifications` |
| `STUBS_URL`, `AGENTS_ADMIN_URL` | `http://localhost:8480`, `http://localhost:8481` |
| `SHORT_EXPIRY_API_URL`, `STORE_DOWN_API_URL` | `http://localhost:8484`, `http://localhost:8489` |
| `BACKEND_CONTAINER`, `KAFKA_CONTAINER`, `POSTGRES_CONTAINER` | `offb-factory-run4-backend-1`, `-kafka-1`, `-postgres-1` |
| `TEST_CLOCK_URL` | `http://localhost:8487/test/clock` |
| `SKIP_SLOW` | `0` |
| `CLIENT_TIMEOUT` | `90` (seconds, the client timeout of a call) |
| `LOAD_DURATION`, `LOAD_FORCEABLE`, `LOAD_CONFIRMS`, `LOAD_SEED_ATTEMPTS`, `LOAD_REPORT` | `10m`, `12`, `6`, `20`, `reports/load.json` |

Users are the ones of decision E101 (`operator1` to `operator3`, `notary1`, `usermgr1`, `other1`, `noroles1`, `operator-clientrole`); the password is the user name plus `-pw`.

## How the stubs work

The suite sets WireMock mappings for each scenario through the admin API and removes them afterwards. The stub answers
validate against copies of the neighbour contracts in `fixtures/contracts`. The stubs keep state (participant status,
credential status, Tier 1 accounts) with WireMock scenario states, so the service reads back what it wrote. Each
participant gets its own agent host from the pool `agent-01.example` to `agent-60.example`, so the call journal tells
participants apart. A neighbour's calls are checked through the stub journals (decision D103).

## Layout

```
features/        the scenarios (01 to 13) and the step modules in features/steps
harness/         shared code: configuration, tokens, contract validation, stubs (world.py), API client, docker, Kafka
fixtures/        contract copies and the texts of the e-mail screen
load/            Locust load test
reports/         JSON reports of the runs
run.sh           the entry point
COVERAGE.md      criteria, decisions and quality targets against scenarios
```

## Load test

`load/locustfile.py` has one task per operation, named as the operation ids: `offboardParticipant`, `getOffboarding`,
`listForcedOffboardingRequests`, `createForcedOffboardingRequest`, `cancelForcedOffboardingRequest` and
`confirmForcedOffboardingRequest`. Five users send one request per second each (5 requests per second, Q102), with
about one off-boarding in five requests, each on a fresh participant id starting with `10ad0000-` and the host
`agent-default.example`. A few participants whose contract check cannot be performed are built at the start for the forced
request operations; a confirmation uses one of them once, so the number of confirmations is limited by `LOAD_CONFIRMS`.
The report `reports/load.json` holds requests, failures, error rate, p50, p95 and p99 in milliseconds per operation, the
Q101 target and whether it was met. A 409 answer and a STOPPED result are not counted as errors. The test never lifts a limit of the component.
Note that the setup attempts count towards the load (A37).
