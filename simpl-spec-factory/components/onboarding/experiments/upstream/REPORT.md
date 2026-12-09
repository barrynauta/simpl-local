# Step 1: the run 3 test suite on the upstream Onboarding

Date: 8 December 2026 (runs), report written 9 December 2026.
Question: where does the factory-built Onboarding (run 3) behave differently from the upstream Onboarding? This is step 1 of the path the Vocabulary Manager took (suite on upstream, swap test, migration, review by people, release side by side).

## In short

- The run 3 test suite (1,080 scenarios) ran unchanged against upstream onboarding-be 3.0.4, once behind the real Tier 1 gateway and once directly on the backend.
- Behind the gateway: 120 passed, 622 failed, 69 error, 269 skipped. This is not a quality score for upstream: the suite encodes the run 3 decisions, and most of them were made before we checked upstream.
- 395 of the 691 failed or error scenarios come from one decision, the error body format (D4). Another 139 come from other decisions or from contract differences. 80 cannot run in the upstream stack (no stubs, no mail, eIDAS login not simulated).
- 77 scenarios were read one by one (`other-77.md`): 40 root causes. 7 are upstream bugs, confirmed in the latest upstream code (v3.2.2+3); 1 of the 7 is debatable.
- The direct run shows that the upstream backend checks no token and no role: 135 role checks and 38 missing-token checks pass straight through. The Tier 1 gateway does those checks. Decision E2 (journal O45) follows this: run 4 tests run with the real gateway in front.
- The decisions review of 8 December (journal O36 to O45) was done with these results. Run 4, built with the settled decisions, should remove most of the decided differences. Then the suite runs on upstream again.

## Set-up

| Item | Value |
|---|---|
| Upstream under test | onboarding-be image 3.0.4, published R4.1 stack in Docker Compose |
| Code read | tag v3.0.4 (extracted) and v3.2.2+3 (repo head) where it matters |
| Suite | run 3 suite (`suite/`), with a set-up adapter and a realm script for the upstream stack |
| Gateway run | Tier 1 gateway in front (`api-gateway.json`, `final-gateway.out`, `classes-gateway.md`) |
| Direct run | backend port 51101, no gateway (`api-direct.json`, `final-direct.out`, `classes-direct.md`) |
| Users | applicant1 (onboarding realm, APPLICANT), notary1 (authority realm, NOTARY); tokens carry the upstream claims (client-roles, authProvider) |
| Scripts | `reset-and-run.sh`, `classify.py`, `failures.py` |

## Results

| | Gateway run | Direct run |
|---|---:|---:|
| Passed | 120 | 119 |
| Failed | 622 | 623 |
| Error | 69 | 69 |
| Skipped | 269 | 269 |
| Time | 9 min 47 s | 9 min 9 s |

Failed and error scenarios of the gateway run, by class:

| Class | Scenarios |
|---|---:|
| Decided: problem body format (D4) | 395 |
| Decided: refused in this state, other status code | 39 |
| Decided or diff: upstream accepts input the build refuses | 34 |
| Diff: operation declared in the OpenAPI but missing upstream (405) | 30 |
| Diff: create body, upstream needs an id (D14) | 14 |
| Diff: gateway role list differs from the build (403 where the build allows) | 7 |
| Diff: upstream answers 500 | 5 |
| Decided: operations endpoints at other paths | 4 |
| Decided: status labels (D28) | 3 |
| Diff: role or token check passes the backend | 3 |
| Environment: needs a stub or mail catcher | 46 |
| Environment: eIDAS login not simulated the way upstream detects it | 15 |
| Environment: mail not delivered (Apprise off) | 12 |
| Environment: expiry cannot be shortened upstream | 7 |
| Other: read one by one (`other-77.md`) | 77 |

The 405s on DELETE of a request and DELETE of a user are version only: those operations came with SIMPL-31515, after 3.0.4, and are in the latest code.

## The 77 read one by one

| Class | Scenarios | Root causes |
|---|---:|---:|
| Upstream bug | 11 | 7 |
| Build decision differs | 41 | 20 |
| Dropped decision (test still encodes it) | 5 | 5 |
| Test or environment | 19 | 7 |
| Unclear | 1 | 1 |

The 20 "build decision differs" root causes were the input for the decisions review: most of those decisions now follow upstream (A class in `decisions/review-against-upstream.md`).

## Upstream bugs (7, confirmed in v3.2.2+3)

| Id | What | Spec |
|---|---|---|
| R01 | GET /info/version: build block lacks artifact and group, both required in the OpenAPI. Minor | applicationinfo-v1.yaml |
| R09 | Additional document with an unknown mimeType id: 409 with the raw SQL foreign-key text | SIMPL-5190/AC8 (404) |
| R27 | NOTARY PATCH with only credentialId: 400, because an empty Optional timeframe fails @NotNull | SIMPL-22405/AC1 |
| R28 | PATCH with a timeframe value but no unit: 400. Debatable: D12 treats value and unit as a pair | SIMPL-22405/AC1 |
| R32 | DELETE a template that has validation rules: 409 with SQL text, instead of deleting rules with it | SIMPL-5114/AC3 |
| R35 | evaluateFaultRules with no FAULT executions: 204, the story asks 400 with a message | SIMPL-6362/AC2 |
| R39 | Presence rule update with an unknown document template id: 409 with SQL text | SIMPL-10510/AC4 |

Seen only on the 3.0.4 stack, not yet checked on the latest code: 500 on 5 operations, a MIME value that differs only in case is accepted, createMimeType answers 415 where the OpenAPI says 422, an empty create body in the published OpenAPI, and the "rich text allowed" label on a plain text field.

These go to Jira as upstream bugs (Barry). The factory build follows the stories here, not the bug.

## Limits

- The image is 3.0.4, the code head is v3.2.2+3. Features from 3.1 and 3.2 (business log, contactEmail, applicant and notary delete) are missing from the image, so some failures are version only (R03, R24, the 405s).
- 80 scenarios need stubs, a mail catcher or an eIDAS login that the upstream stack does not have. They say nothing about either side.
- 269 skipped scenarios (UI, load, fuzz parts not wired to upstream) are not compared.
- Only the backend was compared. The UIs were not swapped and no data was migrated: steps 2 and 3.

## Next

1. Run 4 with the settled decisions (O44, O45) and the regenerated contract differences (D36, D65).
2. The suite of run 4 on upstream again: the decided differences should be gone, what is left is real.
3. Swap test: factory UI on the upstream backend and the upstream UI on the factory backend.
4. Migration of a real data set.
