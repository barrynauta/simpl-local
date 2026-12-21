# Contract Management: black-box API suite

Python, behave and requests. HTTP only, plus reading the Kafka `notifications` topic (SIMPL-21966) and the control endpoints of the stub service (decision E6). The suite does not start the component.

## Run

    ./run.sh api          # default scenarios (not @wip, @ui, @store-down) -> reports/api.json
    ./run.sh ui           # no front end in this run (decision D1): writes an empty reports/ui.json
    ./run.sh store-down   # @store-down, against STORE_DOWN_API_URL -> reports/store-down.json
    ./run.sh load         # Locust load test -> reports/load.json

The first run makes `.venv` from `requirements.txt` (set `PYTHON` to choose the interpreter). Exit code 0 means the run worked, not that all scenarios passed. A full API run takes a long time: it has timeout scenarios (20 s and 30 s), breaker waits (6 s) and one expired-token scenario (125 s).

One run at a time against one stack: scenarios switch stub modes for everyone (`@serial`). Do not run behave in parallel.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | acceptance criterion checked |
| `@D..`, `@E..`, `@Q..` | decision the scenario depends on |
| `@OWA-..`, `@OWASP-..`, `@OWT-..`, `@NFR-..`, `@API-X..`, `@SEC-X..` | rule checked |
| `@negative` | error and abuse cases |
| `@slow` | waits for a timeout, retries or token expiry |
| `@serial` | changes a stub mode; restores it afterwards |
| `@store-down` | needs the second Contract Manager without its store |
| `@wip` | cannot run against the API (broker failure) |

Skip the slow ones by hand: `.venv/bin/behave --tags="not @slow and not @wip and not @store-down"`.

## Environment variables

Defaults are the values of the build profile.

`API_URL`, `UI_BACKEND_URL`, `HEALTH_URL`, `UI_BACKEND_HEALTH_URL`, `STORE_DOWN_API_URL`, `TOKEN_URL`, `TOKEN_CLIENT`, `USER_PASSWORD` (users cm-writer, cm-reader, cm-norole), `CM_API_KEY_CONNECTOR`, `CM_API_KEY_UI_BACKEND`, `CM_API_KEY_MONITORING`, `CM_API_KEY_PLAIN`, `UI_API_KEY`, `COUNTERPARTY_API_KEY`, `PARTICIPANT_ID`, `COUNTERPARTY_ID`, `KAFKA_BOOTSTRAP`, `KAFKA_TOPIC`, `STUBS_URL`, `OFFER_TIMEOUT_SECONDS`, `ESTABLISHMENT_TIMEOUT_SECONDS`, `CIRCUIT_BREAKER_OPEN_SECONDS`.

Two values the profile does not list under `tests.environment`; override if the stack differs:

- `CONSENT_UI_URL` (default `http://stubs:8080/consent-ui`): base of `consentAssertion.manageUrl` (D23).
- `CONTRACT_UI_FRONTEND_URL` (default `http://frontend.test`): base of `offerUrl` (D56).

## What the suite assumes about the stubs

- `GET /<neighbour>/__calls` answers a list, or an object with `calls`. Each entry has `path`, `headers` and `body` (object or JSON text). `method` is optional.
- Calls are filtered by the scenario's own contract negotiation ID (in the path or the body), so journals are never cleared.
- `POST /<neighbour>/__control {"mode": ...}` exists for all eight neighbours.
- The VC Issuer stub answers ACTIVE and the Signer Service stub VALID for credential ids they have never seen.
- The VC that the VC Issuer and Signer stubs return carries the subject it was asked to sign.

## Load test

    ./run.sh load

50 users and 20 requests per second in total, about 70 % reads and 30 % writes, for 10 minutes. It first stores `LOAD_SEED` (default 10000) usage contracts. Settings: `LOAD_USERS`, `LOAD_RPS`, `LOAD_DURATION`, `LOAD_SPAWN_RATE`, `LOAD_SEED`. A short check: `LOAD_DURATION=30s LOAD_SEED=200 ./run.sh load`. The report has p50, p95, p99 and error rate per operation, and whether p95 meets the Q1 limit.

The establishment timeout of the test profile (30 s) ends the seeded and older records during the run. They stay stored and listed, so the list sizes hold, but reads then see TERMINATED records.
