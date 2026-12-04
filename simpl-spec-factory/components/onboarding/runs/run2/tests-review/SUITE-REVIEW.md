# Suite review

## 1. In short

- **Scenarios reviewed:** 364 API scenario definitions (533 runs once outline rows are expanded) and 245 UI placeholder scenarios, 778 in total. `behave --dry-run` is clean: no undefined steps. I also read the step library, the fixtures and the load test.
- **Findings by severity:** 6 blockers, 13 major, 12 minor (31 in total).
- **Findings by kind:**
  - Over-assertion: 7
  - Misreading: 2
  - Under-assertion: 6
  - Proof that cannot work: 2
  - Fragile: 5
  - Traceability: 2
  - Gaps: 7

  SR-31 counts under both over-assertion and gaps, so the kinds add up to 31.
- **Overall:** the harness is solid: one `resolve()` helper, the D4 problem check, cleanup after each scenario, and "nothing stored" checked through lists. The blockers are local. Most are a single wrong expectation that a build following the decisions will fail.

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What the scenario should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | over-assertion | cross_cutting.feature:104 "The application version is served to an authenticated caller" | D26 (GET /info/version keeps its published body), D36 | It checks a top-level field `version`. The applicationinfo OpenAPI body is `{git:{branch,commit}, build:{version,...}}` and has no top-level `version`, so a correct build fails. | Check `build.version` is present (and `git` present). |
| SR-02 | blocker | misreading | request_update.feature:74 "The NOTARY cannot set credentialId" | D18; SIMPL-22405/AC1 | D18 says credentialId is set "by the owner APPLICANT or the NOTARY, accepted only when the request is APPROVED". SIMPL-22405/AC1 lists credentialId among the NOTARY's fields. The scenario expects 400. | The NOTARY sets a valid credentialId on an APPROVED request and gets 200; the GET shows it. Retag to AC_SIMPL-22405_AC1. |
| SR-03 | blocker | misreading | documents.feature:110 "The upload body does not carry a MIME type" | D31, D11, decided UploadDocumentRequest (`mimeType` readOnly) | D31 says readOnly properties are ignored when sent, and `mimeType` is readOnly in the decided upload schema. A correct build answers 200; the scenario expects 400. The COVERAGE reason for SIMPL-5193/AC5 and AC7 rests on this scenario. | Expect 200, and check that the stored MIME type is the slot's template type. Update the COVERAGE reason. |
| SR-04 | blocker | over-assertion | submit_review.feature:168 "A revision of a request that is not IN_REVIEW answers 409" (all 3 rows) | D7, D10, SIMPL-6270/AC2 and AC4 | It checks detail contains "Operation not permitted". D10 fixes that text only for comments, document upload and delete, and the eIDAS fetch. SIMPL-6270/AC2 quotes no message, and AC4 asks for none. | Check status 409 and type invalidState only. |
| SR-05 | blocker | over-assertion / proof that cannot work | documents.feature:241, :253, :261 (additional document) | D10, D11 | Line 251 needs `documents[].description` to equal the description. The `{DOC:...}` lookup and `find_doc` (lines 257, 258, 268) only match `documentTemplate.name`, `documentTemplate.description` or `filename`, never `documents[].description`. A build that puts the description only on the document fails the lookups. A build that puts it only on a document template fails line 251. The decisions fix neither place. | Let `find_doc` also match `doc.description`, and accept the description in either place until the owner decides (see Q2). |
| SR-06 | blocker | over-assertion | documents.feature:298 and :308 (missing mimeType or description) | D4, SIMPL-5190/AC4 and AC5 | It checks that detail contains "mimeType" or "description". The criteria say "a message indicating that the field is required" and quote no text. D4 binds only quoted messages, so a detail such as "mime type is required" fails. | Check status 400 and type invalidInput only. |
| SR-07 | major | proof that cannot work | create_request.feature:80 "A caller with a pending role request cannot create a request" | D14, SIMPL-21602/AC8 | "newuser2 owns no onboarding request" lists newuser2's own requests. newuser2 has no APPLICANT role, so the list answers 403 and `own_requests` returns `[]`: the check always passes. It also checks only the status, not type accessDenied. | Check the problem type. Prove "nothing stored" through `notary1`'s list filtered by the run id. |
| SR-08 | major | under-assertion | create_request.feature:63 "A caller with a role other than APPLICANT cannot create a request" | D14 | "Nothing stored" is checked on applicant1's list, but the callers are notary1, manager1, both1 and other1. A build that stores the request and then answers 403 passes. | List through notary1 (who sees every request), filtered by the run id, and expect 0. |
| SR-09 | major | fragile | create_request.feature:45 "A user without a Simpl role may create a request" (and deletion.feature:114 for eidas1) | D14, D72 | After the first run (or any load-test run, which uses newuser1 and newuser2), these users permanently hold APPLICANT in Keycloak. The "no role" premise then no longer holds, and a build that never assigns the role passes. The @throwaway variant (line 35) skips without admin credentials. | Assert the precondition: the token has no APPLICANT role before the call, otherwise skip. Or always use a throwaway user and make the admin credentials mandatory. |
| SR-10 | major | under-assertion | submit_review.feature:267 "When the Security Attributes Provider fails, the participant is deleted again" | D17, D70 | No participantId is kept, so "the Identity Provider received a participant deletion" accepts any DELETE ever recorded in the WireMock journal. The journal is never reset, so a build without compensation passes. | Use the unused step "the stub journal of the Identity Provider is noted" before the call and require one more DELETE. Better: match the participant id that the stub returned for this request. |
| SR-11 | major | fragile | request_read_search.feature:160 "The timestamp of the latest state change moves with each state change" | D7 | Create, upload and submit can happen within one second. A build that stores seconds precision then gives the same value, and the scenario fails. The decisions fix no precision. | Wait at least 1.1 s before the submit, or compare parsed instants with a tolerance. |
| SR-12 | major | fragile | jobs_expiry.feature:24 "Only requests IN_PROGRESS expire; a request IN_REVIEW does not" (also :31 with 6 s) | D12, E6 | With 2 HOUR = 2 s and the expiry job every 2 s, the request can be REJECTED during setup (create, upload, submit) before it reaches IN_REVIEW, so the setup fails. | Create the request with the default timeframe, bring it to IN_REVIEW, then let the NOTARY PATCH it to 2 HOUR. |
| SR-13 | major | over-assertion | dependencies.feature:10, :20, :30 (Users and Roles down, slow, reset) | D14, D23 | The caller is applicant1, who already holds APPLICANT. D14 does not say Users and Roles is consulted for such a caller. A build that checks pending role requests only for callers without the role answers 201, and the scenario fails. | Use a caller without a role (a throwaway user) or wait for the owner's answer (Q5). |
| SR-14 | major | over-assertion | notifications.feature:79 "Values inserted into an e-mail are HTML-escaped" | D20 | The subject is compared exactly with the raw "Org <b>bold</b> ...". D20 says "Inserted values are HTML-escaped" without excluding the subject, so a build that escapes the subject fails. | Find the NOTARY mail by run id, check that the subject ends with " - Onboarding Request Ready for Review", and check escaping in the HTML body only (Q3). |
| SR-15 | major | over-assertion | rules.feature:258 "Composite rules nest up to depth 3" | D8 | `_composite(depth=3)` builds three composite levels with presence-check leaves on a fourth level. D8 ("nesting depth at most 3") does not say whether leaves count, so a build that counts leaves answers 400. | Depend on the owner's reading (Q4). Until then, test only depth 2 accepted and the clearly too deep case refused. |
| SR-16 | major | under-assertion | logs.feature:27 "The deletion of an applicant account is logged with internal ids only" (@wip) | D58, D29 | It checks that the logs lack applicant1's e-mail, but the deleted account is the throwaway user. The username and names are never checked. The field check is a substring search over the whole record. | Check that no log line contains the throwaway user's username, e-mail, first name or last name. Check `deletedUserId` equals its sub as a JSON key. |
| SR-17 | major | gap | none (jobs_expiry.feature) | D12 "uploads and comments do not restart the clock" | No scenario shows that an upload or a comment leaves lastStatusUpdateTimestamp and the expiry clock unchanged. A build that resets the clock on every change passes. | Template with 4 HOUR; create; upload and comment at about 2 s; expect REJECTED by about 6 s and an unchanged lastStatusUpdateTimestamp. |
| SR-18 | major | gap | none (submit_review.feature) | D7 (owner question 1: NOTARY cannot reject in IN_PROGRESS or EVALUATING) | Reject is tested only on APPROVED and REJECTED. Approve and requestRevision cover EVALUATING, but reject in IN_PROGRESS and EVALUATING is never tested, though D7 and the first owner question single it out. | An outline in which the NOTARY rejects in IN_PROGRESS and EVALUATING, expecting 409 invalidState and an unchanged status. |
| SR-19 | major | gap | evaluation.feature, submit_review.feature | D8 re-run rules, D7 evaluateFaultRules | Three re-run rules are untested: (a) a required REJECTED rule re-runs on resubmit even when its document did not change; (b) a SUCCESS rule re-runs when its document content changed; (c) evaluateFaultRules re-runs only FAULT executions. submit_review:41 always changes the document. | Add (a) with a content rule whose stub switches from REJECTED to SUCCESS without a new upload. Add (b) with the stub journal count. Add (c) by checking that a SUCCESS rule's stub gets no new call. |
| SR-20 | minor | over-assertion | submit_review.feature:28, :40, :58 and the `drive(EVALUATING)` helper | D7, D9 | They assume the submit response body shows EVALUATING. If a build evaluates fast rules inside the submit call and answers with the end status, these scenarios and every EVALUATING setup fail. | Keep, but raise Q1. If the owner allows inline evaluation, check status in {EVALUATING, end status} and wait for the end status. |
| SR-21 | minor | over-assertion | dependencies.feature:39 "When the Security Attributes Provider is down, setting identity attributes answers 503" | D73, D23 | A build that caches the provider's catalogue answers 204. The decisions do not forbid a cache. | Raise Q6, or accept 204 or 503 until it is answered. |
| SR-22 | minor | fragile | dependencies.feature:10 to :30, submit_review.feature:251 to :296 | D23 circuit breaker | Consecutive scenarios inject failures with retries (about 9 failed Users and Roles calls in a row). Against a 20-call window at 50 percent this is close to opening the breaker, which would then fail the next creates for 30 s. | Spread failure scenarios between successful ones, or end each failure scenario with a few successful calls. |
| SR-23 | minor | under-assertion | jobs_expiry.feature:7 "...rejected as closed due to inactivity" | D12 | It checks rejectionCause "contains" the text. D12 says "exactly". | Check rejectionCause equals "Closed due to inactivity". |
| SR-24 | minor | under-assertion | cross_cutting.feature:271 (D64), request_read_search.feature:95 (D34), the step "is absent" (templates.feature:211, request_read_search.feature:149) | D64, D34, D57 | (a) "the real totals" is checked only as present. (b) The e-mail filter is tested with the full address, not a substring in other case. (c) "absent" also accepts `null`, but D21 and D57 say the field is omitted. | (a) Compare totalElements with page 0. (b) Filter on a mixed-case part of the e-mail. (c) Require the key to be missing. |
| SR-25 | minor | under-assertion | create_request.feature:80, submit_review.feature:289, request_update.feature:228, dependencies.feature:62 | D4, D5 | They check only the status code, not the problem type and format. | Use "the response is a problem ... with status ...". |
| SR-26 | minor | gap | documents.feature:193, :219, :327; comments.feature:165; identity_attributes.feature:145 | D10, D17 | Status outlines miss rows: delete content outside IN_PROGRESS is tested only in IN_REVIEW and without the "Operation not permitted" detail D10 fixes; reads miss IN_PROGRESS and EVALUATING; NOTARY writes miss EVALUATING. | Add the EVALUATING (and other) rows, and the detail check on delete. |
| SR-27 | minor | gap | none | D13, D55, D26, D10, D16 | Six decided points have no scenario: (1) NOTARY delete never touches the Identity Provider (the step exists but is unused); (2) readiness fails when the store is down; (3) expired or wrong-audience tokens; (4) CORS off by default; (5) a second eIDAS fetch resets rule executions; (6) the array limits (identity attributes 100, document templates 50, bulk rules 100). | Add short scenarios for each; COVERAGE.md gives no reason for leaving them out. |
| SR-28 | minor | traceability | templates.feature:312 (tag AC_SIMPL-20532_AC3 on a PUT-only outline), request_update.feature:74 (tag AC_SIMPL-22405_AC3) | SIMPL-20532, SIMPL-22405 | The AC tags do not match what the scenario checks. | Tag AC7 only on the PUT outline; retag per SR-02. |
| SR-29 | minor | traceability | all 245 ui_SIMPL-*.feature scenarios | D66, D67, D27, D75 | The placeholders assert nothing but are counted as "covered" in COVERAGE.md (479 of 495). Where a decision overrides the criterion (for example SIMPL-22676/AC1 landing on the list against D67), the scenario carries only the criterion text. | Mark UI criteria as "pending step 60" in COVERAGE.md, and state the decided reading in each placeholder where a decision overrides the text. |
| SR-30 | minor | fragile | suite-wide (shared templates, Keycloak users) | D21, build.yaml reset rule | Correct runs depend on sequential execution and on the realm state: one shared template per type is reconfigured per scenario, and newuser1, newuser2 and eidas1 keep roles across runs. Parallel runs or a partly cleaned store would interfere. | State in README that the suite must run single-threaded on a realm reset at stack start; check the preconditions. |
| SR-31 | minor | over-assertion / gap | logs.feature:55 "Every 403 is logged as access_denied" (@wip); logs.feature in general | D29, D56 | The access_denied record is required to name the request id, which D29 makes optional ("when relevant"). `logger_name` = 'business' (D56) is never checked. | Match on businessOperation and traceId; check `logger_name`. |
| SR-32 | minor | under-assertion | load/locustfile.py, load/seed.py | Q1, Q2, D76 | Without LOAD_PSQL the seed is skipped, but the report does not record it, so a Q1 pass may not be at 10,000 requests. The approve task makes 4 unmeasured calls per approval, which shifts the Q2 read and write mix. | Write the seed count into reports/load.json and fail Q1 when it is below 10,000. Prepare the approve requests before the measured run. |

