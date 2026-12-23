# Suite review

## 1. In short

- **Scenarios reviewed:** 322 runnable (outline examples counted). The 61 `@wip` scenarios are outside the build scope and were not reviewed in detail.
- **Checks made:** I read the feature files, step code, fakes and load test. A dry run showed no undefined steps. I ran nothing against a build.
- **Regressions:** the input has no `regressions` folder, so no REG ids are required.
- **Findings by severity:** 3 blocker, 13 major, 11 minor (27 in total).
- **Findings by kind:** gap 13, under-assertion 5, fragile 4, over-assertion 2, proof that cannot work 2, traceability 1, misreading 0.

## 2. Findings

Paths are relative to `tests/work/`.

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What it should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | fragile (broken setup) | `features/specified/DOME-15.feature:272` "DOME-15 AC29" | DOME-15/AC29 | The Given "svc-1 has state WITHDRAWN" calls `make_record` (`lib/flows.py:249-255`). That always runs `ensure_state(CONNECTED)`. It onboards again after "the data space was deactivated", then publishes and withdraws. The POST then gets 202, not 409 `notOnboarded`. Every correct build fails. | The record is already WITHDRAWN after the deactivation. Only verify it, and leave the onboarding DEACTIVATED. |
| SR-02 | blocker | over-assertion | `features/specified/DOME-16.feature:61` "DOME-16 AC7" | D21, D23, DOME-16/AC7 | It requires `invalidState` for a PUT while DEACTIVATING. D21 says PUT answers `notOnboarded` unless CONNECTED. The record may also still be PUBLISHED, because the Bridge may withdraw the other record first. A build that follows D21 fails. `COVERAGE.md` notes the conflict but keeps the assertion. | Until the owner answers (question 1): assert 409 with `invalidState` or `notOnboarded`, and no patch or create at DOME. |
| SR-03 | blocker | under-assertion | `features/decisions_offerings.feature:41` "a PUT with the same version is aligned" | D39 | It checks only 202, ALIGNING and then PUBLISHED. A build that skips the DOME write for an unchanged version passes. No other scenario catches this. | DOME received one patch on the same offering id. The offering has name "Changed" and description "Changed text". |
| SR-04 | major | fragile | `features/decisions_offerings.feature:75` "a secret without the needed key"; `features/steps/own.py:228-238` | D4 | The secret without `accessToken` is never restored before the cleanup deactivates. A build that reads the secret during deactivation (for the lookup of the FAILED record) stays CONNECTED on `notoken`. Later scenarios that need another environment or state then fail in setup. | Add a cleanup that writes the full secret again and runs before `to_startable`. |
| SR-05 | major | under-assertion | `features/specified/DOME-15.feature:146` "DOME-15 AC16" | D16 | It never checks the final state. A build that records FAILED, or patches the found offering, passes. AC20 checks the state but not "no further write". | State PUBLISHED, `domeOfferingId` of the found offering, an href, and no change call after the lookup. |
| SR-06 | major | proof that cannot work | `features/specified/DOME-4.feature:10` "DOME-4 AC1" | DOME-4/AC1, E4 | `production` maps to `notoken` on the same stub. "Base URL of production" is proven by a path prefix only. If both base URLs have the same path (or none), a build that ignores the change passes. | Require base URLs that differ. Check that a later search result href starts with the new environment's base URL (D10). |
| SR-07 | major | gap | `features/decisions_api.feature:87`, `DOME-2.feature:114` "DOME-2 AC13" | D42, D25 | "Nothing stored, no call, no work item" is proven only for one DELETE. The other changing operations are checked for status and type only. No behave request omits Accept or sends `*/*` (`lib/api.py` always sends `application/json`). The failure audit entry of a 406 is not checked. | Publish and deactivate with `Accept: image/png` in a state where they would succeed: no record, no state change, no DOME call, one failure audit entry. Add requests with no Accept and with `*/*`. |
| SR-08 | major | gap | none (only AC5 and AC21, both CONNECTED) | D23 | "The idempotent 200 comes before the onboarding state check" is never tested. A build that answers `notOnboarded` passes. | While DEACTIVATING, POST an existing record with the same version: 200 with the record. |
| SR-09 | major | gap | none | D21, D23 | DELETE while the onboarding is DEACTIVATING is never sent. A build that refuses it passes. | DELETE during DEACTIVATING: 202 WITHDRAWING on a PUBLISHED or FAILED record. Allow 409 `invalidState` only if the record already reads WITHDRAWING. Never `notOnboarded`. |
| SR-10 | major | gap | `features/specified/DOME-12.feature:63` "DOME-12 AC7" | D5 | "A replaced secret is not deleted" is not checked. A build that deletes the old secret passes. | After the replacement, `dome-credentials` still exists in OpenBao. |
| SR-11 | major | gap | `features/decisions_limits.feature:5` | D27, D40 | Limits are tested only above the value. Only size 100 and page times size 10000 are tested as accepted. A build with stricter limits passes (for example 10 filters, or a 100 character email). | Accepted cases at the limit: 20 filters, value of 500, 20 documentRefs, 100 properties, version of 50, website of 2000 and so on. Also a refused over-limit PUT on an offering. |
| SR-12 | major | gap | `features/decisions_security.feature:34, 55, 72` | D28, D5 | Only refused values are tested. Test ids use letters, digits and hyphens only. A build that refuses `.`, `_` or `~`, or a 63 character secret name, passes. The path case also does not check `invalidParams`. | Publish and read an aiServiceId with `. _ ~`. Accept a 63 character secret name. Check `invalidParams` names `aiServiceId` for the path case. |
| SR-13 | major | gap | `features/specified/DOME-15.feature:29` (negative only) | D14 | "A field with no TMF620 property is sent as a top-level property" is never tested. A build that drops `provider` passes. | With `provider` required, publish with it: the DOME offering has `provider` = "Acme". |
| SR-14 | major | gap | none | D10 | No scenario checks `properties` of a search result: only search schema fields, as strings. | Given DOME items with schema fields and extra fields, check the exact `properties` object. |
| SR-15 | major | proof that cannot work | `DOME-3.feature:43` "AC5", `DOME-6.feature:181` "AC21" | E8, DOME-3/AC5, DOME-6/AC21 | Both depend on `stack.sh quick-search a,b`, a name no decision fixes. Without it they are skipped, but `COVERAGE.md` counts them as covered. A script that exits 0 on an unknown command makes them fail. | Fix the command in E8, or restart the Bridge in a way the decisions define. Report a skip as not verified. |
| SR-16 | major | fragile | `load/locustfile.py:140-146` | Q1 | The manager deletes the discovery configuration while nine users search. Searches in that window get 409 and count as errors against the 1 percent limit. A slower, correct re-enable can fail Q1. Some other operations also have only two samples, so their p95 is the maximum. | Do not remove discovery during the search load (or measure it apart). Set a minimum sample count, or a warm-up, for the p95 verdict. |
| SR-17 | minor | over-assertion | `DOME-15.feature:252` AC27, AC28; same for DOME-16 AC11, AC12 and DOME-17 AC12, AC13 (`then.py`, "names the credentials") | D10, D26 | `failureReason` must contain the word "credential". No decision fixes the wording. A text such as "401 invalid_client at the token endpoint" may fail. | Accept the words the owner fixes (question 5). |
| SR-18 | minor | under-assertion | all "later, within N seconds" steps; `lib/config.py:46` | D22, E4 | 30 seconds of slack is added (up to 103 s against 43 s). Retry delays of 2, 4, 8 are never checked. The deactivation bound is fixed at three offerings, whatever the store holds. | Smaller slack. Check the spacing of the create attempts in the DOME journal. Scale the bound with the live offerings. |
| SR-19 | minor | under-assertion | `DOME-14.feature:104` "DOME-14 AC10" | D26 | Any log line with the secret name passes, including the connect log from just before. | A line after the deactivation that says removal by hand is needed. |
| SR-20 | minor | gap | `features/store_down.feature` | D26 | OpenBao unreachable (500, also in putPublicationConnection) is not tested, and `COVERAGE.md` gives no reason. | Stop OpenBao, expect 500 `internalError`, restart it. |
| SR-21 | minor | gap | `features/decisions_api.feature:105` | D24 | A new request clearing `deactivationFailure` and `publicationSchemaVersion` is not checked. Nor is `secretRemovalRequired` staying true until a new connection. | Add both after a deactivation. |
| SR-22 | minor | gap | `features/decisions_offerings.feature:29` | D15, D10 | The check "patch never changes the external reference" loops over no calls. "Latest lastUpdate wins" and removal of control characters are not tested. | Check the reference after a patch. Add two found offerings, and a reason with control characters. |
| SR-23 | minor | gap | `decisions_offerings.feature:92, 103` | D17, D41 | "No retry" on a patch 404 is not checked. Nor is audit result success for a retire 404, or a 404 on the retire of a looked-up offering. | Attempts 1 and one change call. Add the two 404 cases. |
| SR-24 | minor | gap | none | D23, D21, D9 | Not tested: 404 before 428; DELETE on a WITHDRAWING record (409); 4xx, 408 and 429 not counting for the circuit. | One scenario for each. |
| SR-25 | minor | fragile | `decisions_api.feature:135` (patch equal to current), DOME-13 "profile unchanged" steps | D29 | `ensure_state` reuses a CONNECTED onboarding whatever its profile is. After an earlier confirmed change or a load run, "Energy Data Space" is no longer current. | Start these with a fresh onboarding, or read the current displayName. |
| SR-26 | minor | traceability | `DOME-15.feature:125`; `DOME-6.feature:35`; `decisions_api.feature:94`; `decisions_search.feature:32`; `decisions_offerings.feature:5` | D11, D31, D24, D39 | AC14 is tagged D11, which covers search only. AC4 is tagged D31 but checks no trace. "Starts again at version 1" is tagged AC_DOME-5_AC1 but checks no removal answer. The retired search is tagged D39 but checks nothing of it. The "absent, null or empty" scenario has no absent field. | Correct the tags, and omit one field in the last one. |
| SR-27 | minor | under-assertion | `DOME-2.feature` AC8, AC9, AC10 | D25 | `target` only has to be non-empty on synchronous audit entries. | Check the aiServiceId or resource name. |

