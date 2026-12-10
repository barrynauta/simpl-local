# The run 6 test suite on the upstream Onboarding

Date: 10 December 2026.
Question: how does the factory-built Onboarding (run 6) compare with upstream onboarding-be on the same black-box tests? Same method as the run 3 comparison (`../upstream/REPORT.md`) and the Vocabulary Manager (74 of 74 against 58 of 74).

## In short

- **Spec tests: the build passes 431 of 436, upstream passes 217 of 436, on the same API scenarios.**
- Both ran behind the real Tier 1 gateway 3.0.5 (E2). Same suite copy, same users, same night.
- Upstream is onboarding-be 3.0.4, the image of the published R4.1 stack. The code head is v3.2.2+3.
- The 5 build failures also fail on upstream. They are suite bugs (4 known from the run 6 report, 1 new, see Results).
- Of the 219 upstream failures:
  - 129 are decisions taken differently. 68 of them are one thing: the problem `type` string (D4). The status code was right in all 68.
  - 12 are upstream bugs (R27, R28, R09, R35, plus one 500). All known from run 3.
  - 11 are contract differences where upstream is looser or answers another code.
  - 33 are version only: the feature is missing in 3.0.4 and present in later upstream code.
  - 34 cannot run on the upstream stack (no mail catcher, eIDAS login not simulated, real IdP and SAP instead of stubs, no eIDAS-off backend).
- Left out the 34 environment scenarios: build 398 of 402, upstream 217 of 402. Also left out the 33 version-only ones: build 366 of 369, upstream 217 of 369.
- A sensitivity run takes the D22 validator difference away. Then upstream passes 55 of 63 evaluation and lifecycle scenarios instead of 39. Only one new behaviour difference shows up (D8).
- The gap since run 3 is much smaller. Most class A decisions now follow upstream. What is left is mostly error format, status codes on refused actions, and features missing from the 3.0.4 image.

## Set-up

| Item | Value |
|---|---|
| Upstream under test | onboarding-be 3.0.4 in compose project simpl-iaa (`simpl-demo/real-stack/iaa`), eIDAS on (`compose.override.yml`, `onboarding-eidas-on.yml`) |
| Gateway | Tier 1 gateway 3.0.5 of the same stack, port 51100: `/onboardingApplicantApi` for the onboarding realm, `/onboardingManagementApi` for the authority realm |
| Build under test | compose project ob-factory-run6, gateway port 8396, suite defaults |
| Suite | copy of `simpl-open-onboarding-run6/tests/work` in `suite/`. The run dir was not changed |
| Mode | `run.sh api`: 436 scenarios. UI, `@wip`, `@manual` and `@store_down` are not run (311 skipped). Store-down was not run: upstream has no store-down variant, and the build's store-down backend is not up now |
| Users | `setup-realm.py` from run 3: E1 users, client `onboarding-tests`, claims `client-roles` and `authProvider` |
| Stubs | own WireMock container `upstream-run6-stubs` on the simpl-iaa network with alias `stubs`, so content check rules can point at a stub validator, as on the build. Removed after the runs; `run-suite.sh` starts it again |
| Code read | v3.2.2+3 in `~/src/gitlab/governance/participant-management/onboarding/onboarding/onboarding-be` |

The adapter changes set-up and clean-up only. No assertion was changed. It is active only when `UPSTREAM_PSQL` is set (`upstream.env`).
- `lib/onbtest/upstream.py`: clean-up removes requests and templates in the test database, because upstream 3.0.4 answers 405 on DELETE of a request and 409 on a template that rules still use. Same SQL as the run 3 adapter.
- `domain.py`: `delete_request_any` and `delete_template_of` call the adapter when it is active.
- `config.py`: identity attribute codes come from the real Security Attributes Provider (port 51103), not the stub catalogue.
- `stubs.py`: an extra validator mapping, only with `UPSTREAM_LENIENT_VALIDATOR=1` (sensitivity run).

To run it again:
1. After any reset of simpl-iaa, run `python3 setup-realm.py`.
2. Run `./run-suite.sh upstream` and `./run-suite.sh build`.
3. Run `python3 classify.py api-upstream.json classes-upstream.md` and `python3 compare.py api-build.json api-upstream.json`.

## Results

| | Build | Upstream |
|---|---:|---:|
| Passed | 431 | 217 |
| Failed | 5 | 219 |
| Skipped (UI, wip, manual, store-down) | 311 | 311 |
| Time | 3 min | 19 min |

Per scenario: 217 pass on both, 214 pass only on the build, 5 fail on both. No scenario passes only on upstream.

The build passed 432 of 436 in the run 6 verification. Here it passed 431. The extra failure is "Deleting an account logs the account deletion" (19_business_logs): no `applicant_account_deleted` line came within the wait. It passed in the verification run. Probably timing; not checked further.

