# Onboarding: black-box API and UI test suite (steps 40 and 60, run 3)

Behave scenarios written from the stories, the decisions (step 30) and the decided OpenAPI
copy (D65). The suite talks HTTP only. It never reads the database, except for the load
seed that decision D76 asks for.

## Run

```
./run.sh api          # default API scenarios        -> reports/api.json (behave JSON)
./run.sh store-down   # backend without its store     -> reports/store-down.json
./run.sh load         # load test (Q1, Q2, D76)       -> reports/load.json
./run.sh dry          # behave --dry-run: parse check, no system needed
```

`run.sh` creates `.venv` on first use (Python 3, behave, requests, Locust). It exits 0 when
the run itself worked, whether scenarios pass or fail. Extra arguments go to behave, for
example `./run.sh api --tags=@D7` or `./run.sh api features/requests_lifecycle.feature`.
`./run.sh ui` starts every scenario in a new browser context: no stored browser session is
used. Set UI_HEADED=1 to watch the browser, UI_TIMEOUT_SECONDS to change the wait (default 10).

## Environment variables

Defaults are those of the build profile (`input/build.yaml`).

| Variable | Default | Use |
|---|---|---|
| API_URL | http://localhost:8396 | API base; paths in scenarios start with /v1 or /tier1/v2 |
| MANAGEMENT_URL | http://localhost:8397 | /health/liveness, /health/readiness, /metrics |
| TOKEN_URL | http://localhost:8393/realms/simpl/protocol/openid-connect/token | password grant |
| TOKEN_CLIENT | onboarding-tests | public test client |
| MAIL_API_URL | http://localhost:8395 | Mailpit read API |
| STUBS_URL | http://localhost:8390 | WireMock admin and stubs |
| STORE_DOWN_API_URL | http://localhost:8399 | backend with an unreachable store (@store-down) |
| EIDAS_OFF_API_URL | http://localhost:8394 | backend with ONBOARDING_EIDAS_ENABLED=false (@eidas-off) |
| UI_URL, EIDAS_OFF_UI_URL | :4633, :4634 | used by the step 60 UI steps |
| KEYCLOAK_ADMIN_USER, KEYCLOAK_ADMIN_PASSWORD, KEYCLOAK_ADMIN_REALM | admin, admin, master | optional: throw-away users for scenarios that change or delete an account |
| LOGS_CMD | (docker logs of the container that publishes the API port) | command that prints the backend's stdout (business log, D29) |
| EXPIRY_HOUR_SECONDS, JOB_INTERVAL_SECONDS | 1, 2 | the test durations of E6 |
| EVALUATION_WAIT_SECONDS, MAIL_WAIT_SECONDS | 40, 40 | polling limits |
| LOAD_DURATION, LOAD_USERS, LOAD_RPS, LOAD_SEED_COUNT, LOAD_PSQL | 10m, 50, 20, 10000, build profile | load test |

Users are those of decision E1; password = user name + `-pw`.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_SIMPL-nnnn_ACn` | the acceptance criterion a scenario checks |
| `@D7`, `@E6`, `@Q3` | the decisions a scenario depends on |
| `@OWASP-02`, `@NFR-04`, `@BLG-err-problem`, `@API-37` ... | the rules it checks (rule ids from `input/rules.json`) |
| `@negative` | error and abuse cases |
| `@ui` | UI scenario; runs only in `./run.sh ui` (Playwright) |
| `@a11y` | axe-core check of one main page against WCAG 2.1 AA (rule NFR-10) |
| `@manual` | UI scenario that cannot be automated; reason in COVERAGE.md |
| `@wip` | cannot run against the API (reason in a comment above the scenario); skipped |
| `@store-down` | runs only in `./run.sh store-down`, against STORE_DOWN_API_URL |
| `@eidas-off` | runs against EIDAS_OFF_API_URL (D68) |

## How the suite keeps scenarios independent

- Every scenario gets a run id (`{RID}`) and creates its own data: organisation names, rule
  names, MIME values carry it.
- There is at most one onboarding procedure template per participant type (D21). A scenario
  that needs a template first removes the existing one for that type, with the requests that
  still use it, then creates its own.
- After each scenario the hooks delete what it created: requests (the owner for open ones, the
  NOTARY for final ones), templates, MIME types, WireMock mappings and throw-away users.
- Every step parameter passes through one `resolve()` helper (`obtest/resolve.py`):
  `{RID}`, saved values `{R1.id}`, `{T_doc.Statutes.id}`, `{uuid}`, `{repeat:a:256}`, `{now+1d}`.
- "Nothing was stored" is proven with a list read compared client-side, never with a read by a
  rejected name.

## Layout

- `features/*.feature`: scenarios; `features/steps/`: the shared step library
  (`http_steps.py` generic HTTP, `domain_steps.py` templates, requests, stubs, mail, log; one
  module per area for the rest; `ui_steps.py` and `ui_governance_steps.py` are the browser steps).
- `obtest/`: client, tokens, resolver, WireMock, Mailpit, log reader, domain helpers;
  `obtest/ui.py` is the browser layer (Playwright, Keycloak login, API call tracking, locators).
- `tools/ui_report.py`: lists the UI scenarios that did not pass in `reports/ui.json`.
- `fixtures/`: small PDF, PNG, JPEG, JSON and text documents.
- `load/`: the load test (see below).
- `tools/coverage.py`: builds `COVERAGE.md` from the tags.

## Load test

`./run.sh load` (step 70) does this:

1. `load/setup_load.py setup` creates, through the API, a template for INFRASTRUCTURE_PROVIDER,
   one REJECTED request (the seed source) and one work request per load user.
2. `load/seed.sql` clones the seed source 10,000 times straight into PostgreSQL through
   `LOAD_PSQL` (D76). It finds the request table itself and changes the id, every column a
   unique index covers and every owner column, so clones never count against an applicant's
   limit (D15 is never lifted).
3. Locust runs 50 users at 20 requests per second (Q2, Q5): 80 percent reads, 20 percent
   writes, one task per operation Q1 names (GET one, list pages of 50, writes without
   dependency calls, create, approve, fetchEidasAttributes).
4. A sequential sample of 10 MiB uploads measures the Q1 upload target (kept out of the Q2 mix).
5. `load/unseed.sql` and `setup_load.py cleanup` remove the clones and the set-up data.
6. `load/report.py` writes `reports/load.json`: p50, p95, p99, error rate and pass per
   operation, and the throughput check.

Quick check: `LOAD_DURATION=30s ./run.sh load`.
