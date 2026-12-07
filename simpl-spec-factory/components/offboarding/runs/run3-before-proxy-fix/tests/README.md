# Offboarding test suite

Black-box API tests for the Offboarding service (`http://localhost:8486/v1`), written with behave and requests, and browser tests for its user interface (`UI_URL`), written with behave and Playwright for Python.
The suite starts nothing and resets nothing. It works against a running stack and gives every scenario its own
participant ids and its own stub mappings.

## Run

```
./run.sh api          # all API scenarios, writes reports/api.json
./run.sh store-down   # scenarios for the backend with an unreachable store (port 8489), writes reports/store-down.json
./run.sh load         # Locust load test, writes reports/load.json (LOAD_DURATION, default 10m; LOAD_USERS, default 5)
```

`run.sh` makes its own virtualenv (`.venv`) and exits 0 when the run itself worked, also when scenarios failed.
The verdict is in the report. Extra arguments go to behave, for example `./run.sh api features/12_email_notice.feature`.

- `SKIP_SLOW=1` skips the scenarios tagged `@slow` (they wait for the real 10, 30, 60 and 120 second limits).
- `SKIP_FAULT=1` skips the scenarios tagged `@fault` (they stop, kill or restart containers with the docker CLI).

## Settings

Only environment variables, with the defaults of the build profile: `API_URL`, `MANAGEMENT_URL`, `TOKEN_URL`,
`TOKEN_CLIENT`, `SHORT_TOKEN_CLIENT`, `OTHER_AUDIENCE_CLIENT`, `OTHER_ISSUER_TOKEN_URL`, `KAFKA_BOOTSTRAP`,
`KAFKA_TOPIC`, `STUBS_URL`, `AGENTS_ADMIN_URL`, `SHORT_EXPIRY_API_URL`, `STORE_DOWN_API_URL`, `BACKEND_CONTAINER`,
`KAFKA_CONTAINER`, `POSTGRES_CONTAINER`, `TEST_CLOCK_URL`, `POSTGRES_USER`, `POSTGRES_DB`, `AGENT_POOL_SIZE`,
`OFFBOARDING_DATA_SPACE_NAME`, `OFFBOARDING_AUTHORITY_NAME`, `OFFBOARDING_AUTHORITY_CONTACT`,
`OFFBOARDING_TIME_ZONE`, `USER_PASSWORD_SUFFIX`, `HTTP_TIMEOUT`. See `features/support/config.py`.

## Layout

- `features/*.feature`: one file per story group (01 to 14 and 19 are API scenarios; 15 to 18 are the UI stories and 20 the accessibility checks, run by `./run.sh ui`).
- `features/steps/`: step definitions (`given_steps`, `when_steps`, `then_steps`, `fault_steps`).
- `features/support/`: configuration, tokens, the HTTP client, the WireMock client, the neighbour simulator
  (`sim.py`), contract validation of every stub answer (`contracts.py`), the Kafka collector.
- `fixtures/`: the OpenAPI files of the neighbours the stub answers are validated against, and the e-mail texts.
- `load/locustfile.py`: the load test.
- `tools/make_coverage.py`: writes `COVERAGE.md`.

## Tags

- `@AC_<story>_<ACn>`: the criterion a scenario checks (a scenario may carry several).
- `@D12`, `@E1` and similar: the decisions a scenario applies. Rule tags (`@OWA-API3`, `@BLG-err-problem`) are kept as they are.
- `@negative`: a refusal or failure path. `@slow`, `@fault`, `@store-down`: how the scenario needs the stack.
- `@ui`: a browser scenario, run by `./run.sh ui` only (`behave.ini` and `./run.sh api` exclude `@ui` and `@wip`).
- `@a11y`: an axe check (WCAG 2.1 A and AA) of one main page or dialog, also run by `./run.sh ui`.
- `@manual`: not automated, the reason is in COVERAGE.md.
- `@wip`: not run until the question in COVERAGE.md is answered.

## How the checks work

- Neighbours are observed through the WireMock request journals (D103). A journal check reads by filter (participant
  id, path, agent host) and from a mark taken just before the call; it never reads by position.
- "Nothing stored" is proven by a read that cannot fail on the rejected input: for attempts a forced request creation
  that answers 409 invalidState only if no attempt is recorded, for forced requests an unfiltered list.
- Every stub answer is validated against the OpenAPI file of the neighbour before it is registered.
- The agent host of a participant comes from a pool of 60 hosts (E112); the credential id of the host comes from the
  fixture of the agents admin port.
- The Identity Provider stub of the stack keeps credential and participant status itself. A scenario gives the
  starting status in one unfiltered list; the suite reads the status back from the stub after each call.
- Time: the real limits are kept (10, 30, 60, 120 seconds). The forced request expiry runs on the second backend
  (`SHORT_EXPIRY_API_URL`); working-day rules use the test clock (`TEST_CLOCK_URL`).

## Known limits

See "Open questions and unclear decisions" in COVERAGE.md. The suite was only partly run against a live stack.

## The browser scenarios

- Every scenario starts a new browser context without cookies or storage and logs in again through the Keycloak form
  (user name and password of decision E101); nothing is kept between scenarios or between runs. `./run.sh ui` removes
  the old screenshots of failed scenarios first (`reports/ui-screenshots`).
- Elements are found by the visible texts of `fixtures/texts.json` (a copy of `specs/ux/texts.json`), by the column
  names of decision D111 and by the standard roles table, row, dialog, button and link. No route other than the two of
  decision E109, no test id and no class of the build is used.
- The Identity Provider stub of the stack has no answer for the participant list. Each scenario registers its own list
  answers (all filter sets and pages, validated against the contract) and removes them afterwards.
- The Offboarding API is called by the real backend only where a scenario can use real data. Answers that cannot be
  called up on demand (a 503, a late answer, a pending forced request of another operator, any 4xx) are given as
  canned answers at the network level of the browser (`page.route`), validated against `offboarding-v1.yaml`. The
  effect the service would have on the Identity Provider (the new participant status) is applied to the stub when the
  canned answer is sent, so the list and the detail page read it again as in real life.
- `UI_HEADED=1` shows the browser. `SKIP_SLOW=1` skips the scenario that waits for the 75 seconds of OFFB-19/AC15.