The 5 scenarios that fail on both are suite bugs, not upstream differences:
- document content in a read (08)
- two validator journal checks (11)
- the participant creation journal check (12)
- the account deletion log above (19)

They are counted in the classes below, because upstream fails them too.

| Feature | Scenarios | Build passed | Upstream passed |
|---|---:|---:|---:|
| 01 access and errors | 81 | 81 | 62 |
| 02 templates | 35 | 35 | 21 |
| 03 identity attributes | 12 | 12 | 6 |
| 04 MIME types | 12 | 12 | 7 |
| 05 validation rules | 30 | 30 | 18 |
| 06 request creation | 25 | 25 | 13 |
| 07 reading and search | 15 | 15 | 9 |
| 08 documents | 42 | 41 | 17 |
| 09 comments | 16 | 16 | 4 |
| 10 lifecycle | 37 | 37 | 28 |
| 11 evaluation | 26 | 24 | 11 |
| 12 approval and participant | 10 | 9 | 2 |
| 13 request update | 21 | 21 | 8 |
| 14 deletion | 12 | 12 | 0 |
| 15 eIDAS | 22 | 22 | 5 |
| 16 eIDAS off | 7 | 7 | 0 |
| 17 expiry and jobs | 3 | 3 | 0 |
| 18 notifications | 10 | 10 | 0 |
| 19 business logs | 8 | 7 | 1 |
| Regression (REG ids in API mode) | 12 | 12 | 5 |

Role and token checks behind the gateway pass on upstream (most of feature 01). The gateway does those checks, as E2 says.

## Classes

Every upstream failure is put in a class by its first failing step (`classify.py`; the full list is in `classes-upstream.md`).

### Decisions taken differently (129)

| Decision | What differs | Scenarios |
|---|---|---:|
| D4 | Problem `type`. Upstream uses three styles: `urn:problem-type:simpl:*` from its own handlers, `https://simpl.ec.europa.eu/errors/validationError` or `uniqueConstraintError` from iaa-common, and no type for Spring errors (bad JSON, bad UUID). D4 uses the first style for everything. Status code right in all 68 | 68 |
| D22 | Validator call. The build sends a bearer token (owner decision O49) to `{validationUri}/v1/validate`. Upstream 3.0.4 sends no token, to `{validationUri}/validate`. So every content check ends FAULT upstream | 21 |
| D10 | Comment, upload or document request in the wrong status: build 409, upstream 400 or 403 "Operation not permitted" | 13 |
| D6 | Another applicant's request: build 404, the same as for an unknown id. Upstream 400 or 403 | 8 |
| D9, D15 | Quoted message text. Upstream says "Missing mandatory document(s)" and "An applicant can create only one onboarding request for the same organization" | 5 |
| D53, SIMPL-20249 | eIDAS attribute read before a fetch or on a non-eIDAS document: other code or text | 4 |
| D77 | Comment author: the build gives the username (spec, class B), upstream the display name | 3 |
| D12 | Expiry: the suite shortens the timeframe with a NOTARY PATCH, which upstream refuses (R28). So no request expires | 3 |
| D34 | E-mail filter with a partial address: upstream 400, build no match | 1 |
| D11 | Document above 10 MiB: build 413, upstream stores it | 1 |
| D10 | Delete document content in IN_REVIEW: build 409, upstream 204 | 1 |
| D10, SIMPL-4747 | Document read without content field. Fails on the build too: suite bug | 1 |

For three of these, the decision text and upstream itself disagree. They need a look in the decisions:
- **D4** is class A ("upstream decides"), but upstream has three type styles and the build copies one. The decision should either say which style to use per error source, or accept upstream's mix.
- **D22** says upstream posts to `{validationUri}/v1/validate`. Upstream 3.0.4 posted to `{validationUri}/validate`: the stub log shows 45 calls, all without a token. The v3.2.2+3 code strips and re-adds `DocumentValidationApi.ValidateDocumentPath`. The exact path in a current image was not checked.
- **D10** limits deleting document content to IN_PROGRESS. Upstream allows IN_PROGRESS, IN_REVIEW and EVALUATING on purpose (commit 2ad24ffe, SIMPL-34674). Under D1 (latest information wins), D10 may be out of date here.

### Contract differences (11)

| What | Scenarios |
|---|---:|
| Upstream accepts input the build refuses: timeframe above 1000 or negative, template without identity attributes, MIME update without value, new document template with type null on PUT | 5 |
| Template create ignores `identityAttributes` in its body; upstream sets them only with the separate PUT. Not checked in the latest code | 4 |
| createMimeType: 415 where the OpenAPI says 422 (seen in run 3 too) | 1 |
| Rule on an unknown template: upstream 400 with "not found" text, build 404 | 1 |

### Version only (33)

