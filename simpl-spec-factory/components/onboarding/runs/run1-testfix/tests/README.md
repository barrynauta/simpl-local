# Onboarding: black-box API test suite

Written from the specifications and decisions of run 1 (2 Dec 2026), not from the code.
Python 3, behave and requests for the scenarios; Locust for the load test.
The suite talks to the component over HTTP only. It never reads the database.

## Run

```
./run.sh api          # default API scenarios        -> reports/api.json (behave JSON)
./run.sh store-down   # backend without its store    -> reports/store-down.json
./run.sh load         # load test for Q1 and Q2      -> reports/load.json
./run.sh ui           # UI scenarios in Chromium (Playwright), @manual excluded -> reports/ui.json
./run.sh dry-run      # parse all features, report undefined steps; needs no system
```

Each mode creates its virtualenv on first use (`.venv`, `.venv-load`, `.venv-ui`; the UI mode also installs Chromium). Extra arguments go to
behave, for example `./run.sh api --tags=@D7` or `./run.sh api --include 07_lifecycle`.
The script exits 0 when the run itself worked (a report was written), whether scenarios pass
or fail, and 1 when it could not run.

Which scenarios each mode runs:

| Mode | Tags |
|---|---|
| api | everything except `@ui`, `@wip`, `@store-down` |
| store-down | `@store-down`, without `@wip` (the backend at `STORE_DOWN_API_URL`) |
| ui | `@ui`, without `@wip` and `@manual` |

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | the acceptance criterion the scenario checks, for example `@AC_SIMPL-5190_AC4` |
| `@D<n>`, `@E<n>`, `@Q<n>` | the decisions the scenario depends on; a scenario without a criterion tag always has one |
| `@OWA-…`, `@OWT-…`, `@BLG-…`, `@NFR-…`, `@API-…` and other rule ids | the rule from `input/rules.json` the scenario checks, id as is |
| `@negative` | error and abuse cases |
| `@ui` | UI scenario; its browser check is in `support/ui_checks.py`, keyed by the `@AC_` tag |
| `@manual` | UI scenario that cannot be automated; the reason is in COVERAGE.md |
| `@a11y` | axe check of one main page for WCAG 2.1 AA (NFR-10); results in `reports/ui-a11y.json` |
| `@wip` | cannot run against this deployment (for example a value the build profile does not shorten) |
| `@store-down` | needs the backend without its store |

## Environment variables

All configuration comes from the environment. The defaults are the build profile values.

| Variable | Default | Use |
|---|---|---|
| `API_URL` | `http://localhost:8396` | API base; paths `/v1/...` and `/tier1/v2/...` are appended |
| `MANAGEMENT_URL` | `http://localhost:8397` | `/health/liveness`, `/health/readiness`, `/metrics` |
| `TOKEN_URL` | `http://localhost:8393/realms/simpl/protocol/openid-connect/token` | password grant for the test users |
| `TOKEN_CLIENT` | `onboarding-tests` | public client used for the password grant |
| `MAIL_API_URL` | `http://localhost:8395` | Mailpit read API (D20 e-mails) |
| `STUBS_URL` | `http://localhost:8390` | WireMock admin and stubs (E6) |
| `UI_URL` | `http://localhost:4633` | UI start address; the only fixed UI address besides the paths the criteria name |
| `UI_TIMEOUT_MS` | `10000` | Playwright wait for one element |
| `UI_HEADED` | none | `1` shows the browser |
| `STORE_DOWN_API_URL` | `http://localhost:8399` | backend with an unreachable store |
| `STORE_DOWN_MANAGEMENT_URL` | none | its management port; without it the store-down readiness scenario is skipped |
| `PASSWORD_SUFFIX` | `-pw` | password = user name + suffix (E1) |
| `PASSWORD_<USER>` | none | password of one user, for example `PASSWORD_NOTARY1` |
| `NOTARY_USERS` | `notary1,both1` | every user with the NOTARY role, for the e-mail recipient checks |
| `KEYCLOAK_ADMIN_USER`, `KEYCLOAK_ADMIN_PASSWORD` | `admin`, `admin` | only to create throwaway users for DELETE /user (D13) |
| `IDENTITY_ATTRIBUTE_CODES` | read from the stub | identity attribute codes, comma-separated |
| `VALIDATION_URI_BASE` | `https://localhost/validation` | base of validationUri for content check rules (D22). E6 puts the validation stub on host 'localhost'; the stack must make this https URI reach the WireMock /validation stub from inside the component. Set it if the stack exposes the stub under another https base on an allow-listed host |
| `BUSINESS_LOG_COMMAND` | `docker compose -p ob-factory-run1 logs --no-color --no-log-prefix --since 30m` | prints the component's stdout for the D29 log checks |
| `EVALUATION_WAIT_SECONDS`, `JOB_WAIT_SECONDS`, `ACCOUNT_DELETION_WAIT_SECONDS`, `MAIL_WAIT_SECONDS` | 45, 40, 90, 30 | how long to poll for background work |
| `HTTP_TIMEOUT_SECONDS` | 60 | timeout per HTTP call |
| `SKIP_PURGE` | unset | `1` skips removing leftovers of earlier runs before the run |