## 3. Questions for the decisions

1. **PUT or POST while DEACTIVATING (D21, D23, DOME-16/AC7):** is the type `notOnboarded` or `invalidState`? Which wins when the record is also in work?
2. **Time bounds (D22):** the formula leaves out the 5 second call timeouts. Four timed-out creates plus lookups can exceed 43 s on a correct build. Should the bound include them?
3. **Quick-search restart (E8):** what is the stack command and its arguments?
4. **Two environments on one stub (E4):** must `sandbox` and `notoken` have different base URLs?
5. **Failure reason for credentials (D10, D26):** what must `failureReason` say when the token endpoint refuses, or when the secret cannot be read?
6. **Unchanged profile patch (D29, D23):** where does this 400 sit in the order of checks? Before or after 404, 428, 412 and 409?
7. **Audit target (D25):** what is the exact `target` for each operation that has no aiServiceId?

## Answers of the test writer (45b)

SR-01: fixed. A record that is already WITHDRAWN is only verified, so the onboarding stays DEACTIVATED.
SR-02: fixed. DOME-16 AC7 accepts `invalidState` or `notOnboarded` (D21) and still requires no create or patch at DOME. The change is in the step definition only.
SR-03: fixed. The scenario now requires one patch on the same offering id, the changed name and description, and no create or retire.
SR-04: fixed. A cleanup writes the full secret back before the deactivation runs.
SR-05: fixed. DOME-15 AC16 checks PUBLISHED, the found `domeOfferingId`, an href and no further write (D16).
SR-06: fixed, except for requiring different base URLs. The result href must now start with the new environment's base URL (D10). If both environments declare the same URL, the scenario is skipped as not verified, because E4 does not require them to differ.
SR-07: fixed. Publish and deactivate with `Accept: image/png` are checked for no effect and one failure audit entry, and requests with no Accept and with `*/*` are added.
SR-08: fixed. A repeated publish while DEACTIVATING must answer 200.
SR-09: fixed. DELETE while DEACTIVATING is checked on a PUBLISHED record and on a FAILED one.
SR-10: fixed. The replaced secret must still exist.
SR-11: fixed. At-limit requests must be accepted, and an over-limit PUT must be refused. The "contactEmail of 255" case was really 256 characters, now corrected.
SR-12: fixed. An id with `. _ ~` and a 63-character secret name are accepted, and the path case checks `invalidParams`.
SR-13: fixed. A required `provider` must arrive as a top-level property.
SR-14: fixed. The exact `properties` object is checked, assuming `category` appears as the category name.
SR-15: fixed as far as the decisions allow. E8 names no command, so both scenarios are skipped as not verified if the command fails or does not restart the Bridge. `COVERAGE.md` no longer counts them.
SR-16: fixed. Discovery delete and create are timed before the search load, and a p95 is judged only with at least 20 samples; the others are listed as not judged.
SR-17: fixed. The failure reason may use any of several credential-related words.
SR-18: fixed. The slack is now 20 s, which covers four 5 s attempt time-outs that D22 leaves out. Retry spacing is checked, and the deactivation bound grows with the number of live offerings.
SR-19: fixed. The log line must mention the secret and removal by hand.
SR-20: fixed. OpenBao is paused and `putPublicationConnection` must answer 500 `internalError`.
SR-21: fixed.
SR-22: fixed. The external reference is checked after a patch, the latest `lastUpdate` must win, and control characters must be removed.
SR-23: fixed.
SR-24: fixed.
SR-25: fixed. A CONNECTED onboarding is reused only if its profile is still the standard one.
SR-26: fixed.
SR-27: fixed for offering operations, where `target` must name the aiServiceId. For the other operations the stricter check is rejected, because D25 says "the resource name" without fixing the string, so it only has to be non-empty.

**Dry run:** `behave --dry-run` exits 0 with no undefined or ambiguous steps: 423 scenarios and 1990 steps untested, 1 feature passed, 28 untested, 0 failed. The contract check on the fakes also passes, and `COVERAGE.md` is regenerated: 219 of 222 criteria.

The new and changed scenarios have not run against a Bridge, so only their parsing and step matching are verified.
