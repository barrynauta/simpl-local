# Schema Manager run 2 against upstream (11 Dec 2026)

The same three checks as for Onboarding run 6: the build's own suite on upstream, an API walk on both, and upstream's UI on the build. Upstream is the published R4.1 backend, schema-manager-be 1.0.2 (as in the full stack: no notifications, no semantic validation). The build is run 2 (`sm-factory-run2`). Nothing in either was changed.

## 1. Run 2's API suite on upstream

`run-suite.sh`, 328 API scenarios (55 skipped by tag in both), tokens from the build's Keycloak (upstream only decodes them).

| Target | Fixtures | Passed | Failed | Skipped |
|---|---|---|---|---|
| Build run 2 | bridge files | 272 | 1 | 55 |
| Upstream 1.0.2 | bridge files | 66 | 207 | 55 |
| Upstream 1.0.2 | the suite's own files | 15 | 258 | 55 |

The bridge files are upstream's own sample schemas plus the two default properties (`../swap/make_bridge.sh`); both sides accept them. With the suite's own files upstream rejects almost every upload: it reads the resource type from a Gaia-X shape name that no spec mentions (known since 28 Oct, `../../findings.md` step 2).

Why upstream fails, with the bridge files (`results/upstream-failure-buckets.txt`, first failing step per scenario):

| Cause | Scenarios | Kind |
|---|---|---|
| Problem type names: upstream `belgif:` and `iana:`, the build `simpl:` (D63) | 84 | our decision |
| Another status code, where a decision or our reading of a story differs (page size limit, 406 vs 400, 404 vs 400, ...) | 58 | decision or spec reading |
| `schemaType` and federated search schemas: the enhancement stories are newer than 1.0.2 | 33 | upstream version |
| Webhook events and Provider e-mails: notifications are off in this setup | 17 | environment |
| Returned Turtle not the same as the upload | 5 | to check |
| `Vary: Accept` missing | 4 | rule |
| New version of a revoked schema: status not as D16 | 2 | decision |
| Server error 500 on a body that is not multipart (expected 415) | 2 | upstream bug |
| Other | 2 | |

So, as for Onboarding: most differences are decisions we made where the specs leave room, plus a newer spec than upstream implements. Two are real upstream bugs (500 instead of 415).

## 2. API walk (`../swap/api_walk.py`, results in `../swap/results-run2/`)

41 calls, every in-scope operation, the same order on both: **34 of 41 give the same status** (run 1: 33 of 41). The 7 others:

- 3 role checks (create without a token, create as viewer, revoke as viewer): upstream checks no roles itself, the gateway does.
- PATCH back to PUBLISHED: upstream 200, the build 400 (run 2 follows the OpenAPI, which does not allow it); the next call differs as a consequence.
- 2 webhook answers (unknown event, malformed id): D41.

## 3. Upstream UI on the build (`../swap/exp2-run2/`, walk in `../swap/results-run2/exp2-walk.txt`)

The upstream UI (local image from upstream source, Keycloak guard off) with its `/v1` calls sent to build run 2: list, create, details, new version (with the backend's warnings shown), download and revoke all work, with the same calls and statuses as on upstream. New since run 1: the "Latest version" column is filled, because run 2 returns `latestVersion` too. The "Creator" column stays empty on every backend (no backend or OpenAPI has that field).

## Conclusion

Upstream's UI works on the build. On the API the two agree on 34 of 41 calls; the rest are role checks that upstream leaves to the gateway and written decisions. On the build's own suite upstream passes 66 of 273 run scenarios, the build 272: almost all of the gap is decisions, a newer spec and the environment, with 2 upstream bugs. Not done: data migration from upstream (Fuseki to Fuseki, same store type, so expected to be simple) and the build's UI on upstream.