Test users (E1): applicant1, applicant2, newuser1, newuser2, notary1, manager1, both1, other1, eidas1.

## Data

Every scenario creates its own data. Organisation names start with `bt-` and carry a run id,
so scenarios do not depend on each other and leftovers can be found. After each scenario the
requests it created are removed; before the run, leftovers with the `bt-` prefix are removed
(skip with `SKIP_PURGE=1`). The suite never resets the store.

A rejected request is proven not stored through a list or search filtered on its name
(zero matches), never through a GET, PATCH or DELETE on the rejected value.

## Load test

`./run.sh load` runs `load/locustfile.py` in two phases and then `load/summarise.py`:

1. `mix` (Q2, Q1 per operation, Q5 concurrency): 50 users, 20 requests per second in total,
   10 minutes, 80 percent reads and 20 percent writes.
2. `big` (Q1 upload target): 10 MiB uploads, 2 users at 1 request per second, 2 minutes.

`reports/load.json` holds p50, p95, p99, the error rate and the request rate per operation,
the Q1 target per operation and whether it is met, and whether the Q2 rate was held.
It is not part of the default run.

| Variable | Default |
|---|---|
| `LOAD_USERS`, `LOAD_RPS`, `LOAD_SPAWN_RATE`, `LOAD_DURATION` | 50, 20, 10, `10m` |
| `LOAD_BIG_USERS`, `LOAD_BIG_RPS`, `LOAD_BIG_DURATION` | 2, 1, `2m` |
| `LOAD_APPLICANTS`, `LOAD_EIDAS_USER` | `applicant1,applicant2`, `eidas1` |
| `LOAD_STUB_DELAY_MS` | 100 (Q1: stubs answer in 100 ms; a global WireMock delay, reset to 0 at the end) |

Q1 asks for 10,000 requests in the store. The suite cannot create them through the API,
because D15 allows 10 requests per applicant; step 70 seeds the store when it needs that.

## Files

- `features/*.feature`: API scenarios; `features/store_down/`: store-down scenarios;
  `features/ui/`: UI scenarios, generated by `tools/gen_ui_features.py`.
- `features/steps/`: the shared step library; `support/`: HTTP, tokens, problem checks, mail, stubs, logs.
- `fixtures/`: documents used for uploads.
- `COVERAGE.md`: criteria, decisions and quality targets with their scenarios; generated by
  `.venv/bin/python tools/gen_coverage.py ../input`, which also checks the tag rules.

## UI scenarios (step 60)

Every UI scenario opens a new browser context: no stored session, cookies or storage are loaded or
saved, so each run starts signed out. Login goes through the Keycloak page. Elements are found by the
texts, labels and column names of the criteria and decisions (D27, D28, D34), never by routes, test ids
or CSS of the build; the only paths used are UI_URL and those a criterion names. Test data is created
through the API with the same setup steps as the API scenarios and removed afterwards. Failures leave a
full-page screenshot in `reports/ui-shots/`.