## 3. Questions for the decisions

1. **D7 and D9: what does the submit response show?** When rules must run, must the submit response show EVALUATING? Or may a build run fast rules (presence checks) inside the submit call and answer with the end status? This decides SR-20 and every scenario that sets a request to EVALUATING.
2. **D10 and D11: where does the description of a requested document live?** `documents[].description`, a new `documentTemplate` with that description, or both? (SR-05)
3. **D20: does HTML escaping apply to the subject?** "Inserted values are HTML-escaped": does this cover the subject line, or only the HTML body? (SR-14)
4. **D8: how is composite depth counted?** In "nesting depth at most 3", do leaf rules count as a level? (SR-15)
5. **D14: is Users and Roles asked for every caller?** Is the pending role request checked for callers who already hold APPLICANT, or only for callers without a role? (SR-13)
6. **D73 and D23: may the catalogue be cached?** May the component cache the Security Attributes Provider catalogue, so that a write still succeeds while the provider is down? (SR-21)
7. **D4: unquoted messages.** Confirm that when a criterion only describes a message ("a message indicating that ... is required") and quotes nothing, any detail text is acceptable. (SR-04, SR-06)
8. **Timestamp precision.** Fix a minimum precision for lastStatusUpdateTimestamp and the comment timestamps (seconds or milliseconds). Ordering and "changed" checks depend on it. (SR-11)

