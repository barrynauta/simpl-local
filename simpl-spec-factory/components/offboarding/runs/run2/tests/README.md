# Offboarding black-box test suite (run 2)

Tests the Offboarding component through its HTTP API and, for the @ui scenarios, through its user interface in a browser. It uses behave and requests. It never reads the database and never reads the component's code.

## How to run

    ./run.sh api         # default scenarios, writes reports/api.json
    ./run.sh ui          # browser scenarios (@ui, with the @a11y axe checks), writes reports/ui.json and reports/a11y-*.json
    ./run.sh store-down  # scenarios tagged @store-down (stops and starts Kafka), writes reports/store-down.json
    ./run.sh load        # Locust load test, writes reports/load.json
    ./run.sh dry-run     # parse only, no system needed

`run.sh` creates `.venv` on first use and installs `requirements.txt`. It exits 0 when the run itself worked, even if scenarios failed. The result is in the JSON report.

`SLOW=0 ./run.sh api` leaves out the scenarios tagged @slow (they wait for the 10, 30, 60 and 120 second limits).

## Tags

- `@AC_<story>_<ACn>`: the acceptance criterion the scenario proves, for example `@AC_OFFB-3_AC1`.
- `@D12`, `@E1`, `@Q103`: the decision the scenario proves. Scenarios with no criterion tag carry one.
- Rule ids (`@OWASP-02`, `@SEC-05`) as given in the specs.
- `@negative`: a refusal or failure case.
- `@ui`: browser scenario (Playwright, headless Chromium; `HEADED=1` shows it). Run by `./run.sh ui`, skipped in the API run.
- `@a11y`: axe check (WCAG 2.1 AA) of a main page or dialog; also tagged @ui.
- `@manual`: not automatable; the reason is in COVERAGE.md (none at present).
- `@wip`: written down but not runnable. The reason is in COVERAGE.md.
- `@slow`: waits for a real time limit. `@fault`: kills or starts the backend or Kafka. `@store-down`: Kafka stopped.

## Environment variables

All have defaults from the build profile (see `lib/config.py`). The main ones:

- `API_URL`, `SHORT_EXPIRY_API_URL`: base URL of the component, and of an instance with short test clients.
- `IDP_URL`, `KEYCLOAK_URL`, `WIREMOCK_URL`, `AGENTS_ADMIN_URL`: stubs and token source.
- `KAFKA_BOOTSTRAP`, `BACKEND_CONTAINER`, `KAFKA_CONTAINER`: for the fault steps (Docker CLI).
- `SLOW`: 0 leaves out @slow scenarios.
- Load test: `LOAD_DURATION` (default 10m), `LOAD_USERS` (default 5), `LOAD_HOST`.

## Layout

- `features/`: 17 feature files and `steps/steps.py`, one shared step library.
- `lib/`: configuration, tokens, API calls, stub control (WireMock), contract checks, world model, Docker and Kafka helpers.
- `fixtures/`: contracts the stubs must follow, and the email texts.
- `load/`: Locust test and runner. Not in the default run.
- `tools/`: `selfcheck.py` (stub mappings validate against their contracts offline), `coverage.py` (builds COVERAGE.md).

## Browser scenarios

`./run.sh ui` needs the UI at `UI_URL` (default http://localhost:4733) and Keycloak. It installs Playwright and Chromium on first use. Each scenario opens new browser contexts, so no browser session is stored. Steps: `features/steps/ui_steps.py`; helpers: `lib/ui.py`; UI texts: `fixtures/ux_texts.json` (copy of specs/ux/texts.json). `SLOW=0 ./run.sh ui` leaves out the scenarios that wait for real time limits (OFFB-19 AC5 and AC15). How the browser is told what to read is in COVERAGE.md, section "Browser scenarios".

## Load test

`./run.sh load` runs Locust headless against the component. It uses participant ids that start with `10ad0000-` and installs their stub mappings if missing. The report holds p50, p95, p99 and error rate per operation, and the Q101 p95 target. A decided 404 or 409 answer counts as success.

## Coverage

See COVERAGE.md.
