# Schema Manager black-box API and UI tests

These tests call the Schema Manager over HTTP only. They do not read the code or the store. Every scenario makes its own data, with names that start with `Sm` plus a run id.

## How to run

```
./run.sh api          # all runnable API scenarios        -> reports/api.json
./run.sh store-down   # scenarios against a backend whose store is down -> reports/store-down.json
./run.sh load         # no load test (no Q decision)      -> reports/load.json
./run.sh ui           # UI scenarios in a browser          -> reports/ui.json, reports/a11y.json
./run.sh dry          # parse check, no system needed     -> reports/dry.json
./run.sh stubs        # check the canned stub answers against the neighbour contracts
```

`run.sh` makes its own virtualenv (`.venv`) from `requirements.txt`. Extra arguments go to behave, for example `./run.sh api --tags=@D29`. The exit code is 0 when the run worked and a report was written, whether scenarios pass or fail. It is 2 when the run itself broke.

Before `api`, the stack must be up, the test users must exist (D39), and the stack must reach the webhook receiver that the tests start on port 8298.

Run the API mode serially, as behave does by default. Almost every scenario reads or changes the one-PUBLISHED state of a scope (D7, D8, D53), so the suite is not safe to split across parallel runners. `@serial` marks the scenarios that clear a scope or rely on it most directly.

Before the first scenario, the run creates one schema from `fixtures/resource-valid.ttl`. If the build rejects it with 400, the run stops with "RUN STOPPED: fixture namespaces do not match the build" and the answer of the build (assumption A1). Set `FIXTURE_PRECHECK=0` to skip this.

The `store-down` mode accepts any 5xx problem for an internal failure. D37 keeps the exact 500 answer to component tests, so this mode is informational.

The `api` mode includes two `@slow` scenarios (a slow subscriber, and 10 failed deliveries). Add `--tags=~@slow` to skip them.

## UI scenarios

`./run.sh ui` installs Playwright for Python and axe (`requirements-ui.txt`) and the Chromium browser on first use, then runs every `@ui` scenario except `@wip` and `@manual`. The browser starts once; each scenario gets a new, empty browser context (no stored sessions) and logs in through the identity provider form. Failed scenarios leave a screenshot in `reports/ui-screenshots/`. Elements are found by the texts of the stories and decisions only; see "UI scenarios" in COVERAGE.md.

## Stubs

`stubs/stub_server.py --port 8297` serves the Identity Provider participants list, the Authentication Provider identity attributes, and an Apprise recorder (`POST /notify`, journal at `/__journal/apprise`). The canned answers are in `stubs/canned/`, the contracts in `stubs/contracts/`. `./run.sh stubs` validates every canned answer against its contract.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | The acceptance criterion the scenario checks |
| `@Dnn` | The decision the scenario checks. Every scenario without an AC tag has one. |
| `@OWASP-02`, `@BLG-err-problem`, ... | Rule ids from `rules.json`, as written there |
| `@negative` | The scenario expects a refusal |
| `@ui` | UI scenario, runs in a browser with `./run.sh ui` |
| `@a11y` | axe check of one main page against WCAG 2.1 A and AA |
| `@manual` | Cannot be automated; excluded from every run (none at present) |
| `@wip` | Cannot run with the current settings (see COVERAGE.md, Q1 and Q2) |
| `@serial` | Clears a scope or relies on it directly (one PUBLISHED per scope, or the global SEARCH schema). The whole API mode must run serially anyway. |
| `@needs_internal_vocabulary` | Runs only when `INTERNAL_VOCABULARY_BASE` is set; otherwise skipped with "environment not configured" |
| `@slow` | Takes more than 30 seconds |
| `@store_down` | Runs only in `store-down` mode |

## Environment variables

Defaults come from `input/build.yaml`. All are optional.

