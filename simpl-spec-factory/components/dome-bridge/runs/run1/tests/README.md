# Black-box suite of the DOME Marketplace Bridge (run 1)

Python 3, behave and requests; Locust for the load test. The suite talks HTTP to the Bridge only.

## Run

```
bash stack.sh up             # the build's stack, from a clean state (E5)
./run.sh api                 # default scenarios -> reports/api.json
bash stack.sh store-down-up
./run.sh store-down          # -> reports/store-down.json
./run.sh load                # -> reports/load.json
./run.sh ui                  # -> reports/ui.json (all @manual: this build has no UI)
```

`run.sh` creates `.venv` on first use. It exits 0 when the run worked, whether scenarios pass or fail.
Scenarios run one at a time. A full `api` run takes roughly half an hour or more (retry delays, circuit
pauses, Bridge restarts).

`api` runs in three passes (E5): `@no_onboarding`, then `@first_onboarding`, then the rest. Run it on a
clean stack: on a used store the `@no_onboarding` scenarios fail with a "needs a clean stack" message.

## How the neighbours are faked

The stack's WireMock stubs (`dome`, `schemas`) get one mapping with priority 1 through `/__admin/mappings`
that proxies every call to two small stateful fakes inside the test process (`lib/fakes.py`, ports 18690
and 18691). The fakes follow `specs/stubs/dome` and the Schema Manager delta, keep state, inject faults
and keep the request journal. The mappings are removed after each pass.
`fixtures/check_contracts.py` validates the fake answers against the two contracts.

So the suite needs: WireMock admin API on both stub ports, and containers that reach the host
(`host.docker.internal`; Docker Desktop and OrbStack do this).

## What else the suite touches

| Need | Used for | How |
|---|---|---|
| OpenBao root token | writing the DOME credential, as the Federation Manager does | `OPENBAO_TOKEN`, else the `openbao` container's dev root token, else `root` |
| Container logs | audit entries (D25), log criteria | `docker compose -p $COMPOSE_PROJECT logs` (`LOG_CMD`) |
| Docker restart, kill, start of the Bridge | schema not in memory (E7), stopped replica | the container that publishes the API port (`BRIDGE_CONTAINER`) |
| Stack command | other quick-search attributes (E8) | `bash $STACK_SCRIPT quick-search a,b` (`QUICK_SEARCH_CMD`, `{values}` is replaced). Without it (or if it does not restart the Bridge) those 2 scenarios are skipped and not verified |

## Environment variables

`API_URL`, `MANAGEMENT_URL`, `TOKEN_URL`, `TOKEN_CLIENT`, `SHORT_TOKEN_CLIENT`, `DOME_STUB_URL`,
`SCHEMA_STUB_URL`, `OPENBAO_URL`, `STORE_DOWN_API_URL` (defaults as in build.yaml);
`FM_USER`, `QMA_USER`, `PUBLISHER_USER`, `NOROLE_USER` (password = user name + `-pw`);
`OPENBAO_TOKEN`, `COMPOSE_PROJECT`, `LOG_CMD`, `BRIDGE_CONTAINER`, `STACK_SCRIPT`, `QUICK_SEARCH_CMD`;
`FAKE_HOST`, `FAKE_BIND` (127.0.0.1 on macOS, else 0.0.0.0), `FAKE_DOME_PORT`, `FAKE_SCHEMA_PORT`;
`DATA_SPACE_ID`, `EXT_REF_ATTRIBUTE`, `RETRY_DELAYS`, `LEASE_SECONDS`, `CIRCUIT_OPEN_SECONDS`,
`DEADLINE_SLACK_SECONDS` (20); `LOAD_USERS` (10), `LOAD_TIME` (2m).

## Tags

`@AC_<story>_<ACn>` criterion, `@D..` `@E..` `@Q..` decision, rule ids (`@OWA-API5`, `@NFR-04`,
`@BLG-err-problem`), `@negative`, `@ui` (step 60), `@a11y`, `@manual` (not automated, see COVERAGE.md), `@wip` (not run), `@store_down`, `@stack` (needs the
container or stack access above), `@replica`, `@needs_stack_hook`, `@no_onboarding`, `@first_onboarding`,
`@decisions`.

## Load test

`./run.sh load` uses the stack's own DOME stub (no fakes): 9 search users paced at about 23 searches per
second and 1 user that runs the other operations. `reports/load.json` holds p50, p95, p99, error rate and
rate per operation, and `targets_met`.

## Layout

`features/specified/` the specified scenarios, steps unchanged, tags added above
(`tools/tag_specified.py`). `features/decisions_*.feature`, `features/store_down.feature` own scenarios.
`features/steps/`, `lib/` step library. No regression register was in the input, so there is no
regression feature.
