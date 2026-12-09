# Onboarding black-box test suite

Behave scenarios that test the Onboarding component over HTTP only, written from the specs and decisions. The
suite never reads the database or the code. Each scenario makes its own data with a unique run id (`{RID}`) and
can run alone.

## How to run

```
./run.sh api          # every runnable API scenario
./run.sh store-down   # scenarios against the backend whose store is down
./run.sh ui           # browser scenarios (Playwright, headless Chromium) and the axe checks
./run.sh load         # no load test: writes a note to reports/load.json
./run.sh dry-run      # parse check, undefined steps, coverage check, stub contract check
```

`run.sh` makes its own virtualenv in `.venv` (Python 3.11 or later; set `PYTHON` to choose the interpreter) and
installs `requirements.txt`. Each mode writes behave JSON to `reports/<mode>.json`. The exit code is 0 when the
run itself worked, also when scenarios failed. It is not 0 when the suite could not run.

Extra arguments go to behave, for example `./run.sh api --tags=@D12` or `./run.sh api -n "approves"`.

Mode filters:

| Mode | Tags |
|---|---|
| api | `not @ui and not @wip and not @store_down and not @manual` |
| store-down | `@store_down and not @wip` |
| ui | `@ui and not @wip and not @manual` |

## Layout

- `features/*.feature`: the scenarios, one file per area. `ui_*.feature` hold the browser scenarios.
- `features/steps/api_steps.py`: the one shared step library. `features/steps/ui_steps.py`: the browser steps;
  every `in the UI, ...` step is dispatched to the most specific matching pattern. `features/lib/ui.py`: the
  browser helpers (one new browser context per scenario, no stored session; elements found by visible texts,
  labels and column names; routes only where the specs name them).
- `features/ui_a11y.feature`: one axe check (WCAG 2.1 AA, rule NFR-10) per main page; results in `reports/a11y/`.
- `tools/check_ui_steps.py`: lists UI step texts without a browser step. `tools/ui_failures.py`: prints the failed
  steps of `reports/ui.json`. Failed UI scenarios leave the page URL, accessibility tree and a screenshot in
  `reports/ui-artifacts/`.
- `features/lib/`: HTTP client and tokens (`api.py`), configuration (`config.py`), domain helpers (`domain.py`),
  WireMock stubs (`stubs.py`) and the neighbour contract checks (`contracts.py`).
- `features/environment.py`: per-scenario run id and clean-up (WireMock mappings, status labels, MIME types).
- `fixtures/documents/`: upload files and a test CSR. `fixtures/stubs/`: stub answers. `fixtures/contracts/`:
  the neighbour contracts the stubs follow.
- `tools/check_coverage.py`: maps tags to criteria and decisions and writes `COVERAGE.md` (`--write`).
  `tools/check_stubs.py`: checks the stub fixtures against the contracts.
- `load/`: no load test (see below).

## Tags

| Tag | Meaning |
|---|---|
| `@AC_SIMPL-5193_AC1` | the scenario tests that acceptance criterion |
| `@D12`, `@E1` | the scenario tests that decision or environment choice |
| `@OWASP-02`, `@API-36`, `@BLG-err-problem`, ... | engine rule the scenario checks, as named in the specs |
| `@negative` | an error or refusal case |
| `@ui` | a browser scenario |
| `@a11y` | an axe accessibility check of one page |
| `@manual` | a browser scenario checked by hand; the reason is in COVERAGE.md |
| `@wip` | cannot run yet; the reason is in COVERAGE.md |
| `@store_down` | runs against the backend whose store is down (STORE_DOWN_API_URL) |
| `@eidas_off` | runs against the backend with eIDAS disabled (EIDAS_OFF_API_URL) |

Every scenario carries at least one criterion tag or one decision tag. `tools/check_coverage.py` fails otherwise.

## Environment variables

All configuration comes from environment variables. The defaults match the factory test stack.

| Variable | Default | Use |
|---|---|---|
| GATEWAY_URL | http://localhost:8396 | Tier 1 gateway |
| APPLICANT_API_URL | GATEWAY_URL/onboardingApplicantApi | applicant calls |
| MANAGEMENT_API_URL (or API_URL) | GATEWAY_URL/onboardingManagementApi | NOTARY, T2IAA_M and anonymous calls |
| MANAGEMENT_URL | http://localhost:8397 | backend port with the actuator health endpoints |
| TOKEN_URL | GATEWAY_URL/auth/realms/authority/protocol/openid-connect/token | tokens of authority users |
| APPLICANT_TOKEN_URL | GATEWAY_URL/auth/realms/onboarding/protocol/openid-connect/token | tokens of applicants |
| TOKEN_CLIENT | onboarding-tests | client of the password grant |
| PASSWORD_SUFFIX | -Pass1! | test password = user name + suffix |
| APPLICANT_USERS | applicant1,applicant2,newuser1,newuser2,eidas1 | users of the onboarding realm |
| MANAGEMENT_USERS | notary1,manager1,both1,other1 | users of the authority realm |
| USER_EMAIL_DOMAIN | example.org | e-mail domain of the test users |
| MAIL_API_URL | http://localhost:8395 | Mailpit API |
| STUBS_URL | http://localhost:8390 | WireMock admin and stubs |
| STUBS_INTERNAL_URL | http://stubs:8080 | WireMock as the backend reaches it (validation URIs) |
| STORE_DOWN_API_URL | http://localhost:8399 | backend whose store is down |
| EIDAS_OFF_API_URL | http://localhost:8394 | backend with eidas.enabled=false |
| UI_URL | http://localhost:4633 | UI |
| UI_TIMEOUT_SECONDS | 15 | wait for a browser element or page |
| UI_HEADED | (empty) | set to 1 to watch the browser |
| EIDAS_OFF_UI_URL | http://localhost:4634 | UI with eIDAS disabled |
| LOGS_CMD | docker compose -p ob-factory-run4 logs --no-log-prefix backend | prints the backend log (business log checks) |
| VALID_IDENTITY_ATTRIBUTE_CODES | empty | identity attribute codes; read from WireMock when empty |
| FLOW_PARTICIPANT_TYPE | CONSUMER | participant type whose template carries the request flows |
| SCRATCH_PARTICIPANT_TYPE | APPLICATION_PROVIDER | participant type whose template is deleted and made again |
| HTTP_TIMEOUT_SECONDS | 30 | timeout of each call |
| EVAL_WAIT_SECONDS | 90 | wait for rule evaluation to settle |
| EXPIRY_WAIT_SECONDS | 180 | wait for the expiry job (needs the E6 interval override) |
| MAIL_WAIT_SECONDS | 60 | wait for an e-mail |
| LOG_WAIT_SECONDS | 30 | wait for a business log line |
| SLOW_VALIDATOR_MS | 6000 | delay of the slow validator stub |

The suite changes shared reference data only inside a scenario and restores it after: status labels (setLabel),
MIME types it creates and the scratch template.

## Load test

There is none. All quality targets Q1 to Q8 are dropped, so no decision sets a target. `./run.sh load` writes a
note to `reports/load.json` and exits 0. See `load/README.md`.

## Coverage

`COVERAGE.md` lists every live criterion with its scenarios or the reason it has none, every decision with its
scenarios or the reason, the Q targets, the contradictions found and the open questions. Regenerate it with
`.venv/bin/python tools/check_coverage.py --write`.