| Variable | Default | Use |
|---|---|---|
| `API_URL` | `http://localhost:8296/v1` | Backend base URL, with the `/v1` base path. Location headers are compared on path only, so a gateway in front may change the host. |
| `STORE_DOWN_API_URL` | `http://localhost:8299/v1` | Backend whose store is stopped |
| `TOKEN_URL` | Keycloak token URL on port 8293 | Password grant |
| `TOKEN_CLIENT`, `TOKEN_CLIENT_SECRET` | `schema-tests`, none | Token client |
| `USER_ADMIN`, `USER_VIEWER`, `USER_NOROLE`, `USER_PARTICIPANT` | `ga-admin`, `ga-viewer`, `ga-norole`, `participant` | Test users (D39) |
| `USER_PASSWORD` | `Password1!` | Password of all test users |
| `MAIL_API_URL` | `http://localhost:8295/api/v1` | Mailpit API |
| `APPRISE_JOURNAL_URL` | none | If set, e-mails are read from the Apprise stub journal instead of Mailpit |
| `MAIL_WAIT_SECONDS`, `MAIL_NEGATIVE_WAIT_SECONDS` | 20, 6 | How long to wait for an e-mail, and how long to wait before saying none came |
| `WEBHOOK_RECEIVER_PORT` | 8298 | Port of the receiver the tests start on 127.0.0.1 |
| `WEBHOOK_RECEIVER_URL_FROM_STACK` | `http://host.docker.internal:8298` | The receiver as the backend sees it |
| `EVENT_WAIT_SECONDS` | 2 | Poll time for events (they are sent before the API answers, D24) |
| `INTERNAL_VOCABULARY_BASE` | not set | Base IRI the build's semantic check treats as internal (D23, D42). Without it the `@needs_internal_vocabulary` scenarios are skipped. |
| `EXTERNAL_VOCABULARY_BASE` | not set (fixture uses `https://example.org/vocab/`) | Base IRI the build treats as external. Only when set is the warning code `externalReferenceSkipped` asserted (D23). |
| `FIXTURE_PRECHECK` | 1 | 0 skips the check of the base fixture before the run |
| `PROVIDER_EMAILS` | `data.provider@example.org,app.provider@example.org` | Exact recipients expected for Provider e-mails with the canned stubs (D25) |
| `NON_PROVIDER_EMAILS` | `consumer@example.org,disabled.provider@example.org` | Participants that must get no Provider e-mail |
| `FIXTURES_DIR` | `fixtures/` | Folder with replacement Turtle fixtures (assumption A1) |
| `HTTP_TIMEOUT`, `SLOW_HTTP_TIMEOUT` | 60, 150 | Request timeouts in seconds |
| `LIST_PAGE_SIZE`, `LIST_MAX_PAGES` | 100, 500 | Paging used to read whole lists |
| `UI_URL` | `http://localhost:4533` | Base URL of the UI (`./run.sh ui`) |
| `UI_TIMEOUT_MS` | 20000 | How long a UI step waits for a text, control or call |
| `UI_HEADLESS`, `UI_BROWSER` | 1, `chromium` | 0 shows the browser; another Playwright browser name |
| `HEALTH_URL` | none | Enables the `@wip` health scenario (Q1) |
| `SHORT_TOKEN_CLIENT`, `SHORT_TOKEN_LIFESPAN_SECONDS` | none | Enables the `@wip` expired token scenario (Q2) |

## Load test

There is none. No Q decision sets a response time or throughput target, so there is nothing to measure against (NFR-13). `./run.sh load` writes a `skipped` report.

## Layout

- `features/` feature files; `features/steps/schema_steps.py` the one step library; `features/environment.py` hooks.
- `smtest/` helpers: config, HTTP client and tokens, webhook receiver, mail reader, scenario state.
- `fixtures/` Turtle files. `tools/make_fixtures.py` derives the broken variants from `resource-valid.ttl`.
- `stubs/` neighbour stubs and their contracts.
- `tools/` coverage scripts. See the top of COVERAGE.md.
