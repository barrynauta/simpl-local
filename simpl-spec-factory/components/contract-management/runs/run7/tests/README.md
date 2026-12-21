# Contract Management: black-box API suite

## Run

    ./run.sh api          # default scenarios      -> reports/api.json
    ./run.sh store-down   # backend without store  -> reports/store-down.json  (stack.sh store-down-up first)
    ./run.sh load         # load test (Q1, Q2, Q5) -> reports/load.json
    ./run.sh ui           # writes reports/ui.json: no front end in this run (D1)

The first run creates `.venv`. The exit code is 0 when the run worked, whether scenarios pass or fail.
Dry run: `.venv/bin/python -m behave --dry-run features`. behave 1.3 may label a feature "failed" in a
dry run when it mixes outlines and scenarios; undefined steps would be listed with snippets (there are none).

## Run time

Scenarios run one after another. `@slow` ones wait for the offer timeout (20 s), the establishment timeout
(30 s), signing retries or token expiry (about 2 minutes). `@serial` ones change a stub mode for everyone;
they reset it and wait for the circuit breaker (D62). Never run this suite in parallel.

## Tags

- `@AC_<story>_<ACn>` criterion, `@D..` `@E..` `@Q..` decision, rule ids (`@OWA-API5`, `@API-X01`, ...)
- `@negative` error and abuse cases, `@wip` cannot run against this stack, `@store-down`, `@slow`, `@serial`

## Environment variables (defaults are the test values of the build profile)

API_URL, UI_BACKEND_URL, HEALTH_URL, UI_BACKEND_HEALTH_URL, TOKEN_URL, TOKEN_CLIENT, USER_PASSWORD,
KAFKA_BOOTSTRAP, KAFKA_TOPIC, STUBS_URL, STORE_DOWN_API_URL, CM_API_KEY_CONNECTOR, CM_API_KEY_UI_BACKEND,
CM_API_KEY_MONITORING, CM_API_KEY_PLAIN, UI_API_KEY, PARTICIPANT_ID, COUNTERPARTY_ID,
CONTRACT_UI_FRONTEND_URL, OFFER_TIMEOUT_SECONDS, ESTABLISHMENT_TIMEOUT_SECONDS, CIRCUIT_BREAKER_OPEN_SECONDS.

## Load test

`LOAD_DURATION` (default 10m), `LOAD_USERS` (50), `LOAD_RATE` (20 requests per second in total),
`LOAD_SEED` (10000 stored usage contracts, made with the existence check before the measurement).
Quick check: `LOAD_DURATION=30s LOAD_SEED=100 ./run.sh load`.
`reports/load.json` has p50, p95, p99 and error rate per operation, the p95 targets of Q1 and the misses.

## Assumptions about the stack

- Stub journals (`GET /<stub>/__calls`) return a list, or `{"calls": [...]}`, of entries with `path`
  (or `url`), `headers` and `body`. Calls answered in a failure mode are recorded too.
- Stub control paths are under each prefix: `/vc-issuer/__credentialStatus`, `/signer/__validationResult`,
  `/consent/__consentAssertions`, `/participants/__participants`.
- Participant ids made by the suite have no dots, so they match the id pattern of D11 and D12.

Limits of the load test: the UI offer list is measured over the few offers of the run, not 10,000.
Seeded records are INITIATED, so the 30 s establishment timeout terminates them during the run.
`reports/load.json` states the successful seeds (`seeded`) against the target (`seed_target`).
