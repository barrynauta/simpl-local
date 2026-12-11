# Offboarding black-box tests

Python, behave, requests. The suite talks to the running component over HTTP and is configured only through environment variables (names in `support/config.py`, defaults from the build profile).

## Run

    ./run.sh api          # every scenario except @ui, @wip and @store-down; writes reports/api.json
    ./run.sh store-down   # the @store-down scenarios (backend with the store down); writes reports/store-down.json
    ./run.sh load         # Locust load test for Q101 and Q102; writes reports/load.json
    ./run.sh check        # stub contract check and behave --dry-run (no component needed)

Each mode builds its own virtualenv (`.venv`) on first use and exits 0 when the run itself worked; read the result in `reports/<mode>.json`. `SKIP_SLOW=1 ./run.sh api` leaves out the @slow scenarios (timeouts of 30 to 60 seconds, restarts, restore). Extra behave arguments after the mode are passed on, for example `./run.sh api --tags=@OFFB-9`.

## Environment

The names follow `build.yaml`: `API_URL`, `MANAGEMENT_URL`, `TOKEN_URL`, `SHORT_TOKEN_CLIENT`, `OTHER_AUDIENCE_CLIENT`, `OTHER_ISSUER_TOKEN_URL`, `KAFKA_BOOTSTRAP`, `STUBS_URL`, `AGENTS_ADMIN_URL`, `SHORT_EXPIRY_API_URL`, `LOCK_TTL_API_URL`, `STORE_DOWN_API_URL`, `BACKEND_CONTAINER`, `KAFKA_CONTAINER`, `POSTGRES_CONTAINER`, `POSTGRES_OWNER_USER`, `TEST_CLOCK_URL`. Optional: `LOCKTEST_CONTAINER` (otherwise found by the published port of `LOCK_TTL_API_URL`), `VALIDATE_STUBS=0` (skip the contract validation of stub mappings), `LOAD_USERS`, `LOAD_DURATION`, `LOAD_POOL`, `LOAD_FORCE_POOL`, `LOAD_CONFIRMS`.

## Layout

- `features/*.feature`: one file per story or group; `regression.feature` holds REG-001 to REG-003 as given.
- `features/steps/`: the shared step library. `support/`: stubs (WireMock mappings built from the contracts and validated), HTTP, tokens, docker and Kafka helpers.
- `fixtures/`: the contracts the stub answers are validated against, and the e-mail texts.
- `load/`: `locustfile.py` and `report.py`.
- `tools/check_stubs.py`: offline validation of the stub builders against the contracts.
- `COVERAGE.md`: criteria, decisions and quality targets against scenarios, with the gaps and why.

## Tags

- `@AC_<story>_<ACn>`: the criterion. `@D…`, `@E…`, `@Q…`, `@A…`: decisions. Rule ids (`@OWA-API3`, `@BLG-err-problem`, `@NFR-…`) as they appear in the rules.
- `@negative`: the scenario checks a refusal or that nothing changed. `@ui`: written for a browser run, not run here. `@wip`: skipped and listed in COVERAGE.md. `@slow`, `@docker`: long or needs the docker CLI. `@store-down`: needs the backend whose store is down. `@regression`, `@REG-nnn`: a bug that was found once.

## How the checks work

- Stubs answer exactly per contract (every mapping is validated) and keep state where a criterion reads again after a change (participant status and credential status).
- "Nothing stored" and "nothing changed" are proven with reads that cannot fail on the input: the stub journal (calls made), the forced-request list, the log records and the participant as the Identity Provider shows it.
- Time-bound checks use the short durations of the profile (the short-expiry and lock-test backends, the test clock for domain time only).
- Containers are only paused, stopped, killed and started from outside (docker CLI); the service has no test hooks.

## Load test

`./run.sh load` installs its own stub mappings and the participants it needs, then sends 5 requests per second for `LOAD_DURATION` (one off-boarding per second, the rest reads and forced-request calls). Each off-boarding uses a fresh participant, so `LOAD_POOL` must be at least the duration in seconds; when the pool is used up the call goes to a participant whose check fails. `reports/load.json` holds p50, p95, p99 and the error rate per operation and whether the Q101 target was met.
