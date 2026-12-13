# Schema Manager black-box API suite (run 2)

Black-box tests for the Schema Manager API, written from the stories and decisions only. The suite talks HTTP to a running stack. It never starts the component and never reads its code.

Stack: Python 3, behave, requests, rdflib; Playwright for Python and axe-playwright-python for the UI (versions in `requirements.txt`).

## How to run

```
./run.sh api          # all API scenarios          -> reports/api.json
./run.sh store-down   # @store-down scenarios       -> reports/store-down.json
./run.sh ui           # @ui browser scenarios       -> reports/ui.json
./run.sh load         # no load test (see below)    -> reports/load.json
./run.sh dry-run      # parse and match steps only (API and UI), no HTTP
```

`run.sh` creates its own virtual environment in `.venv` on first use. It exits 0 when the run worked and a valid JSON report was written, even if scenarios failed. Read the report for the result. It exits 2 when the run itself broke.

The `ui` mode runs `@ui and not @wip and not @manual` against `UI_URL`. It installs Chromium for Playwright if needed, starts one new browser for the run and a new browser context per scenario, never from a stored state, so every scenario logs in through the login page. Failed scenarios leave a screenshot in `reports/ui-screens/`; the axe results of the `@a11y` scenarios go to `reports/a11y/`.

The `api` mode runs `not @ui and not @wip and not @store-down`. The `store-down` mode runs `@store-down and not @wip` against `STORE_DOWN_API_URL`, a second backend whose triple store is unreachable.

To run one feature or one tag by hand:

```
cd work
.venv/bin/behave features/06_revoke.feature
.venv/bin/behave features --tags="@D24 and not @wip"
```

## What the stack must provide

From `input/build.yaml` and decisions D38 to D43:

- The API at `API_URL`, a store-down variant at `STORE_DOWN_API_URL`.
- Keycloak with the public client `schema-tests` (password grant) and the users `ga-admin` (GA_SCHEMA_ADMIN), `ga-viewer` (GA_SCHEMA_VIEWER), `ga-norole` and `participant`, all with the same password.
- Mailpit for the Provider e-mails (D25).
- A route from the stack to the test host for webhook calls. The suite starts its own receiver on `WEBHOOK_RECEIVER_PORT`; the stack reaches it at `WEBHOOK_RECEIVER_URL_FROM_STACK`.

The store is not reset. Every scenario makes its own unique schema names (`Sm` plus a random part). Scenarios that need a whole scope (for example "no Data schema is PUBLISHED") revoke what is published there; they are tagged `@serial`. Do not run the suite in parallel.

## Environment variables

