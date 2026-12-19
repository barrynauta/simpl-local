# Contract Management API tests

Black-box tests for the Contract Manager (`contract-manager`) and the Contract UI backend (`contract-ui`).
They use HTTP only, plus the stub journals and the Kafka topic that the test stack provides.
The suite starts nothing. Start the stack first.

## Run

    ./run.sh api          # default scenarios, writes reports/api.json
    ./run.sh store-down   # scenarios tagged @store-down, against STORE_DOWN_API_URL, writes reports/store-down.json
    ./run.sh load         # Locust load test, writes reports/load.json

The first run creates `.venv` and installs `requirements.txt`. Set `VENV_DIR` to use another folder.
A mode exits 0 when the run itself worked, even if scenarios failed. Read the JSON for the result.
It exits 2 or more when the run could not start (no libraries, unknown mode, no report written).

Useful settings:

- `BEHAVE_ARGS="--tags=@AC_SIMPL-32505_AC1"` runs part of the suite.
- `SKIP_SLOW=1` skips the scenarios tagged `@slow` (timeouts, expired tokens, circuit breaker waits).
- `behave --dry-run features` (inside the venv, from this folder) checks that every step has code.

The `api` mode excludes `@wip` and `@store-down`.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | The acceptance criterion the scenario checks (for example `@AC_SIMPL-32505_AC1`) |
| `@D12`, `@E1`, `@Q3` | The decision the scenario depends on |
| `@API-37`, `@OWA-API3`, `@BLG-err-problem`, `@NFR-04` ... | Rule ids, as in `rules.json` |
| `@negative` | A refusal or failure path |
| `@slow` | Waits for a timeout or an expiry |
| `@serial` | Changes a shared stub mode. Do not run in parallel with others |
| `@breaker` | Opens the circuit breaker. The cleanup waits for it to close (`BREAKER_WAIT_SECONDS`) |
| `@store-down` | Needs the Contract Manager with an unreachable store (`./run.sh store-down`) |
| `@wip` | Written but not runnable black-box. Reason in `COVERAGE.md` |
| `@ui` | Not used. D1 says UI criteria are tested at the API |

Every scenario has a criterion tag or a decision tag.

## Environment variables

All have a default for the test profile of `build.yaml`.

| Variable | Default |
|---|---|
| `API_URL` | `http://localhost:8590/contract/v1` |
| `UI_BACKEND_URL` | `http://localhost:8591/contract-ui/v1` |
| `HEALTH_URL`, `UI_BACKEND_HEALTH_URL` | `http://localhost:8590/health`, `http://localhost:8591/health` |
| `STORE_DOWN_API_URL` | `http://localhost:8599/contract/v1` |
| `TOKEN_URL`, `TOKEN_CLIENT`, `USER_PASSWORD` | Keycloak at port 8593, client `contract-manager-ui`, `Password1!` |
| `STUBS_URL` | `http://localhost:8596` |
| `KAFKA_BOOTSTRAP`, `KAFKA_TOPIC` | `127.0.0.1:8595`, `notifications` |
| `CM_API_KEY_CONNECTOR`, `CM_API_KEY_UI_BACKEND`, `CM_API_KEY_MONITORING`, `CM_API_KEY_PLAIN`, `UI_API_KEY` | the test keys of `build.yaml` |
| `PARTICIPANT_ID`, `COUNTERPARTY_ID` | `did:web:participant.self.test`, `did:web:participant.counterparty.test` |
| `CONTRACT_UI_FRONTEND_URL` | `http://frontend.test` |
| `OFFER_TIMEOUT_SECONDS`, `ESTABLISHMENT_TIMEOUT_SECONDS` | 20, 30 |
| `BREAKER_WAIT_SECONDS` | 32 |
| `POLL_TIMEOUT_SECONDS` | 10 |
| `SKIP_SLOW` | unset |

The stack must run with the short timing of the test profile: offer timeout 20 s, establishment timeout 30 s,
schedulers every 5 s, outgoing read timeout 5 s, breaker open for 30 s, notification retries after 1, 2 and 4 s.

## Layout

- `features/*.feature`: scenarios. `features/steps/steps.py` is the one shared step library.
- `features/environment.py`: resets the stub journals before every scenario and restores stub modes after it.
- `lib/`: configuration, HTTP client, tokens, stub client, Kafka reader, credential builders, flows.
- `load/locustfile.py`: load test.
- `tools/`: `scan.py` and `gen_coverage.py` build `COVERAGE.md`.
- `COVERAGE.md`: criteria, decisions and the open points.

Each scenario creates its own records with a unique run id (`RUN_ID`) and does not depend on another scenario.
"Nothing stored" is proved by a list filter on the negotiation id, not by a GET on the rejected name.

## Load test

    LOAD_PROFILE=q2 LOAD_DURATION=10m ./run.sh load      # 20 requests per second, 70% reads, 30% writes (Q2)
    LOAD_PROFILE=q1 LOAD_DURATION=5m  ./run.sh load      # 50 users without think time, targets of Q1
    LOAD_SEED_CONTRACTS=10000 LOAD_PROFILE=q1 ./run.sh load   # store 10,000 usage contracts first (list target)

Settings: `LOAD_USERS` (50), `LOAD_RPS` (20), `LOAD_DURATION` (10m), `LOAD_SPAWN_RATE` (10), `LOAD_POOL` (3 records per user).
There is one task per operation named by Q1 and Q2: get usage contract, get UI offer, get agreement, list
usage contracts and UI offers (size 20), search, create, verifications, offer receipt, accept.
`reports/load.json` holds requests, errors, p50, p95, p99 and the Q1 p95 target check for each operation,
and the overall error rate (target below 1%). Tokens are fetched again when the cached one is older than 35 s.
The test never changes a limit. It sets every stub back to OK at the start and at the end.
Stubs must answer within 50 ms (Q1 condition).
