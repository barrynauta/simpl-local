# Onboarding black-box API test suite

Python, behave and requests. The suite talks to the Onboarding component over HTTP only: through the
Tier 1 gateway, plus the direct store-down and eIDAS-off backends, the WireMock stubs, Mailpit, the
backend log (LOGS_CMD) and the Keycloak admin API (only to restore an account a scenario deletes).
It never resets the store. Every scenario creates its own data with a unique run id (`{RID}`).

## How to run

```
./run.sh check       # stub contract check, dry run (no undefined steps), parse of every feature
./run.sh api         # API scenarios: not @ui, not @wip, not @store_down   -> reports/api.json
./run.sh store-down  # @store_down scenarios against the backend without its store -> reports/store-down.json
./run.sh load        # no load test (see below)                             -> reports/load.json
```

Extra arguments go to behave, for example `./run.sh api --tags=@D22` or `./run.sh api -n "REG-001"`.
Each mode creates `.venv` on first use and installs `requirements.txt` (pinned with upper major bounds).
`run.sh` exits 0 when the run itself worked, whether scenarios pass or fail. It exits non-zero only when
the run broke (no virtualenv, no report, behave crashed).

The stack must be up before `api` (the main backend, gateway, Keycloak, stubs, Mailpit) and before
`store-down` (the store-down backend on STORE_DOWN_API_URL).

## Layout

| Path | What |
|---|---|
| `features/*.feature` | scenarios, one area per file (security, reference data, health, requests, lifecycle, templates, regressions, UI) |
| `features/steps/` | step definitions. `http_steps.py` (generic HTTP and checks) and `domain_steps.py` (set-up and domain checks) form the shared library; the area modules add a few steps of their own |
| `features/environment.py` | hooks: run id per scenario, validation of the stub answers, the suite's own stub mappings |
| `lib/onb/` | helpers: config, tokens, HTTP, placeholder resolution, stubs and journal, domain set-up, mail, logs, Keycloak restore |
| `fixtures/contracts/` | copies of the six OpenAPI contracts, each under its own name; the stub answers are validated against them |
| `fixtures/documents/` | sample files whose content matches their type (pdf, png, jpeg, json, text) |
| `fixtures/stubs/` | the base WireMock mappings the suite installs |
| `load/` | the load entry point; it only records that no load test exists |
| `tools/` | dry-run check and the coverage table generator |
| `coverage/` | per-area coverage notes used to write COVERAGE.md |

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | the scenario checks that acceptance criterion, for example `@AC_SIMPL-5504_AC2` |
| `@D<n>`, `@E<n>` | the decision the scenario checks. A scenario without a criterion tag always has one |
| rule ids (`@API-44`, `@OWASP-08`, `@SEC-05`, `@ARCH-32`, ...) | the project rule from `rules.json` the scenario checks |
| `@negative` | an error or abuse case |
| `@ui` | a UI scenario. Gherkin only; step 60 adds the browser steps. Left out of `api` |
| `@wip` | cannot run against the API as the profile stands (reason in a comment and in COVERAGE.md). Left out of every mode |
| `@store_down` | runs only in the `store-down` mode |
| `@REG-<nnn>` and the other tags of the regression files | kept as they came in `input/regressions/` |

## Environment variables

All configuration comes from the environment. Defaults follow the build profile.

| Variable | Default | Use |
|---|---|---|
| GATEWAY_URL | http://localhost:8396 | Tier 1 gateway |
| APPLICANT_API_URL | GATEWAY_URL/onboardingApplicantApi | base for applicant users (realm onboarding) |
| MANAGEMENT_API_URL | GATEWAY_URL/onboardingManagementApi | base for notary1, manager1, both1, other1 and calls without a token |
| MANAGEMENT_URL | http://localhost:8397 | backend actuator (health) |
| TOKEN_URL | GATEWAY_URL/auth/realms/authority/... | token endpoint, realm authority |
| APPLICANT_TOKEN_URL | GATEWAY_URL/auth/realms/onboarding/... | token endpoint, realm onboarding |
| TOKEN_CLIENT | onboarding-tests | public client for the password grant |
| USER_PASSWORD_SUFFIX | -Pass1! | password = user name + suffix |
| MAIL_API_URL | http://localhost:8395 | Mailpit read API |
| STUBS_URL | http://localhost:8390 | WireMock admin and stub base, as the suite reaches it |
| STUBS_INTERNAL_URL | http://stubs:8080 | WireMock as the backend reaches it (used in validation URIs) |
| STORE_DOWN_API_URL | http://localhost:8399 | backend without a store, direct |
| EIDAS_OFF_API_URL | http://localhost:8394 | backend with eIDAS switched off, direct (D68) |
| LOGS_CMD | docker compose -p ob-factory-run5 logs --no-log-prefix backend | prints the main backend's log |
| KEYCLOAK_ADMIN_URL, KEYCLOAK_ADMIN_USER, KEYCLOAK_ADMIN_PASSWORD | http://localhost:8393, admin, admin | restore the account deleted by DELETE /user |
| EVAL_WAIT_SECONDS | 60 | longest wait for an automatic evaluation |
| JOB_WAIT_SECONDS | 150 | longest wait for a background job (expiry, account deletion) |
| MAIL_WAIT_SECONDS | 45 | longest wait for an e-mail |
| LOG_WAIT_SECONDS | 20 | longest wait for a log line |
| HTTP_TIMEOUT_SECONDS | 40 | timeout of one HTTP call |

## Stubs

The suite installs its own WireMock mappings (metadata `suite=onboarding-tests`) for the Identity
Provider, the Security Attributes Provider and the Document Validation API. Every canned answer is
validated against its contract in `fixtures/contracts/` before the run (`./run.sh check` prints it).
Validator answers are per scenario: the validation URI carries the run id, so scenarios do not share a
validator. Failure overrides are removed by a cleanup at the end of the scenario. Calls are counted from
the WireMock journal only after a mark set once the scenario's own set-up is done, and the suite polls up
to 2 seconds before it judges "called" or "not called". The eIDAS user-info stub is the build's own.

## Load test

There is none. All quality targets (Q1 to Q8) were dropped on 8 Dec 2026 (O42), so no load target is
live. `./run.sh load` writes `reports/load.json` with `"skipped": true` and that reason. See COVERAGE.md.