| Variable | Default | Use |
|---|---|---|
| API_URL | http://localhost:8296/v1 | API base URL |
| STORE_DOWN_API_URL | http://localhost:8299/v1 | API with the store down (@store-down) |
| TOKEN_URL | http://localhost:8293/realms/simpl/protocol/openid-connect/token | Token endpoint |
| TOKEN_CLIENT | schema-tests | OIDC client id |
| TOKEN_CLIENT_SECRET | (empty) | Only for a confidential client |
| USER_PASSWORD | Password1! | Password of all test users |
| USER_GA_ADMIN, USER_GA_VIEWER, USER_GA_NOROLE, USER_PARTICIPANT | ga-admin, ga-viewer, ga-norole, participant | User names |
| SHORT_TOKEN_CLIENT, SHORT_TOKEN_LIFESPAN_SECONDS | (empty), 0 | Client with a short token lifetime, for the @wip expired-token scenario |
| MAIL_API_URL | http://localhost:8295/api/v1 | Mailpit API |
| MAIL_WAIT_SECONDS, MAIL_QUIET_SECONDS | 20, 6 | Wait for an e-mail; quiet period before "no e-mail" holds |
| PROVIDER_EMAILS, NON_PROVIDER_EMAILS | (empty) | Comma-separated addresses of all Providers and of the non-Providers in the participant stub (D41); the @provider-addresses scenario is skipped when unset |
| WEBHOOK_RECEIVER_PORT, WEBHOOK_RECEIVER_BIND | 8298, 0.0.0.0 | Local webhook receiver |
| WEBHOOK_RECEIVER_URL_FROM_STACK | http://host.docker.internal:8298 | Receiver URL as the stack sees it |
| RECEIVER_WAIT_SECONDS, RECEIVER_QUIET_SECONDS | 5, 2 | Wait for a webhook call; quiet period before "no call" holds |
| VOCAB_STUB_REGISTER_URL | (empty) | Vocabulary stub registration, only for @wip scenarios (D42) |
| INTERNAL_VOCABULARY_BASE | (unset; fixtures fall back to https://authority.example/vocabulary-manager/content/) | Base of internal vocabularies, from the build's INTERFACES.md (D23, D42); @internal-vocabulary scenarios are skipped when unset |
| SCHEMA_FIXTURES_DIR | work/fixtures | Replace the Turtle fixtures with samples that pass the build's shape files (D19). `00_fixture_smoke.feature` runs first and shows a mismatch as one clear failure |
| UI_URL | http://localhost:4533 | User interface (build.yaml) |
| UI_TIMEOUT_MS | 15000 | Wait for an element or text in the browser |
| UI_HEADLESS | 1 | Set 0 to watch the browser |
| HTTP_TIMEOUT | 150 | Seconds per HTTP call (webhook retries make writes slow) |
| PAGE_SIZE_FOR_SCANS | 100 | Page size when the suite walks a whole list |

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | Acceptance criterion, for example `@AC_SIMPL-13360_AC1` |
| `@Dnn` | Decision the scenario checks. Every scenario without an AC tag has one. |
| `@API-12`, `@OWASP-02`, `@SEC-05`, ... | Rule ids from `rules.json`, as written there |
| `@negative` | Error or refusal case |
| `@serial` | Arranges a whole scope; do not run in parallel |
| `@slow` | Takes over 30 seconds (webhook timeouts and retries) |
| `@webhook-delivery` | Needs the stack to reach the local receiver |
| `@mail` | Needs Mailpit |
| `@store-down` | Runs only in the store-down mode |
| `@ui` | UI scenarios, Playwright steps in `features/steps/ui_steps.py`; run in `./run.sh ui` |
| `@a11y` | axe check (WCAG 2.1 AA) of one main page of the UI (NFR-10) |
| `@manual` | UI scenario that cannot be automated; the reason is in COVERAGE.md (none at present) |
| `@wip` | Blocked by an open question (see COVERAGE.md); excluded from all modes |
| `@internal-vocabulary` | Needs INTERNAL_VOCABULARY_BASE from the build's INTERFACES.md (D23, D42); skipped with a reason when it is not set |
| `@provider-addresses` | Needs PROVIDER_EMAILS and NON_PROVIDER_EMAILS from the participant stub data (D41); skipped with a reason when they are not set |

## Layout

```
features/            one feature file per area, features/ui for @ui
features/steps/      one shared step library (steps.py) and the browser steps (ui_steps.py)
features/environment.py  receiver start, per-scenario clean-up
support/             config, tokens, HTTP helpers, receiver, Mailpit reader, browser (Playwright)
fixtures/            Turtle schema files (D19 to D23)
tools/               tag_index.py (scenario index), coverage.py (writes COVERAGE.md)
reports/             JSON reports of run.sh
```

## Load test

There is none. No decision of kind Q states a quality target, so there is nothing to measure (NFR-13; see COVERAGE.md). `./run.sh load` writes `reports/load.json` with `"skipped": true` and the reason, and exits 0.

## Coverage

`COVERAGE.md` maps every live acceptance criterion and every decision to scenarios, or gives the reason why there is none. Regenerate it with `.venv/bin/python tools/coverage.py` after changing a feature file.