## Answers of the test writer (45b)

SR-01: fixed
SR-02: fixed
SR-03: fixed
SR-04: fixed
SR-05: fixed
SR-06: fixed
SR-07: fixed
SR-08: fixed
SR-09: fixed
SR-10: fixed
SR-11: fixed
SR-12: fixed
SR-13: fixed
SR-14: fixed
SR-15: fixed
SR-16: fixed
SR-17: fixed
SR-18: fixed
SR-19: fixed
SR-20: fixed
SR-21: fixed
SR-22: fixed
SR-23: fixed
SR-24: fixed
SR-25: fixed
SR-26: fixed
SR-27: fixed
SR-28: fixed
SR-29: fixed
SR-30: fixed
SR-31: fixed
SR-32: fixed (request counts are now compared before and after); rejected for the detail check, because D4 fixes no detail text for this error (same reasoning as SR-34)
SR-33: fixed
SR-34: fixed
SR-35: fixed
SR-36: fixed
SR-37: fixed (setup completed: an auto-approval eIDAS rule, every mandatory document uploaded, and checks for FAULT, IN_REVIEW, no participantId and no participant creation); the scenario stays @wip, because D69 and build.yaml say the stub serves the tampered document but not how to select it, and the suite has no copy of it
SR-38: fixed
SR-39: fixed
SR-40: fixed
SR-41: fixed
SR-42: fixed
SR-43: fixed
SR-44: fixed
SR-45: fixed
SR-46: fixed
SR-47: fixed
SR-48: fixed
SR-49: rejected, because writing concrete browser steps for 245 UI scenarios is step 60's job; D27 fixes only the role split, and the decision overrides the finding asks for are now written into the scenarios under SR-50 to SR-60
SR-50: fixed
SR-51: fixed
SR-52: fixed
SR-53: fixed
SR-54: fixed
SR-55: fixed
SR-56: fixed
SR-57: fixed
SR-58: fixed
SR-59: fixed
SR-60: fixed
SR-61: fixed
SR-62: fixed (D65, D34 and D17 tags added); the AC3 tag at templates :313 and the tags at notifications :88 are unchanged
SR-63: fixed
SR-64: fixed
SR-65: fixed
SR-66: fixed
SR-67: not fixed (minor; adding a re-read after each refusal in 15 scenarios was not cheap)
SR-68: not fixed (minor; the exact texts depend on owner questions Q-11 and Q-12)
SR-69: fixed (the reasons are recorded in a new section 5 of COVERAGE.md)
SR-70: fixed (the reasons are recorded in COVERAGE.md section 5)
SR-71: fixed (each scenario now deactivates the rules it made, and throwaway users are deleted); the IdP failure scenarios are still not spaced apart, so the D23 circuit breaker could open
SR-72: fixed (the unnumbered UI items are recorded in COVERAGE.md as owner question Q-17)

