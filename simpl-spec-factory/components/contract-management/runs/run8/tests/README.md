# Contract Management: black-box API test suite

Python, behave, requests, kafka-python and Locust. It talks HTTP to the two services, to Keycloak and to the control endpoints of the neighbour stubs, and reads the Kafka notification topic. It never touches the code or the stores of the component.

## Run

    ./run.sh api          # default scenarios, report in reports/api.json (behave JSON)
    ./run.sh store-down   # scenarios against STORE_DOWN_API_URL (start that instance first), reports/store-down.json
    ./run.sh load         # load test, reports/load.json
    ./run.sh ui           # no front end in this run (D1): writes an empty report

The first run creates `.venv` from `requirements.txt`. `run.sh` exits 0 when the run worked, whether scenarios pass or fail.

The `api` run works one scenario at a time. Do not run it in parallel: scenarios change stub modes for everyone. The timeout, breaker and retry scenarios make it take several minutes (expect 15 to 25).

Check without a system: `.venv/bin/behave --dry-run features`. behave 1.3 may print "features failed" in a dry run for a file that mixes Scenario Outlines and Scenarios. The exit code is 0 and no step is undefined.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | acceptance criterion checked |
| `@D..`, `@E..`, `@Q..` | decision, environment choice or quality target |
| `@OWA-..`, `@API-X..`, `@SEC-X..`, `@NFR-..`, `@BLG-..` | rule checked |
| `@negative` | error and abuse cases |
| `@slow` | waits for a timeout, a token expiry or retries |
| `@serial` | changes a stub mode for everyone |
| `@store-down` | needs the Contract Manager without its store |
| `@wip` | cannot run yet, see COVERAGE.md |

Fast run without the waiting scenarios: `.venv/bin/behave --tags="not @slow and not @wip and not @store-down" features`.

## Environment variables

Defaults are the values of the build profile.

| Variable | Default |
|---|---|
| `API_URL` | http://localhost:8590/contract/v1 |
| `UI_BACKEND_URL` | http://localhost:8591/contract-ui/v1 |
| `HEALTH_URL`, `UI_BACKEND_HEALTH_URL` | http://localhost:8590/health, http://localhost:8591/health |
| `TOKEN_URL`, `TOKEN_CLIENT` | Keycloak realm `simpl`, `contract-manager-ui` |
| `USER_PASSWORD` | password of cm-writer, cm-reader, cm-norole |
| `STUBS_URL` | http://localhost:8596 |
| `KAFKA_BOOTSTRAP`, `KAFKA_TOPIC` | 127.0.0.1:8595, notifications |
| `STORE_DOWN_API_URL` | http://localhost:8599/contract/v1 |
| `CM_API_KEY_CONNECTOR`, `_UI_BACKEND`, `_MONITORING`, `_PLAIN`, `UI_API_KEY`, `COUNTERPARTY_API_KEY` | the test keys |
| `PARTICIPANT_ID`, `COUNTERPARTY_ID` | the two test participants |
| `OFFER_TIMEOUT_SECONDS`, `ESTABLISHMENT_TIMEOUT_SECONDS`, `CIRCUIT_BREAKER_OPEN_SECONDS` | 20, 30, 5 |
| `CONTRACT_UI_FRONTEND_URL`, `CONSENT_UI_URL` | http://frontend.test, http://stubs:8080/consent-ui (values the services are given) |

## Load test

`./run.sh load` first stores `LOAD_SEED` (10000) usage contracts: `LOAD_SEED_OFFERS` (half) as Consumer offers that are rejected at once, so the UI list is filled, and the rest through the existence check. It runs Locust headless with `LOAD_USERS` (50) at `LOAD_RPS` (20) requests per second for `LOAD_DURATION` (10m), 70 % reads. It leaves the stubs in mode OK and lifts no limit. `reports/load.json` holds p50, p95, p99 (milliseconds), the error rate, the Q1 target and `met` per operation, plus a `throughput` verdict (at least 95 % of the target rate, error rate below 1 %). For a short check: `LOAD_DURATION=30s LOAD_SEED=100 ./run.sh load`.
