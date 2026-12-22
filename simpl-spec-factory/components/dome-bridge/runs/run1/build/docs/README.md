# DOME Marketplace Bridge: how to run it

You need Docker with Compose, `curl` and Python 3. Nothing else is installed.

```bash
bash stack.sh up      # builds and starts everything; returns when the Bridge is ready
bash smoke.sh         # walks through the main flow
bash stack.sh down    # stops everything and removes the data
```

`up` makes the secrets of the stack once, in `stack/.env`. That file stays out of version control.

## Addresses

| What | Address |
|---|---|
| API | http://localhost:8696/domeBridge/v1 |
| API contract | http://localhost:8696/domeBridge/v1/openapi.yaml |
| Health and metrics | http://localhost:8697/actuator/health, `/actuator/health/readiness`, `/actuator/prometheus` |
| Keycloak, realm `simpl` | http://localhost:8693 |
| DOME stub | http://localhost:8690 |
| Schema Manager stub | http://localhost:8691 |
| OpenBao, token `root` | http://localhost:8692 |
| Second Bridge without a store | http://localhost:8699/domeBridge/v1, only after `store-down-up` |

Users: `fm1` (Federation Manager), `qma1` (Query Mapper Adapter), `publisher1` (GA AI services) and `norole1`. The password is the name with `-pw`. Clients: `dome-tests`, and `dome-tests-short` with tokens of 5 seconds.

```bash
TOKEN=$(curl -s http://localhost:8693/realms/simpl/protocol/openid-connect/token \
  -d grant_type=password -d client_id=dome-tests -d username=fm1 -d password=fm1-pw \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')
curl -H "Authorization: Bearer $TOKEN" http://localhost:8696/domeBridge/v1/domeEnvironments
```

A DOME credential is a secret in OpenBao at `secret/data/dome-bridge/<name>` with the keys `clientId` and `clientSecret`, and `accessToken` for the environment `notoken`. The Bridge may read and delete these secrets, except the ones whose name starts with `protected-`: those it can only read.

## Commands of `stack.sh`

| Command | What it does |
|---|---|
| `up`, `down` | start; stop and remove the data |
| `images` | lists every image of the stack |
| `logs [service]` | the logs of `bridge`, `dome`, `schemas`, `postgres`, `keycloak` or `openbao` |
| `schema-forget` | restarts the Bridge, so that it has no schema in memory and reads them again |
| `quick-search [a,b]` | restarts the Bridge with these quick-search attributes; without a list: the default |
| `environments none`, `environments default` | restarts the Bridge without, or with, the DOME environments |
| `bridge-kill`, `bridge-start` | stops the Bridge without warning; starts it again |
| `store-down-up`, `store-down-down` | a second Bridge whose store cannot be reached |

## Steering the stubs

Both stubs are WireMock with a memory. The usual WireMock admin API works (`/__admin/requests`, `/__admin/mappings`, `/__admin/reset`, which also resets the memory). They add:

| Call | What it does |
|---|---|
| `GET /__admin/stub/state` | what the stub holds |
| `POST /__admin/stub/reset` | back to the seed data, without faults |
| `POST /__admin/stub/seed` | adds a record, or a list of them |
| `POST /__admin/stub/faults` | makes the next calls fail |
| `DELETE /__admin/stub/faults` | removes the faults |

A fault is `{"operation":"create","count":2,"status":503}`. Its fields:

- `operation`: for DOME `search`, `lookup`, `create`, `read`, `patch`, `token` or `any`; for the schemas `read`, `load` or `any`.
- `count`: the number of calls, 1 when left out, a negative number for all calls.
- `status`, `reason`, `message` or `body`: the answer. `delayMs`: wait first. `drop`: cut the connection.
- `doWork`: do the work and then give the fault, as when an answer gets lost. A fault with only `delayMs` also does the work.

The token endpoint of DOME refuses every client whose id or secret contains `wrong`, `bad`, `refuse`, `invalid` or `reject`.

## Measuring

```bash
python3 -I tools/measure.py 120   # response times and throughput (Q1)
bash tools/silent-dome.sh         # a search while DOME is silent (DOME-R25)
bash tools/restore-test.sh        # backup and restore of the store (Q3)
```

More: [architecture](../backend/documents/architecture.md), [API notes](api.md), [quality](../QUALITY.md), [traceability](../TRACEABILITY.md).