Dry run: 82 features, 794 scenarios, 3549 steps, 0 undefined. Tag lint: tags ok. COVERAGE.md was regenerated: 478 of 495 live criteria are covered, and every uncovered criterion now has a reason. SIMPL-12206/AC2 is no longer counted (SR-25). SIMPL-5193/AC4 and AC6 are uncovered because D11, D31 and D65 make the upload mimeType readOnly. No file has an em-dash or en-dash.

Assumptions:
- **Log fields (SR-39):** the log steps look up `logger_name`, `businessOperation` and the other D29 fields at any nesting level in the JSON record. The log scenarios are now tagged `@logs` instead of `@wip`, so they run in api mode and skip when LOG_COMMAND is not set.
- **Metrics (SR-42):** no decision names the metrics, so the scenario only requires a series labelled with the route `/v1/participantTypes` and a metric with "job" in its name.
- **Retries (SR-43):** the new scenario expects exactly 3 calls to Users and Roles for one create when the stub answers 503 (one call plus the two D23 retries). If the component calls that endpoint more than once per create, this count will be wrong.
- **Load seed (SR-47, SR-48):** the seed now fails without LOAD_PSQL. It also fails when it finds no status column, no APPROVED or REJECTED row, or no owner column.
- **Load throughput (SR-47):** Q2 passes at 20 rps with a 2 percent allowance for ramp-up.
- **Load fixtures (SR-48):** the load users share a pool of 9 requests per applicant, because D15 allows at most 10. Concurrent PATCH 409s can still occur while Q-15 is open.
