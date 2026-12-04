# Onboarding black-box test suite

A behave suite that tests the Onboarding component through HTTP only, from its
stories and decisions. It never reads the component's code or its database
(the load test seed is the one exception, by decision D76).

## How to run

```
./run.sh api          # every scenario except @ui, @wip and @store_down -> reports/api.json
./run.sh store-down   # only @store_down, against STORE_DOWN_API_URL      -> reports/store-down.json
./run.sh load         # seed and Locust load test (not in the default run) -> reports/load.json
./run.sh ui           # @ui scenarios in Chromium, without @manual and @wip       -> reports/ui.json
```

`run.sh` creates `.venv` on first use and installs `requirements.txt` (behave,
requests, parse, locust, playwright, axe-playwright-python); the ui mode also
installs the Playwright Chromium. Every UI scenario starts in a new browser context
with no stored session, cookies or storage. It exits 0 when the run itself worked and the report was
written; failing scenarios are in the report, not in the exit code. It exits 2 when
the run could not happen (no venv, no report).

Check the suite without a running system:

```
.venv/bin/behave --dry-run          # parses every feature; no undefined steps
.venv/bin/python tools/lint_tags.py # every scenario has an AC tag or a decision tag
.venv/bin/python tools/coverage.py  # rewrites COVERAGE.md
```

## Layout

- `features/*.feature`: API features; `features/ui_SIMPL-*.feature`: UI criteria with browser steps;
  `features/ui_accessibility.feature`: one axe WCAG 2.1 AA check per main page.
- `features/steps/`: step modules (`steps_http.py` generic HTTP and assertions,
  `steps_domain.py` templates, rules, requests, stubs and mail, `steps_ops.py` logs,
  `steps_ui.py` Playwright browser steps that find elements by the texts of
  criteria and decisions only).
- `lib/`: the shared library: `config.py` (environment), `client.py` (tokens, HTTP),
  `stubs.py` (WireMock and Mailpit), `domain.py` (domain helpers), `stepsupport.py`
  (parameter types, the one `resolve()` helper for placeholders, the problem check).
- `fixtures/`: small PDF, PNG and JPEG files and a text file that is not a PDF.
- `load/`: `locustfile.py`, `seed.py` (D76).
- `lib/browser.py`: one Chromium per run, a fresh context per scenario, screenshots of
  failed steps in `reports/ui-shots/`.
- `tools/`: tag lint, coverage generator, `ui_scenarios.py` (browser steps per criterion),
  `ui_apply.py` (writes them into the UI features), `ui_failures.py` (lists failed UI
  scenarios of a report).

## Tags

| Tag | Meaning |
|---|---|
| `@AC_SIMPL-<n>_AC<k>` | the acceptance criterion the scenario checks |
| `@D<n>`, `@E<n>`, `@Q<n>` | the decision the scenario checks; a scenario without an AC tag always has one |
| `@OWA-API3`, `@OWASP-02`, `@BLG-err-problem`, `@NFR-04`, ... | rules from rules.json the scenario checks |
| `@negative` | an error or refusal case |
| `@ui` | a UI criterion with browser steps; runs only in the `ui` mode |
| `@manual` | a UI criterion that cannot be automated; the reason is in COVERAGE.md; never run |
| `@a11y` | an axe WCAG 2.1 AA scan of one main page (NFR-10); violations go to `reports/a11y/` |
| `@wip` | cannot run against the API in a normal run (retention P30D, evaluation timeout PT15M) |
| `@logs` | reads the component's stdout through LOG_COMMAND; runs in the api mode and skips without LOG_COMMAND |
| `@store_down` | runs only in the `store-down` mode |
| `@eidas_off` | calls the second backend started with ONBOARDING_EIDAS_ENABLED=false (D68) |
| `@throwaway` | needs a fresh Keycloak user; skipped without KEYCLOAK_ADMIN_USER and KEYCLOAK_ADMIN_PASSWORD |

## Environment variables

