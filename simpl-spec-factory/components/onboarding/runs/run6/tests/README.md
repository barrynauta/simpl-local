# Onboarding test suite (run 6: API from step 40, UI from step 60)

Black-box tests of the Onboarding component over HTTP, written from the specs and the decisions.
Python 3, behave, requests. The suite never reads the database and never starts the component.

## Run

```
./run.sh api          # every API scenario through the gateway
./run.sh store-down   # the @store_down scenarios (the stack must run its store-down backend)
./run.sh ui           # every @ui scenario in Chromium (Playwright), not @manual; reports/ui.json
./run.sh load         # no load test: writes reports/load.json saying why
```

`run.sh` makes its own virtualenv in `.venv` from `requirements.txt`, writes behave JSON to
`reports/<mode>.json`, and exits 0 when the run itself worked (failed scenarios included). Extra arguments
after the mode go to behave, for example `./run.sh api --tags=@lifecycle` or `./run.sh api --dry-run`.

Checks without a running system:

```
behave --dry-run features          # parses, no undefined steps
python3 tools/check_tags.py        # tag rules, REG ids, counts per file and tag kind
python3 tools/check_stubs.py       # every stub answer against the neighbour's contract
python3 tools/write_coverage.py ../input   # regenerates COVERAGE.md
```

## Configuration (environment variables only)

Defaults follow the build profile (`input/build.yaml`).

| Variable | Default | Use |
|---|---|---|
| GATEWAY_URL | http://localhost:8396 | Tier 1 gateway |
| APPLICANT_API_URL | GATEWAY_URL/onboardingApplicantApi | applicant users (realm onboarding) |
| MANAGEMENT_API_URL (or API_URL) | GATEWAY_URL/onboardingManagementApi | notary1, manager1, both1, other1, calls without a token |
| TOKEN_URL | GATEWAY_URL/auth/realms/authority/protocol/openid-connect/token | management users |
| APPLICANT_TOKEN_URL | GATEWAY_URL/auth/realms/onboarding/protocol/openid-connect/token | applicant users |
| TOKEN_CLIENT | onboarding-tests | password grant client |
| PASSWORD_SUFFIX | -Pass1! | password = user name + suffix |
| MANAGEMENT_URL | http://localhost:8397 | health of the main backend |
| STORE_DOWN_API_URL | http://localhost:8399 | backend without its store (direct) |
| EIDAS_OFF_API_URL | http://localhost:8394 | backend with eIDAS off (direct, same store) |
| MAIL_API_URL | http://localhost:8395 | Mailpit read API |
| STUBS_URL | http://localhost:8390 | WireMock admin and stubs |
| STUBS_INTERNAL_URL | http://stubs:8080 | validator base URL as the backend sees it |
| LOGS_CMD | docker compose -p ob-factory-run6 logs --no-log-prefix backend | reads the main backend's log |
| KEYCLOAK_ADMIN_URL, KEYCLOAK_ADMIN_USER, KEYCLOAK_ADMIN_PASSWORD | http://localhost:8393, admin, admin | throw-away applicant accounts |
| APPLICANT_REALM, APPLICANT_USERS, NOTARY_EMAILS | onboarding, applicant1,...,eidas1, notary1@example.org | realm and users |
| HTTP_TIMEOUT, EVALUATION_WAIT, EXPIRY_WAIT, ACCOUNT_DELETION_WAIT, MAIL_WAIT, LOG_WAIT | 30, 45, 150, 120, 40, 20 s | waits |
| RUN_UI_STEPS | unset | set to 1 to let @ui scenarios run; `./run.sh ui` sets it |
| UI_URL, EIDAS_OFF_UI_URL | http://localhost:4633, http://localhost:4634 | the UI with eIDAS on, and the second UI with eIDAS off (D68) |
| UI_WAIT | 15 s | how long a UI check waits for a text, a control or a dialog |
| UI_HEADLESS | 1 | 0 shows the browser |

## UI steps (step 60)

`./run.sh ui` installs Playwright and Chromium into `.venv` when missing and runs every `@ui` scenario that is
not `@manual` or `@wip`. Every browser session is a new browser context: no profile, cookies or storage
state are kept between scenarios or runs. A failed UI step leaves a screenshot in `reports/ui-screens/`.

- The generic scenarios of `features/ui/` carry the criterion as text. The step `the UI shows` runs the case
  registered for the scenario's AC tag: `lib/onbtest/ui_cases_templates.py` (template manager pages) and
  `lib/onbtest/ui_cases_requests.py` (applicant, NOTARY, login and access). The case follows the actor the
  criterion names, not the user of the generic `Given` line where the two differ.
- Elements are found by the texts, labels, column names and button names that the criteria and decisions
  give. Routes are used only where a criterion or decision names them (`lib/onbtest/ui.py`).
- Data is made through the API with the scenario's run id; applicant criteria use a throw-away applicant
  account that is removed at the end (eIDAS criteria use eidas1, the only account whose token carries
  idp=eidas).
- Every check of a text waits for it (UI_WAIT); a page may read again after an action before it shows its
  final text, so no check reads a dialog or a message once at the moment it appears.
- `features/ui/ui_accessibility.feature` (`@a11y`, NFR-10) runs axe-core for WCAG 2.1 AA on each main page;
  REG-006 and REG-007 cover the other pages.

## Layout

- `features/NN_*.feature`: API features by topic. `features/regression/`: REG-001 to REG-021.
  `features/ui/`: one feature per UI story, generic `@ui` scenarios, and the accessibility feature.
- `features/steps/`: one shared step library: `api_steps.py` (HTTP and response checks), `domain_steps.py`
  (templates, rules, requests, documents, eIDAS), `observe_steps.py` (stub journal, mail, business log,
  health, throw-away accounts), `ui_steps.py` (Playwright steps of step 60).
- `lib/onbtest/`: config, HTTP and tokens, WireMock stubs, domain helpers, observers, the quote-safe step
  matcher, per-scenario state; `ui.py` (browser sessions), `ui_kit.py` (data and page actions of the UI
  cases), `ui_cases*.py` (one case per UI criterion).
- `fixtures/contracts/`: copies of the neighbour and own contracts under their own names. `fixtures/stubs/`:
  canned answers, validated against those contracts before use. `fixtures/documents/`: files whose content
  matches their MIME type.
- `tools/`: tag, stub and coverage checks. `load/`: why there is no load test.

## How scenarios keep their data apart

Every scenario has its own run id (`{RID}`) in names, organisations and e-mails. Templates are one per
participant type and shared, so a scenario that needs a template deletes the requests of that type through
the API (the NOTARY for final ones, the owner otherwise) and makes a fresh template. Stub mappings of a
scenario have priority 1 and are removed when it ends; suite defaults have priority 3. Journal checks count
only calls logged after the scenario mark and poll up to 2 s. "Nothing stored" is proved by listing without
a filter and comparing on the client side.

## Tags

`@AC_<story>_<ACn>` for criteria, `@Dnn` and `@En` for decisions, rule tags such as `@OWA-API8`,
`@negative`, `@ui` (Gherkin only here), `@wip` (needs a stack setting that is not available, see
COVERAGE.md), `@store_down`, `@regression` with `@REG-nnn`. Every scenario has an AC tag or a decision tag.
