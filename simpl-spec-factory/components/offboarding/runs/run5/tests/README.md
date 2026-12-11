# offboarding-be black-box suite

Black-box API tests for the Offboarding service (offboarding-be), written from the stories, the decided
OpenAPI and AsyncAPI files and the decisions of the factory. Python, behave and requests. The suite talks
HTTP to the service, reads the WireMock journals of the neighbour stubs and the Kafka topic, and uses the
docker CLI for the container faults the decisions allow (E108, D118).

## How to run

```
./run.sh api          # every API scenario except @ui, @wip and @store_down -> reports/api.json
./run.sh ui           # the browser scenarios (@ui, @a11y) against UI_URL   -> reports/ui.json
./run.sh store-down   # the @store_down scenarios (STORE_DOWN_API_URL)       -> reports/store-down.json
./run.sh load         # the Locust load test for Q101 and Q102               -> reports/load.json
```

Each mode creates its virtual environment on first use (`.venv` for behave, `.venv-load` for Locust).
The script exits 0 whenever the run itself worked, whether scenarios passed or failed. It exits 2 when
the run could not happen (no Python, no report written) and 64 for an unknown mode.

Extra arguments go to behave or Locust, for example `./run.sh api --tags=@OFFB-1` or
`./run.sh api features/offb03_refusals.feature`.

Check the suite without a running system:

```
PYTHONPATH=lib .venv/bin/behave --dry-run
```