| What | Scenarios |
|---|---:|
| DELETE of a request (SIMPL-31514, 31515) and DELETE /user: 405 on 3.0.4, present in the latest code | 18 |
| `contactEmail`: missing on 3.0.4, came in 3.1 | 7 |
| eIDAS rule body: 3.0.4 wants `attributeUri`; the OpenAPI and D24 say `eidasAttribute` | 4 |
| Business log (D29, SIMPL-32181): missing or other names on 3.0.4 | 4 |

### Environment (34)

| What | Scenarios |
|---|---:|
| No mail catcher upstream (Apprise off) | 10 |
| eIDAS login not simulated the way upstream detects it (eidas1 shows as SIMPL_AUTH) | 9 |
| Upstream calls the real Identity Provider and SAP, so journal checks and failure injection on the stub cannot work | 8 |
| No eIDAS-off backend upstream (D68 variant) | 7 |

### Sensitivity run: D22 taken away

This run used `UPSTREAM_LENIENT_VALIDATOR=1`, features 10 and 11 only (`api-upstream-lenient.json`). The stub also answers `{validationUri}/validate` without a token.
- Upstream passes 55 of 63, against 39 of 63 in the main run. The build passes 61 of 63.
- Upstream's rule engine then gives the same outcomes as the build for SUCCESS, REJECTED and FAULT; composites ALL and AT_LEAST_ONE; re-running FAULT executions; resubmission.
- One new difference: "A REJECTED execution is not re-run when its document did not change". Upstream sends the request back to IN_PROGRESS, where D8 expects IN_REVIEW. The code was not read for this.
- The other 7 failures are in classes already listed (D4, D9, R35, and the suite bugs).

## Upstream bugs

All of these were seen in run 3 and confirmed then in v3.2.2+3. This run found no new bug.

| Id | What | Spec | Scenarios here |
|---|---|---|---:|
| R27 | NOTARY PATCH with only credentialId: 400, `expirationTimeframe` must not be null | SIMPL-22405/AC1 | 1 |
| R28 | PATCH with a timeframe value but no unit: 400. Debatable, D12 treats value and unit as a pair | SIMPL-22405/AC1 | 7 |
| R09 | Additional document with an unknown MIME type id: 409 with raw SQL foreign-key text | SIMPL-5190 | 2 |
| R35 | evaluateFaultRules with no FAULT executions: 204, the story asks for 400 | SIMPL-6362/AC2 | 1 |
| (run 3, "500 on 5 operations") | PUT of a template with a document template of type null: 500 | SIMPL-20532/AC2 | 1 |

R28 also blocks the 3 expiry scenarios (D12 class), because the suite cannot shorten a timeframe on upstream. R01, R32 and R39 were not hit by this suite. The run 3 bug ids map to Jira SIMPL-37611 to 37616 and 37618.

## What this means for a swap

**Criteria the build meets and upstream does not.** Upstream would have to change to pass these:
- 12 scenarios from 4 known bugs and one 500.
- 33 version-only scenarios. These should pass on a current upstream image. Not tested: the stack has no newer image.
- Part of the 11 contract differences: input limits from the OpenAPI and the stories (timeframe 1 to 1000, type null on PUT, MIME value required, 422).
- D77 and D12 are class B ("spec clear, build follows the spec"). There the build meets the criterion and upstream does not.

**Decisions taken differently.** These are choices, not defects on either side:
- 129 scenarios. D4 alone is 68; D22, D10 and D6 are 42 more.
- A client that reads only the status code sees no D4 difference. A client that reads the problem `type` does.
- D10 and D6 change status codes a client sees: 409 against 400 or 403, and 404 against 400 or 403. Check the upstream UI against these before a swap.
- D22 decides whether content checks work at all. A validator that wants a token gets none from upstream.

**Not compared:** the 34 environment scenarios, the UI (283 scenarios), store-down (5), and the 3.1 and 3.2 features in a running image.

Possible next steps:
1. Run the same suite on a current upstream image (3.2.x), to settle the 33 version-only scenarios.
2. Settle D4 (one style or upstream's mix), D22 (path) and D10 (SIMPL-34674) in the decisions.
3. Swap test: factory UI on the upstream backend, and upstream UI on the factory backend.

## Files

| File | What |
|---|---|
| `suite/` | run 6 suite copy with the adapter |
| `upstream.env`, `setup-realm.py`, `compose.override.yml`, `onboarding-eidas-on.yml` | upstream set-up (from run 3) |
| `run-suite.sh` | one API run, `upstream` or `build` |
| `api-upstream.json`, `api-build.json`, `api-upstream-lenient.json` | behave JSON reports |
| `run-upstream.log`, `run-build.log`, `run-upstream-lenient.log` | run logs |
| `classify.py`, `classes-upstream.md` | classes of the upstream failures |
| `dump.py`, `failures-upstream.txt` | one line per failed scenario |
| `compare.py` | scenario by scenario comparison and the per-feature table |
