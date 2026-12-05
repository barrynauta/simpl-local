# Offboarding black-box test suite

Black-box tests for the Offboarding service (offboarding-be) over HTTP, plus Gherkin for its UI.
Python, behave 1.3.3 and requests. Every setting comes from an environment variable.

## How to run

```
./run.sh api          # default run: every scenario except @ui, @wip and @store-down -> reports/api.json
./run.sh store-down   # scenarios that need the backend without its store       -> reports/store-down.json
./run.sh load         # Locust load test for Q101 and Q102                        -> reports/load.json
./run.sh dry-run      # parse check only, no system needed                        -> reports/dry-run.json
```

Each mode creates `.venv` from `requirements.txt` on first use. behave modes write behave JSON. `run.sh` exits 0
when the run itself worked, whether scenarios passed or failed. It exits 2 when the run could not be done
(no virtualenv, a behave crash, a missing load report, or missing load stub mappings).

To run a subset, call behave directly, for example
`.venv/bin/behave --tags="@AC_OFFB-5_AC1" features` or `.venv/bin/behave features/offb-25-forced-request.feature`.
Set `EXCLUDE_SLOW=1` to skip `@slow` scenarios (they wait for timeouts, retries or a circuit breaker).

The suite needs the docker CLI for the `@fault` scenarios (backend kill, graceful stop, Kafka stop). Each scenario
makes its own participants with fresh UUIDs and its own stub mappings, and removes its mappings at the end.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_OFFB-<n>_AC<m>` | The acceptance criterion the scenario checks. |
| `@D1xx`, `@E1xx`, `@Q1xx` | A decision the scenario relies on or checks. A scenario without a criterion tag always has one. |
| `@OWASP-..`, `@OWA-..`, `@BLG-..`, `@NFR-..` | A rule from `input/rules.json` or an NFR the scenario checks. |
| `@negative` | A refusal or error path. |
| `@ui` | UI scenario. Gherkin only; browser steps come later (step 60). Placeholder steps skip them. |
| `@wip` | Written, not run: not reachable black box. Its body fails on purpose. The reason is in COVERAGE.md. |
| `@slow` | Waits for timeouts, retries or breakers (one minute or more). |
| `@fault` | Stops or kills a container (backend or Kafka). |
| `@store-down` | Needs `STORE_DOWN_API_URL`; runs only in `store-down` mode. |

## Environment variables

| Variable | Default | Use |
|---|---|---|
| `API_URL` | `http://localhost:8486` | Offboarding service. |
| `API_BASE_PATH` | `/v1` | Base path of the API. |
| `MANAGEMENT_URL` | `http://localhost:8487` | Health and metrics. |
| `SHORT_EXPIRY_API_URL` | `http://localhost:8484` | Second instance, same store, forced-request expiry PT20S. |
| `STORE_DOWN_API_URL` | `http://localhost:8489` | Instance without a reachable store. |
| `TOKEN_URL` | `http://localhost:8483/realms/simpl/protocol/openid-connect/token` | Keycloak token endpoint. |
| `TOKEN_CLIENT` | `offboarding-tests` | Client for the password grant. |
| `USER_<NAME>` | name and `<name>-pw` | Override a test user as `name:password` (operator1, operator2, operator3, notary1, usermgr1, other1, noroles1). |
| `KAFKA_BOOTSTRAP` | `localhost:8485` | Kafka for the e-mail notifications. |
| `KAFKA_TOPIC` | `notifications` | Notification topic. |
| `STUBS_URL` | `http://localhost:8480` | WireMock for Identity Provider, Catalogue, Onboarding, Users and Roles. |
| `AGENTS_ADMIN_URL` | `http://localhost:8481` | WireMock admin of the agents (Contract Manager). |
| `STUB_IDP_PATH`, `STUB_CATALOGUE_PATH`, `STUB_ONBOARDING_PATH`, `STUB_USERSROLES_PATH`, `STUB_CONTRACT_PATH` | see `lib/config.py` | Stub base paths. |
| `BACKEND_CONTAINER` | `offb-factory-run1-backend-1` | Container for the `@fault` scenarios. |
| `KAFKA_CONTAINER` | `offb-factory-run1-kafka-1` | Kafka container for the `@fault` scenarios. |
| `OFFBOARDING_DATA_SPACE_NAME`, `OFFBOARDING_AUTHORITY_NAME`, `OFFBOARDING_AUTHORITY_CONTACT`, `OFFBOARDING_TIME_ZONE` | E107 values | Expected values in the e-mail. |
| `UI_URL` | `http://localhost:4733` | UI, for step 60. |
| `HTTP_TIMEOUT` | `90` | Seconds per HTTP call. |
| `EXCLUDE_SLOW` | `0` | `1` skips `@slow`. |
| `LOAD_DURATION` | `10m` | Length of the load run. |
| `LOAD_SEED_ATTEMPTS` | `1000` | Attempts seeded before the load (Q101 condition). |

## Load test

`./run.sh load` runs `load/locustfile.py` headless for `LOAD_DURATION`. Pacing is per request, so the planned
profile is the Q102 profile: 8 users in three classes give 5 requests per second, 1 off-boarding per second (the
setup off-boarding of the forced cycle counts as one), the rest reads of attempts and forced requests. Before the
load starts it checks that the stub mappings for participant ids `10ad0000-` exist (if not, `run.sh` exits 2),
gives those mappings and their agent mappings a 100 ms delay (restored at the end), seeds `LOAD_SEED_ATTEMPTS`
(default 1000) attempts, and reads one participant to record its agents and credentials (the Q101 conditions).
The forced cycle installs mappings for a fresh `10ad0001-` id, gets a STOPPED attempt, creates a forced request,
lists it, confirms (operator2) or cancels it, and removes its mappings at once. `reports/load.json` holds count,
p50, p95, p99 and error rate per operation with the Q101 targets, the achieved rates checked against Q102, and the
Q101 conditions. Every participant is fresh, so any 409 counts as an error; STOPPED results do not.

## Layout

- `features/*.feature`: API scenarios. `features/ui/*.feature`: UI scenarios (Gherkin only).
- `features/steps/`: one shared step library (setup, calls, answers, neighbour journal, flows, UI placeholders).
- `lib/`: configuration, tokens, WireMock client, stub builders, infrastructure helpers.
- `fixtures/texts.json`: UI and e-mail texts used to check the rendered e-mail.
- `load/`: Locust test. `tools/`: coverage generator (`python3 tools/make_coverage.py`).