| Variable | Default | Use |
|---|---|---|
| API_URL | http://localhost:8396 | the component (/v1, /tier1/v2) |
| MANAGEMENT_URL | http://localhost:8397 | /health/liveness, /health/readiness, /metrics |
| TOKEN_URL | http://localhost:8393/realms/simpl/protocol/openid-connect/token | password grant |
| TOKEN_CLIENT, TOKEN_CLIENT_SECRET | onboarding-tests, none | the token client |
| TEST_PASSWORD_SUFFIX | -pw | password of each test user is its name plus this (E1) |
| MAIL_API_URL | http://localhost:8395 | Mailpit read API |
| STUBS_URL | http://localhost:8390 | WireMock admin and stubs (E6) |
| VALIDATION_BASE | https://localhost:8443/validation | validationUri of content check rules (D60) |
| EIDAS_OFF_API_URL | http://localhost:8394 | backend with the eIDAS feature off |
| STORE_DOWN_API_URL | http://localhost:8399 | backend without its database |
| UI_URL, EIDAS_OFF_UI_URL | http://localhost:4633, http://localhost:4634 | the UI and the UI with eIDAS off (D68) |
| UI_TIMEOUT | 10 | seconds a browser step waits for an element |
| UI_HEADED | none | set to watch the browser instead of running headless |
| KEYCLOAK_ADMIN_USER, KEYCLOAK_ADMIN_PASSWORD, KEYCLOAK_URL, KEYCLOAK_REALM | none, none, from TOKEN_URL | throwaway users for @throwaway |
| LOG_COMMAND | none | a shell command that prints the component's stdout; enables the @logs scenarios |
| ASYNC_TIMEOUT, HTTP_TIMEOUT | 40, 60 | seconds to wait for jobs and evaluation, and per call |
| SKIP_PRECLEAN | none | set to skip deleting the test users' own leftovers before the run |
| LOAD_PSQL | none | psql command for the load seed, e.g. `docker exec -i onboarding-db psql -U onboarding -d onboarding -At` |
| LOAD_SEED_COUNT, LOAD_USERS, LOAD_SPAWN_RATE, LOAD_DURATION, LOAD_UPLOAD_DURATION | 10000, 50, 5, 10m, 1m | load test shape |

The suite expects the test stack of the build profile: test users of E1, the WireMock
stubs of E6, ONBOARDING_EXPIRY_HOUR_LENGTH=PT1S and job intervals of PT2S (expiry,
stuck job, account deletion, mail outbox), and ONBOARDING_VALIDATION_ALLOWED_HOSTS=localhost.

## How the suite keeps scenarios independent

- Every scenario has its own run id (`{RID}`) in organisation names, comments, rule
  names and MIME values, and makes its own data.
- After each scenario it deletes the requests it created (owner for open requests,
  NOTARY for final ones), removes its WireMock mappings and deletes MIME types it made.
- The shared store has one template per participant type (D21). The suite gives each
  type a role: CONSUMER for requests without rules, DATA_PROVIDER for rule evaluation,
  INFRASTRUCTURE_PROVIDER for eIDAS, APPLICATION_PROVIDER for template create and
  delete (no request is ever made for it). Document templates have fixed names
  ("Document A", "Document B", "Document C", "eIDAS Document"), and rules of earlier
  scenarios are deleted, or set inactive when a request has used them.
- "Nothing was stored" is proved through a list or search, never by a GET, PATCH or
  DELETE on the refused value.

## The load test

`./run.sh load` first runs `load/seed.py`: it clones one APPROVED or REJECTED request
until the store holds 10,000, with every owner column set to a seed owner (D76, D15;
schema found by introspection, the SQL is kept in `load/seed.generated.sql`). Without
LOAD_PSQL, without a final-state row or without an owner column the seed fails and the
load mode exits 2. Locust setup then configures the CONSUMER and INFRASTRUCTURE_PROVIDER
templates, sets a 100 ms fixed delay on every WireMock stub (Q1), and creates a pool of
LOAD_POOL_SIZE (default 9) open and IN_REVIEW requests that the users share round robin;
at stop it deletes them and restores the WireMock settings. It runs Locust twice:

1. `ThroughputUser`, 50 users at 0.4 tasks per second (20 rps) for 10 minutes, 80
   percent reads and 20 percent writes, no upload above 1 MiB (Q2, Q5). One task per
   operation Q1 names: get_request, list_requests, get_document, add_comment,
   upload_document, patch_expiration, create_request, approve, fetch_eidas_attributes.
2. `BigUploadUser`, one user uploading a 10 MiB document for one minute (Q1).

`reports/load.json` holds per operation: requests, p50_ms, p95_ms, p99_ms,
error_rate, the Q1 p95 limit and a pass flag; an operation without samples fails. Each
run records its duration, rps, error rate, any setup error and, for the throughput run,
q2_pass (at least 20 rps with a 2 percent ramp-up tolerance for 10 minutes). The
top-level pass flag is false when any of these fails.