The stack must be up (the build's stack script) before `api`, `store-down` or `load`. The suite never
starts or resets it. Each scenario creates its own participants with fresh UUIDs and its own stub
mappings, and removes the mappings afterwards.

## Layout

- `features/*.feature`: one file per story (`offbNN_*.feature`) and two cross-cutting files
  (`x_http_contract.feature`, `x_observability_operations.feature`).
- `features/steps/`: one shared step library (`given_steps.py`, `when_steps.py`, `then_steps.py`) and
  `ui_steps.py`, the browser steps of step 60 (driver in `lib/offb/ui.py`).
- `lib/offb/`: configuration, tokens, WireMock client, stub mapping builders, journal reading, Kafka,
  docker and contract schemas.
- `fixtures/`: the decided contracts (`fixtures/contracts/`) used to validate every canned stub answer
  and every answer of the service, and the e-mail texts (`fixtures/email-texts.json`).
- `load/locustfile.py`: the load test.

## Tags

| Tag | Meaning |
|---|---|
| `@AC_<story>_<ACn>` | The criterion the scenario checks, for example `@AC_OFFB-1_AC2`. |
| `@D1nn`, `@E1nn`, `@Q1nn` | The decision the scenario checks. A scenario without a criterion tag carries one. |
| `@API-36`, `@NFR-04`, ... | A rule of `input/rules.json`, with its id as is. |
| `@negative` | An error or abuse case. |
| `@ui` | A browser scenario (Playwright, Chromium). Run by `ui` only. |
| `@a11y` | An axe check (WCAG 2.1 AA) of one page or dialog; also `@ui`. |
| `@manual` | Cannot be automated; not run (none at present). |
| `@wip` | Cannot run against the API as the stack stands (see COVERAGE.md, questions). Not run. |
| `@store_down` | Needs the backend whose store is down. Run by `store-down` only. |
| `@slow` | Waits for a lock expiry, a job interval or a restart (20 s to 2 min). Run by `api`. |
| `@OFFB-n` | The story of the feature file. |

## Environment variables

Defaults come from the build profile (`input/build.yaml`). Set a variable only to point at another stack.

| Variable | Default | Used for |
|---|---|---|
| `API_URL` | http://localhost:8486 | The service (API base /v1). |
| `MANAGEMENT_URL` | http://localhost:8487 | Health, metrics. |
| `TEST_CLOCK_URL` | http://localhost:8487/test/clock | The test clock for domain time (E117, E120). |
| `TOKEN_URL` | http://localhost:8483/realms/simpl/protocol/openid-connect/token | Password grant for the test users. |
| `TOKEN_CLIENT` | offboarding-tests | Public test client. |
| `SHORT_TOKEN_CLIENT` | offboarding-tests-short | Tokens that expire after 5 s (D122). |
| `OTHER_AUDIENCE_CLIENT` | offboarding-tests-other-aud | Token for another audience. |
| `OTHER_ISSUER_TOKEN_URL` | realm `other` on 8483 | Token of another issuer. |
| `STUBS_URL` | http://localhost:8480 | WireMock of the Identity Provider, Catalogue, Onboarding and Users and Roles. |
| `STUB_IDP_PATH`, `STUB_CATALOGUE_PATH`, `STUB_ONBOARDING_PATH`, `STUB_USERSROLES_PATH` | /idp/tier1/v2, /catalogue/v1, /onboarding/v1, /usersroles | Base paths in the stubs. |
| `AGENTS_ADMIN_URL` | http://localhost:8481 | WireMock of the participant agents and the credential-id fixture. |
| `KAFKA_BOOTSTRAP`, `KAFKA_TOPIC` | localhost:8485, notifications | EmailNotification messages. |
| `SHORT_EXPIRY_API_URL`, `LOCK_TTL_API_URL` | http://localhost:8484 | The second backend: forced-request expiry PT20S and lock TTL PT20S. |
| `LOCK_TTL_CONTAINER` | found by `docker ps --filter publish=8484` | Container of the second backend. |
| `STORE_DOWN_API_URL` | http://localhost:8489 | The backend whose store is down. |
| `BACKEND_CONTAINER`, `KAFKA_CONTAINER`, `POSTGRES_CONTAINER` | offb-factory-run5-backend-1, -kafka-1, -postgres-1 | Container faults (E108, D125). |
| `POSTGRES_OWNER_USER`, `POSTGRES_DB`, `POSTGRES_APP_ROLE` | offboarding_owner, offboarding, offboarding | Restore as the owner (E122), grant check (D123). |
| `NOTICE_DATA_SPACE_NAME`, `NOTICE_AUTHORITY_NAME`, `NOTICE_AUTHORITY_CONTACT`, `NOTICE_TIME_ZONE` | Example Health Data Space, Example Governance Authority, support@ga.example, Europe/Brussels | Expected e-mail values (E121). |
| `HTTP_TIMEOUT` | 90 | Client timeout in seconds. |

## Load test

`./run.sh load` runs Locust headless with 5 users at 1 request per second each for 10 minutes (Q102),
against `API_URL`. Change it with `LOAD_USERS` and `LOAD_DURATION` (for example `LOAD_DURATION=1m` for a
short try). The test publishes its own stub mappings for participants whose ids start with `10ad0000-`
and uses the agent host `agent-default.example`; it removes the mappings at the end. There is one task
per operation (offboardParticipant, getOffboarding, createForcedOffboardingRequest,
listForcedOffboardingRequests, cancelForcedOffboardingRequest, confirmForcedOffboardingRequest).
`reports/load.json` holds p50, p95, p99 and the error rate per operation, the p95 target of Q101 and
whether it was met, and the total error rate against 0.1 percent. The load test is not part of `api`.

## UI mode

`./run.sh ui` uses its own virtual environment (`.venv-ui`, `requirements-ui.txt`: Playwright for Python and
axe-playwright-python) and installs Chromium on first use. Each scenario opens a new browser context with no
stored session and logs in through Keycloak. `UI_URL` (default http://localhost:4733) points at the UI; set
`UI_HEADED=1` to watch the browser. Reports: `reports/ui.json`, `reports/a11y/*.json` (axe violations per page),
`reports/ui-screenshots/` (failed scenarios). The UI scenarios must run one at a time: they share the agent host
pool of the stubs with the setup steps of OFFB-27.
