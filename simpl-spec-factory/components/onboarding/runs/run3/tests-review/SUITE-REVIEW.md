# Suite review

## 1. In short

- **Scenarios reviewed:** all 1059 scenarios after outline expansion, 6359 steps. That is 818 API scenarios (14 `@wip`, 9 `@store-down`, 12 `@eidas-off`) and 241 `@ui` scenarios, which are Gherkin with stub steps. The load test in `work/load/` and `COVERAGE.md` were reviewed as well.
- **Dry run:** `behave --dry-run` parses every file and finds no undefined steps.
- **Findings:** 57 in total.
  - By severity: 11 blocker, 25 major, 21 minor.
  - By kind: over-assertion 10, under-assertion 14, misreading 5, proof that cannot work 8, fragile 11, traceability 3, gaps 6.
- **Verification:** each blocker was checked against the step code and the decided OpenAPI.
- **What the suite does well:**
  - "Nothing stored" proofs use reads with no filter, compared client-side.
  - The validation stub sits on `https://localhost:8443`, as D60 says.
  - The upload size bounds are right.
  - Role matrices match the decided contract's `x-simpl-roles`.

## 2. Findings

| Id | Sev | Kind | Scenario | Decision / criterion | What is wrong | What to check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | misreading | templates_rules.feature:635 "A rule snapshotted into a request but not yet run is deleted..."; :691 "A bulk PUT deletes a rule snapshotted..."; ui_governance_rules.feature:392 | D5, D52, decided OpenAPI 409 "rule is still used by an onboarding request", SIMPL-24263/AC1-AC2, SIMPL-24262 | Each scenario expects the delete to succeed, although the rule sits in a request's snapshot. The suite itself proves the snapshot by reading `ruleExecutions` straight after creation, so a NOT_EXECUTED execution exists. Under D52 ("a rule execution exists") and D5 ("still used"), a correct build answers 409. | Mark `@wip`, or accept 204 or 409 and check consistency either way, until owner question Q1 is answered. |
| SR-02 | blocker | over-assertion | requests_lifecycle.feature:341 outline "A missing or invalid rejection cause answers 400", row `{"rejectionCause": "   "}` | D7 (1 to 255 characters), decided `Reject` schema (minLength 1, no pattern) | Three spaces is a valid three-character cause, so a correct build answers 200 and sets REJECTED. | Drop the row, or keep it only after owner question Q2 is answered. |
| SR-03 | blocker | fragile | documents_eidas.feature:19 and every scenario where eidas1 creates a request and then calls an APPLICANT operation | D14, D26, E1 | `obtest/auth.py` caches tokens per user until expiry. Creating a request gives eidas1 the APPLICANT role server-side, but the cached token lacks it, so the next fetch or read gets 403 from a correct build. Only `cleanup_users` and one step call `auth.forget`. The same may hold for throw-away users that start without a role. | Call `auth.forget(user)` after every create by a user that lacked APPLICANT, or always take a fresh token after a create. |
| SR-04 | blocker | proof cannot work | templates_mime_types.feature:124, :133 (MIME value differing only in case) | D63, D5 order (400 before 409), D36 value in /mimeTypes/supported | `APPLICATION/PDF` and `Application/Pdf` are not in the supported list as served. A build that checks the list by exact match answers 400 invalidInput (D5 step 6) before 409 duplicateResource (step 8). | Accept 400 invalidInput or 409 duplicateResource, then prove no second entry exists. Settle with owner question Q3. |
| SR-05 | blocker | over-assertion | crosscutting_operations.feature:102 "The Identity Provider down: approve answers 503" | D17 | `the request ... field "participantId" is absent` (domain_steps.py:300) fails when the key is present as null. Only D57 fixes omission, and only for applicationInstructions. A default Jackson build writes null and fails. | Accept absent or null, as the step "has no value in the field" does. |
| SR-06 | blocker | over-assertion | crosscutting_business_log.feature:60 "Comments are not business events and their text is not logged" | D29, SIMPL-32181 | Scans every stdout line for 30 minutes. D29 does not forbid comment text in other logs (it names tokens, passwords, content, e-mails and eIDAS values). A build that logs request bodies fails. | Check that no `logger_name: business` event for R1 follows the comment, and that no business event holds the text. |
| SR-07 | blocker | proof cannot work | ui_governance_request_list.feature:37 "The NOTARY pages through the request list"; :70 "The sort order holds across pages" | D15, E6 (at most 10 requests per applicant) | `applicant1 creates 11 onboarding requests` (domain_steps.py:385) makes all 11 as one applicant. The 11th answers 409 limitReached, so setup fails on a correct build. | Spread the requests over several applicants, at most 10 each, counting any requests they already hold. |
| SR-08 | blocker | over-assertion | ui_governance_request_list.feature:43-45 ("shows 10 rows", then "1 rows"); :78 | D16 (API default only) | No decision fixes the UI page size. A UI with 20 or 25 rows per page fails. | Read the page size first, create page size + 1 requests, and check that the next page shows the rest with no repeats. |
| SR-09 | blocker | misreading | ui_applicant_access.feature:93, :95 | Glossary "last update date" (retires "last change date"), D34 | Requires the label "Last change date". A build that follows the glossary fails. | Use "Last update date". |
| SR-10 | blocker | misreading | ui_governance_rules.feature:78, :87, :114, :183, :314 | Glossary: "Autoapprove" and "Valid From" retired; the UI uses no retired synonym | Asserts the retired labels "Autoapprove", "Valid From" and "Valid To". | Use the glossary terms, or locate the fields by role. |
| SR-11 | blocker | misreading | ui_governance_rules.feature:290, :298, :312, :313, :333, :383 | Glossary value set: rule type label "eIDAS" | Expects "eIDAS rule". | Expect "eIDAS". |
| SR-12 | major | proof cannot work | templates_evaluation.feature:311 outline "A required composite rule combines its children" | D8 | `domain.rule_body` sets `required: true` on every child. If a build scores children as their own executions, D8 outcome (1) gives IN_PROGRESS for three rows that expect IN_REVIEW. | Give the children `"required": false`, so only the composite's flag decides. |
| SR-13 | major | under-assertion | templates_evaluation.feature:55 (SIMPL-7924/AC2); :374 (SIMPL-10820/AC1) | D8 (re-run when the content changed) | Both start from a REJECTED execution, which re-runs anyway. A build that ignores content changes passes. | Add: rule SUCCESS, revision, new upload, resubmit. Expect EVALUATING and a second validation call. |
| SR-14 | major | under-assertion | templates_evaluation.feature:351, row "redirect" | D22 (no redirects followed) | The 302 stub has no Location header, so a build that follows redirects also ends in FAULT. | Give the 302 a Location to a SUCCESS stub. Expect FAULT and 0 calls to the target. |
| SR-15 | major | gap | none | D17, D8 outcome (3), glossary (on failure, IN_REVIEW) | No scenario covers an automatic approval whose IdP or SAP call fails. COVERAGE gives no reason. | Make the IdP answer 503 on an auto-approving submit: expect IN_REVIEW and no participantId. Make the SAP fail: expect compensation (an IdP DELETE). |
| SR-16 | major | fragile | requests_lifecycle.feature:18 (line 29: `lastStatusUpdateTimestamp differs from TS0`) | D7, SIMPL-6273/AC2 | Create and submit can fall in the same second. No decision fixes the timestamp precision, so a build that stores whole seconds fails. | Wait more than 1 s before the submit, or assert at least TS0 and at least the time the submit was sent. |
| SR-17 | major | proof cannot work | requests_create.feature:100 "A user with a pending role request cannot create a request" | D14, SIMPL-21602/AC8, E6 | The stub payload `{status: "PENDING", ...}` is invented. E6 fixes only the empty default. A build that reads another field answers 201. | Fix the payload in the decisions (Q5), or rely only on "a non-empty list means pending". |
| SR-18 | major | under-assertion | requests_delete_expiry.feature:182 "A revision restarts the clock from the status change" | D12 | The 2 s window against the 2 s job interval lets a build that counts from creation pass, and the 1 s margin can fail a correct build that stores whole seconds. | Use a longer timeframe (for example 6 HOUR), wait well past it in IN_REVIEW, then check it stays IN_PROGRESS for at least 2 job intervals before reaching REJECTED. |
| SR-19 | major | proof cannot work | documents_eidas.feature:290 "A tampered eIDAS document is stored..." | D69, build.yaml (the stub serves a tampered document) | The step builds its own tampering by appending "X" to the first `value` key. Whether that breaks the signature depends on a format no decision fixes. | Use the stub's own tampered document. |
| SR-20 | major | fragile | documents_eidas.feature:230, :275 (EA_ABSENT, EA_ALPHA) | D24 | Depends on the stub document lacking a catalogue attribute and holding a value with letters. If either variable is never learned, `resolve` raises KeyError. | Skip with a reason when they cannot be learned, or fix the test document. |
| SR-21 | major | gap | none | D69 ("the NOTARY sees the verification result") | Not tested, and the decided `Document` schema has no field for it. COVERAGE is silent. | Record it as untestable through the API (Q6), or add a scenario once a field exists. |
| SR-22 | major | under-assertion | crosscutting_business_log.feature:105 (403), :111 (401) "writes an access_denied event" | D29 | Matches any access_denied line of the last 30 minutes, and crosscutting_auth writes many. A build that logs only some denials passes. | Send a known traceparent and match the event's traceId, or require a timestamp after the call. |
| SR-23 | major | fragile | crosscutting_operations.feature:95-118; requests_lifecycle.feature:190, :211 | D23 (breaker opens at 50 percent of 20 calls, stays open 30 s) | IdP failure scenarios with retries can open the breaker. Approve scenarios that run next then get 503, so results depend on order. | After each failure scenario, wait for a successful probe approve, or run these scenarios last. |
| SR-24 | major | over-assertion | crosscutting_notifications.feature:111 "Values inserted in an e-mail are HTML-escaped" | D20, D25 | The subject is compared raw, but D20 escapes "inserted values" with no exception. The body check also scans text/plain. | Accept raw or escaped in the subject, and check escaping only in the HTML part (Q7). |
| SR-25 | major | gap | none | D29 | template_changed, validation_rule_changed, mime_type_changed and identity_attributes_changed have no scenario. Status-change events for reject, requestRevision and evaluateFaultRules are not checked. COVERAGE gives no reason. | One scenario per event, matched by id, checking actorType and actorUsername. |
| SR-26 | major | gap | none | D30 (trace id passed to every outgoing call) | Not checked, although the WireMock journal shows the request headers. | Approve with a known traceparent, then check the /idp call carries that trace id. |
| SR-27 | major | under-assertion | load/run_load.sh | Q1 (stubs answering in 100 ms) | No stub delay is set, so the dependency operations are timed against stubs that answer at once. | Set a 100 ms global fixedDelay in WireMock before Locust starts, and reset it afterwards. |
| SR-28 | major | misreading | load/locustfile.py:47-148 | Q2 (20 rps, 80/20) | `constant_throughput` paces tasks, not requests. Create sends 2 requests per task and approve 5, giving about 22 rps at about 71/29. | Pace per HTTP request or reweight the tasks. Report the real mix in load.json. |
| SR-29 | major | fragile | load/seed.sql:67 | D76, D15, build.yaml run 2 lesson | Owner columns are found by name pattern. A foreign key such as `applicant_id` is copied, so 10,000 clones belong to one applicant, its list explodes and its creates hit limitReached. | After seeding, check that applicant2's totalElements is unchanged through the API, and abort if not. |
| SR-30 | major | fragile | ui_governance_request_detail.feature:530 "Delete button disabled while evaluating" | D13, D22 | The stub answers in 9 s. In that window the Keycloak login and page load must finish, and a slow login turns the request IN_REVIEW. | Log in first, submit through the API, then open the page. |
| SR-31 | major | under-assertion | ui_applicant_eidas_delete.feature:120 "Delete button enabled while evaluating" | D13 | Never checks that the request is still EVALUATING when the button is read. | Assert "Evaluating" before the button check. |
| SR-32 | major | fragile | ui_applicant_access.feature:147 "An eIDAS user with one request lands on its detail page" | D67 | eidas1 is a shared user. Any leftover request of eidas1 changes where it lands. | Delete eidas1's other requests in the Given, or assert the count first. |
| SR-33 | major | over-assertion | ui_governance_templates.feature:95 (timeframe 0, 1001, 2.5) | D12 | Assumes the field is marked invalid. A clamping number input is also correct. | Check the value is never saved. |
| SR-34 | major | over-assertion | ui_governance_request_detail.feature:97 "The rejection cause is limited to 255 characters" | D7 | A `maxlength` text area never shows an invalid state. | Check that 256 characters are never sent: the status stays IN_REVIEW, or the stored cause is at most 255. |
| SR-35 | major | over-assertion | ui_applicant_documents_comments.feature:38 "shows its expiration date" | D12; glossary retires "expiration date" | Requires a label no decision fixes, and one the glossary retires. | Check that the expiry instant is shown, whatever the label. |
| SR-36 | major | proof cannot work | ui_governance_rules.feature:258 "beyond the maximum nesting depth of 3" | D8, SIMPL-8500/AC10 | The expected level depends on how depth is counted. | Settle Q4, then assert the exact level where adding is refused. |
| SR-37 | minor | fragile | requests_delete_expiry.feature:240; crosscutting_business_log.feature:87 (applicant_account_deleted) | D13, D58 | Picks the last such event in the log, not this user's. onboardingRequestId and the absence of username and e-mail are not checked. | Filter by `deletedUserId == {QSUB}`, check onboardingRequestId, and check that no username, e-mail or name appears. |
| SR-38 | minor | under-assertion | requests_lifecycle.feature:198 "Attribute assignment fails: the participant is deleted again" | D17 | participantId is not checked to stay empty, and the DELETE is not matched to this participant. | Add both checks. |
| SR-39 | minor | under-assertion | requests_create.feature:142, row `{repeat:a:250}@example.org` | D14 (contactEmail max 255) | A 250-character local part is invalid anyway, so the length limit is not isolated. | Use a valid 256-character address. |
| SR-40 | minor | under-assertion | requests_lifecycle.feature:306 "More than 100 identity attributes in one PUT" | D16 | Codes repeat, so a build may refuse the PUT for the duplicates alone. | Check that detail names the limit, or compare with a 100-item list. |
| SR-41 | minor | under-assertion | requests_read_search.feature:163 "filters by applicant email, ignoring case, as a substring" | D34 | Sends the exact e-mail, so neither "ignoring case" nor "substring" is tested. | Send an upper-case part, for example `APPLICANT2@`. |
| SR-42 | minor | proof cannot work | requests_create.feature:274, row `\u0020\u0020\u0020` | D14 | The "nothing stored" check compares with the literal escape text, so it proves nothing. | Compare with the trimmed empty name. |
| SR-43 | minor | gap | several | D12 (PATCH in EVALUATING), D14 (APPLICANT plus NOTARY gives 403; role assignment fails gives 503), D6/D10 (delete content on another's request or in a final state), D10 (eIDAS reads in APPROVED and REJECTED), D26 (wrong audience, expiry), D20/D71 (failed send kept), Q8 (job metrics), D30/D55 (readiness with the store down), D67 (governance landing), D75 (badge on the list) | No scenario, and no reason or a weak one in COVERAGE. | Add the scenarios, or record the reasons in COVERAGE. |
| SR-44 | minor | fragile | all request features (shared applicant1 and applicant2) | D15 | Cleanup errors are swallowed. Leftovers from earlier runs can bring an applicant to 10 requests, and every create then gets 409. | Check and clean up leftovers before the suite. |
| SR-45 | minor | traceability | requests_create.feature:47 (SIMPL-22924/AC2); :291, :302 (SIMPL-23307/AC1, AC2); documents_upload.feature:44, :55 (SIMPL-5193/AC4, AC6); documents_comments.feature:75 (SIMPL-5152/AC3); templates_mime_types.feature:61 (SIMPL-5115/AC5); documents_additional.feature:87 (SIMPL-5190/AC8); crosscutting_errors.feature:145 (@D18); ui_applicant_create.feature:126; ui_applicant_access.feature:135 | as named | The tags claim criteria the scenarios do not check, or check the opposite of under a decision. | Tag the deciding decision, and list overridden criteria in COVERAGE (Q8). |
| SR-46 | minor | under-assertion | templates_eidas_off.feature:30, :47; documents_additional.feature:166 | D24, D10, D4 | The quoted detail texts "eIDAS Login feature disabled" and "Operation not permitted" are not checked. | Add the detail checks. |
| SR-47 | minor | proof cannot work | templates_crud.feature:145 "Deleting a template deletes its rules with it" | D21 | A 404 on the deleted template's rules proves nothing about orphan rules. | Drop the claim, or note it in COVERAGE. |
| SR-48 | minor | under-assertion | templates_evaluation.feature:175 (SIMPL-10611/AC2); :338 (D22 payload) | D17 step 3, D22 | The SAP assignment is not checked, and the payload check covers field names only. | Check the SAP call, and that `content` and `mimeType` equal the upload. |
| SR-49 | minor | traceability | templates_crud.feature:649, row "spaces only"; templates_rules.feature:423 | D65, D8 | Gherkin trims the cell, so the row sends "". Depth 3 is never tested. | Put the spaces in a docstring; add depth 3 after Q4. |
| SR-50 | minor | over-assertion | crosscutting_operations.feature:32 "Metrics carry request duration per operation" | Q8, D56 | Requires the metric name `http_server_requests`, which no decision fixes. | Check for any duration metric with a per-operation label. |
| SR-51 | minor | over-assertion | crosscutting_business_log.feature:117 "No e-mail address or token is logged" | D29, D71 | Scans all stdout, where framework mail errors may name recipients. | Limit the check to business events (Q9). |
| SR-52 | minor | under-assertion | crosscutting_errors.feature:42, :50, :55 (406, 415) | D4 | Checks the status only, not the problem type. | Add the problem check (Q10). |
| SR-53 | minor | under-assertion | crosscutting_notifications.feature:8-39; http_steps.py:120 `check_problem_shape` | D20, D4 | Recipients that must not get the mail are not checked. Titles are not checked to be fixed per type, nor instances to be new per response. | Add those checks. |
| SR-54 | minor | fragile | load/setup_load.py:76; load/locustfile.py:85 | Q1, D61 | The 10 MiB upload sample runs after the load, not under it. Concurrent NOTARY PATCHes on shared work requests can give 409, which counts as errors. | Run the sample during the load, and use one work request per user. |
| SR-55 | minor | fragile | ui_governance_request_detail.feature:476 (order within the same second); ui_governance_request_list.feature:101 (e-mail prefix matches both applicants); domain_steps.py:30 (falls back to newuser1); ui_governance_request_detail.feature:228 (SIMPL-8228/AC7 outcome not checked); ui_applicant_documents_comments.feature:105 (D75 badge not checked) | D77, D34, D67, D17, D75 | Each result depends on timing or shared data, or misses the point its decision fixes. | Fix each as the row says. |
| SR-56 | minor | traceability | templates_eidas_off.feature:107 and documents_eidas.feature:375 (same check twice); crosscutting_business_log.feature:127 (step name says "the last minute" but reads 30 minutes) | SIMPL-20637/AC4, D56 | Duplicate check; misleading step wording. | Keep one copy; rename the step or filter by time. |
| SR-57 | minor | gap | COVERAGE.md:555 | SIMPL-19832/AC2, D20, D74 | Marked "out of scope by D20", but D74 does not retire it, so it is a live criterion with no scenario. | Owner question Q11. |

## 3. Questions for the decisions

1. **Q1 (D5, D52, SIMPL-24262, SIMPL-24263):** Does a request created from a template hold NOT_EXECUTED rule executions before its first submit? If it does, deleting a rule that is only snapshotted gives 409 under D52, against SIMPL-24263/AC1-AC2 and SIMPL-24262. Is a rule "used" or "run" only once it has executed?
2. **Q2 (D7, D16):** Is a text of spaces only valid for the "1 to n characters" fields (rejectionCause, comment, description)?
3. **Q3 (D36, D63):** Is the check that a MIME value is in /mimeTypes/supported case-insensitive? Does PUT apply it too?
4. **Q4 (D8):** What does "nesting depth at most 3" count: composite levels only, or every level including leaves? Do children get their own executions, and does a child's `required` or `forApproval` flag count?
5. **Q5 (E6, D14):** What does a pending role request from Users and Roles look like: any non-empty list, or a status field with a given value?
6. **Q6 (D69):** Where does the NOTARY see the eIDAS verification result? The decided `Document` schema has no field for it. How do tests reach the stub's tampered document?
7. **Q7 (D20):** Is escaping required in the subject and in a text/plain part, or only in the HTML body?
8. **Q8 (D74):** These live criteria contradict decisions but are not retired: SIMPL-23307/AC1-AC2, SIMPL-5193/AC4-AC6 and SIMPL-5115/AC6. Retire them, or reread them?
9. **Q9 (D29):** Does "no e-mail address is logged" cover all stdout or only business events? Is the D29 field list exhaustive, given that SIMPL-31516 and SIMPL-32181 ask for more fields?
10. **Q10 (D4, D5, D62):** Must a 406 body still be application/problem+json? Where does 405 sit in the D5 order of checks?
11. **Q11 (D20, SIMPL-19832/AC2):** Should the NOTARY get an e-mail on automatic approval?
12. **Q12 (response shape):** Are empty optional fields (participantId, rejectionCause) absent or null?
13. **Q13 (D23, Q1, Q8, profile):** Does the breaker count retried calls, and may the test stack shorten its 30 s open time? Is the 100 ms stub delay of Q1 a stack setting or the suite's job? Which metric names are binding? Can the test stack shorten ONBOARDING_RETENTION_PERIOD so the D13 retention job can be tested?
14. **Q14 (D12, D7):** What precision do `lastStatusUpdateTimestamp` and the expiry clock have?
15. **Q15 (glossary vs stories):** The glossary labels (Last update date, auto approval, validity interval, rule type "eIDAS") override the labels quoted in SIMPL-20250, 10511, 7923, 8500 and 22676. Do the glossary labels bind the UI?
16. **Q16 (D58):** For DELETE /user, which onboardingRequestId does applicant_account_deleted carry when the caller has no request, or several?

## Answers of the test writer (45b)

- SR-01: fixed
- SR-02: rejected, because the decided contract checks rejectionCause after trimming (CHANGES.md, "D36 items the OpenAPI cannot express": "rejectionCause and organisation are checked after trimming (D7, D14)", made binding by D65). Three spaces trim to 0 characters, which breaks the D7 range of 1 to 255. A comment above the outline now cites this.
- SR-03: fixed
- SR-04: fixed
- SR-05: fixed
- SR-06: fixed
- SR-07: fixed
- SR-08: fixed (assumes one UI page holds at most 17 rows, so 18 requests fit under the D15 limit across two applicants)
- SR-09: fixed
- SR-10: fixed
- SR-11: fixed
- SR-12: fixed
- SR-13: fixed
- SR-14: fixed
- SR-15: fixed
- SR-16: fixed
- SR-17: rejected, because E6 fixes only the empty list `[]` as "no pending role request" and fixes no payload, so a non-empty list is the only pending signal the decisions support. The stub sends a non-empty list and the scenario relies on nothing else. A comment above the scenario says this.
- SR-18: fixed
- SR-19: rejected, because no decision or build-profile entry says how a test reaches the stub's own tampered eIDAS document (D69 names it, E6 and build.yaml give no path; review question 6 asks the same). The step keeps tampering the valid document, with a comment, until the decisions give that path.
- SR-20: fixed
- SR-21: fixed (recorded as untestable in COVERAGE: the decided Document schema has no field for the verification result)
- SR-22: fixed
- SR-23: fixed (the hooks wait 31 s after any scenario that makes a dependency fail)
- SR-24: fixed
- SR-25: fixed
- SR-26: fixed
- SR-27: fixed
- SR-28: fixed
- SR-29: fixed
- SR-30: fixed
- SR-31: fixed
- SR-32: fixed
- SR-33: fixed
- SR-34: fixed
- SR-35: fixed
- SR-36: fixed
- SR-37: fixed
- SR-38: fixed
- SR-39: fixed
- SR-40: fixed
- SR-41: fixed
- SR-42: fixed
- SR-43: partly fixed. A scenario now covers the NOTARY's PATCH in EVALUATING. No scenario covers a user with both APPLICANT and NOTARY: no test user holds that pair, and the throw-away user step assigns only one role. The remaining gaps are listed with reasons in COVERAGE.
- SR-44: fixed (requests left by an interrupted run are removed before the run, for applicant1, applicant2 and eidas1)
- SR-45: fixed
- SR-46: fixed
- SR-47: fixed
- SR-48: fixed
- SR-49: fixed
- SR-50: fixed
- SR-51: fixed
- SR-52: fixed
- SR-53: fixed
- SR-54: not fixed (minor, not cheap). The 10 MiB sample still runs after the load rather than under it, and the work requests are still shared.
- SR-55: fixed for the e-mail filter prefix; the D75 badge was already checked. The other three items (comment order within one second, the newuser1 fallback, the SIMPL-8228/AC7 outcome) were not changed.
- SR-56: fixed
- SR-57: fixed (COVERAGE now lists SIMPL-19832/AC2 as a live criterion that D20 contradicts, as an owner question)

Dry run (`behave --dry-run features`): 29 features, 1072 scenarios and 6508 steps parse, with no undefined or ambiguous steps and no failed feature. 491 of the 495 live criteria have a scenario. Nothing ran against a stack, so the setup steps and the load test (with the new seed check and stub delay) are still unrun.
