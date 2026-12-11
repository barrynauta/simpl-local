# Suite review

## 1. In short

- **Scenarios reviewed:** all 732 the dry run counted (behave 1.2.x in a temporary venv outside the run folder; 0 undefined steps). That is 20 API features, 21 regression features and 64 generated UI features (276 generic `@ui` scenarios). I checked them against `decisions.json`, using the "Build becomes" and amendment text where it overrides the first sentence, and against `CORRECTIONS.md`, the gateway route table 3.0.5, the published OpenAPI and the stories. No file was changed. One read-only `git status` ran by mistake; it changed nothing.
- **Findings:** 29 in total.
  - **By severity:** 7 blocker, 10 major, 12 minor.
  - **By kind:** misreading 6, over-assertion 4, under-assertion 7, proof that cannot work 1, fragile 3, traceability 5, gaps 3, regressions 0.
- **Regressions:** REG-001 to REG-021 are all present and tagged `@regression @REG-nnn`. Each still checks what the register says. The adaptations (REG-002 body by participant type id, REG-004 description, REG-007 `@D27`) are harmless. The UI regressions depend on step 60 steps, which raise `NotImplementedError` on purpose until then.

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What the scenario should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | misreading | 02_templates.feature:295 "Instructions with a control character answer 400" | D25 (amended O43) | D25 drops the 400 for control characters: upstream refuses nothing and stores the text as sent. A correct build answers 200. | Expect 200 and the instructions stored as sent, or remove the scenario. |
| SR-02 | blocker | misreading | 09_comments.feature:125 "A comment with a control character answers 400" | D25 (amended O43) | Same as SR-01, for comments. | Expect 200 and the comment returned as sent, or remove the scenario. |
| SR-03 | blocker | over-assertion | 07_reading_and_search.feature:101 "The T2IAA_M changes the label of a status" (line 104) | D28 and D36 "build setLabel"; published setLabel answers 204 | Expects 200. The published contract, which is built as declared, gives 204, and no decision or criterion says 200. | Accept 204 (or 200 or 204), then check the new label through GET /onboardingStatus, as the scenario already does. |
| SR-04 | blocker | over-assertion | 05_validation_rules.feature:22 "The T2IAA_M creates a content check rule" (line 30) | D22 (call goes to {validationUri}/v1/validate) | The suite sends `http://stubs:8080/validator/<rid>-ok` (`stubs.validator_uri`), with no `/v1/validate`. A build that stores and returns the URI as sent fails "contains /v1/validate". | Check that `validationUri` equals the URI the body sent. |
| SR-05 | blocker | misreading | ui/ui_SIMPL-22684.feature AC2; also ui_SIMPL-246.feature AC1, ui_SIMPL-255.feature AC1 | D66 (amended O53), build.yaml lessons_from_run5 | D66 says the external-provider part of these criteria is tested by hand and tagged `@manual`. No scenario in the suite carries `@manual`. 22684/AC2 expects "the link to authenticate with an external identity provider", which the upstream realm does not have. | Split off the external-provider part into a `@manual` scenario and keep the Keycloak login part as `@ui`. |
| SR-06 | blocker | misreading | ui/ui_SIMPL-268.feature AC1 to AC3; ui/ui_SIMPL-5594.feature AC2 | D78 (SIMPL-268 archive and SIMPL-5594 AC2 superseded, not built) | Live UI scenarios ask for a credentials archive and a "renewed credential" download. A build that follows D78 cannot pass them. | Drop them, or tag them as not built with D78 as the reason in COVERAGE.md. |
| SR-07 | blocker | misreading | Generated UI scenarios with the wrong user: ui_SIMPL-20250 AC1 to AC4 and AC8 and ui_SIMPL-20516 AC1 (T2IAA_M criteria, signed in as eidas1); ui_SIMPL-24286 AC1 to AC3 and ui_SIMPL-5698 AC1 to AC4 (applicant criteria, as manager1); ui_SIMPL-21599 AC1 (NOTARY, as eidas1); ui_SIMPL-17750 AC2 and ui_SIMPL-268 AC1 (applicant, as notary1) | D27, D26 route table, the criteria's own role | `tools/gen_ui_features.py` `user_for()` guesses the user from keywords: "eidas" plus "login" wins over "T2IAAM", and "template" picks manager1. The named user cannot reach the page the criterion describes, so a correct build fails. | Use the role the criterion names (manager1 for T2IAAM, applicant1 or eidas1 for APPLICANT, notary1 for NOTARY), checked one by one. |
| SR-08 | major | over-assertion | features/steps/api_steps.py:162 to 216, used by about 95 "the response is a problem ..." steps (for example 01, 10, 12, REG-004, REG-011) | D4 (type "as upstream", list ends in "..."), D5 amended (upstream transitionForbidden), D17 (the dependency's own status) | `check_problem` forces the type by status (400 badRequest, 404 notFound, 409 conflict, 422 unprocessableEntity) and ignores the kind the step names ("invalidInput", "conflict"). The decisions leave the type open. An upstream type such as `...:transitionForbidden`, a validation type, or a relayed IdP problem fails a correct build. | Check status, problem+json and the `urn:problem-type:simpl:` prefix. Check the exact type only where a decision names it. Make the named kind either checked or removed. |
| SR-09 | major | under-assertion | 10_lifecycle.feature:103 "A REJECTED execution is not re-run when its document did not change" | D8 (build: REJECTED re-run only on changed content; "if none needs to run, the request goes to IN_REVIEW") | (a) No check of the submit response, so a build that refuses the submit passes. (b) "reaches status IN_PROGRESS" passes at once, because the request is already IN_PROGRESS. (c) The decisions do not fix whether the end state is IN_PROGRESS or IN_REVIEW (see question 3). (d) The journal check has the timing problem of SR-10. | Assert submit answers 200, then assert the status the decisions fix (after an owner answer). Take the journal mark at least 1 s after the first evaluation ends. |
| SR-10 | major | fragile | 11_evaluation.feature:180 "The NOTARY re-runs the FAULT executions" (line 203); also 10_lifecycle.feature:116 | D7, D8 | `observe_steps._since` counts journal entries from 1 s before the mark. The first-round call for "s" (or "v") usually falls in that second, so "was not called" fails on a correct build. | Mark the journal, then wait more than 1 s before the action, or count calls before and after instead of using a time window. |
| SR-11 | major | under-assertion | 15_eidas.feature:206 "A second fetch overwrites the eIDAS document and resets its rule executions" | D10 (second fetch resets executions to NOT_EXECUTED) | Rule E1 never ran, so NOT_EXECUTED holds even if the build does not reset. A wrong build passes. | Bring E1 to SUCCESS or REJECTED first (for example a required presence rule on another document returns the request to IN_PROGRESS), fetch again, then check NOT_EXECUTED. |
| SR-12 | major | under-assertion, traceability | 10_lifecycle.feature:79 "Resubmitting with every execution SUCCESS and no document change goes to IN_REVIEW" (AC_SIMPL-10820_AC3) | D8 (nothing to run: IN_REVIEW), SIMPL-10820/AC3 | The scenario changes Statutes, so a rule runs again and the request passes through EVALUATING. The case the name and tag promise (all SUCCESS, nothing changed, straight to IN_REVIEW) is not tested. | After requestRevision on a request whose executions are all SUCCESS, submit and assert the response status IN_REVIEW and no validator call. |
| SR-13 | major | proof that cannot work | 01_access_and_errors.feature:298 "A method the path does not have answers 405" | D62 (Spring default 405) | The call goes through the gateway, which has no route for PATCH /mimeTypes, so the backend is never reached. The step accepts 403, and a gateway 404 would fail. D62 is not proved either way. | Call the backend directly (the management or eidas-off port) and expect 405. |
| SR-14 | major | under-assertion | 19_business_logs.feature:58 "Deleting an account logs the account deletion ..." | D29, D58, SIMPL-31516/AC3 | "a business log line applicant_account_deleted mentions SYSTEM" is not tied to this account. The full container log holds the line from 14_deletion's DELETE /user, so a build that logs nothing here passes. | Match the line by something of this account (applicant id, or a line newer than a mark), then check `applicant_account_id`. |
| SR-15 | major | gap | 12_approval_and_participant.feature (none) | D17 (status, IdP create and SAP assign in one transaction; 503 when unreachable, the dependency's own status otherwise) | No scenario has the Security Attributes Provider fail. COVERAGE.md gives no reason. | Add: SAP stub fails (fault and an error status), approve answers 503 or the SAP status, and the request stays IN_REVIEW with no participantId. |
| SR-16 | major | gap | 16_eidas_off.feature (none) | D24 (featureDisabled "extended to PUT") | Only POST of an EIDAS rule is refused. PUT of an existing EIDAS rule (single and bulk) on the eIDAS-off backend has no scenario. | Create the EIDAS rule on the main backend, then PUT it on the eidas-off backend: 403 "eIDAS Login feature disabled", rule unchanged. |
| SR-17 | major | misreading | Generated UI scenarios carrying criterion text that a decision overrides: ui_SIMPL-21608 AC3 (form asks first name, last name, e-mail), ui_SIMPL-274 AC2 (status "accepted"), ui_SIMPL-4637 AC4 ("rich text comment"), ui_SIMPL-22684 AC5 and AC6, ui_SIMPL-23302 AC1 (land on the creation page) | D14 and D74 (fields), D28 ("accepted" retired), D25 (rich text not built), D67 build (land on the request list) | The generator copies the text verbatim and tags no decision, so step 60 gets an expectation that a correct build contradicts. | Add the decision reading to each affected scenario (decision tag plus the corrected expected outcome), or mark it as overridden with its reason. |
| SR-18 | minor | traceability | 04_mime_types.feature:59 to 99 (422, 400 and in-use scenarios) | D63 is uniqueness only | `@D63` is on scenarios about an unsupported value (published 422), a missing value (400) and delete-in-use (D5). | Tag D36 and CORRECTIONS for 422, D5 for 400 and in-use; keep D63 on the duplicate scenario. |
| SR-19 | minor | traceability | 01_access_and_errors.feature:223 Examples "delete and submit" | SIMPL-22405/AC11 is about PATCH | DELETE and submit rows carry the PATCH criterion. | Tag only SIMPL-31515/AC4 and D6, or give the rows their own tags. |
| SR-20 | minor | traceability | 15_eidas.feature:75 "Reading eIDAS attributes before any fetch answers 200 ..." | SIMPL-20596/AC3 and AC4 (400), D53 build (empty 200) | The scenario carries the criteria tags while asserting the opposite. | Tag D53 only, and note the override in COVERAGE.md, as it already does. |
| SR-21 | minor | traceability | 15_eidas.feature:132 "An eIDAS rule with the CONTAINS condition and no value answers 400" | SIMPL-20251/AC1 (value required for CONTAINS) | The only basis is the criterion, but it carries only `@D24`. | Add `@AC_SIMPL-20251_AC1`. |
| SR-22 | minor | under-assertion | 19_business_logs.feature:20 "A status change by a user writes onboarding_request_status_change ..." | D29, SIMPL-32181/AC2 | "APPROVED", "IN_REVIEW" and "USER" may each match a different line of R1 (for example the earlier move to IN_REVIEW). | Find one line that has R1, IN_REVIEW and APPROVED together. |
| SR-23 | minor | under-assertion | 18_notifications.feature:12 and the "every notary" step | D20 (one mail to each Keycloak user with NOTARY) | NOTARY_EMAILS holds only notary1. both1 also has NOTARY and is not checked. | Add both1's address to the expected recipients. |
| SR-24 | minor | gap | 08_documents.feature:222 "Documents can be read in every status" | D10 (reading allowed in every status) | IN_PROGRESS and EVALUATING are not in the Examples. | Add both rows. |
| SR-25 | minor | traceability | 14_deletion.feature:95 "An applicant deletes their account ..." | D58 | Tagged `@D58` but checks no log line. | Drop the tag; 19_business_logs carries D58. |
| SR-26 | minor | fragile | lib/onbtest/domain.py:505 `drive_to(..., "EVALUATING")`, used by 08_documents:113, 10_lifecycle:133 and :269, 14_deletion:24 | D22 (10 s read timeout) | A 9 s validator delay against a 10 s timeout leaves 1 s of margin, and every EVALUATING check must finish within 9 s, token fetches included. | Use a longer hold that still ends in a known state (for example a delay beyond the timeout, giving FAULT and then IN_REVIEW), with the checks done in the first seconds. |
| SR-27 | minor | over-assertion | 01_access_and_errors.feature:244 "The 404 for another applicant's request and for an unknown id carry the same detail" | D6 | If the detail names the id, as upstream messages often do, two different ids give different texts even when the build follows D6. | Compare the detail with each id taken out, or wait for question 7. |
| SR-28 | minor | fragile | 07_reading_and_search.feature:101 setLabel | D28 | It changes a global label. If the cleanup PATCH fails, or a UI or mail scenario runs at the same time, other scenarios see "Being checked ...". | Check that the restore succeeded (status and label) in the cleanup, or use a label value other scenarios never read. |
| SR-29 | minor | under-assertion | 11_evaluation.feature:137 composite strategy outline | D8 (non-required rule never returns the request) | "reaches one of IN_REVIEW,IN_PROGRESS" while `required: false` fixes IN_REVIEW. | Assert IN_REVIEW. |

## 3. Questions for the decisions

1. **D10 against D7 as amended.** D7 (O52) says all illegal status moves answer 400 'Operation not permitted', as upstream `transitionForbidden`. D10 (confirmed, not amended) says comment, upload, document delete, document request and eIDAS fetch in the wrong status answer 409. Does upstream use the same 400 for these actions? The suite follows D10 (409) in 08, 09 and 15.
2. **D4 problem types.** Is the `type` fixed by status (400 badRequest, 409 conflict, 422 unprocessableEntity), or are upstream's own names valid (for example transitionForbidden, or a relayed Identity Provider problem under D17)?
3. **D8, resubmit with only an unchanged REJECTED required execution.** Nothing needs to run. Does the request go straight to IN_REVIEW (D8: "if none needs to run") or back to IN_PROGRESS (the outcome rule)?
4. **D17 as amended.** "PUT attributes allowed in any non-final status": on APPROVED or REJECTED, is the answer 409 (03_identity_attributes expects this), 400 'Operation not permitted', or something else?
5. **D25 "SIMPL-4637 and SIMPL-4655 (rich text) are not built".** Does this mean the whole stories, or only their rich-text parts? REG-003 relies on SIMPL-4655/AC4 (author).
6. **D67 against D74.** D67 "Build becomes" lands every applicant on the request list. D74 and D67's own list keep SIMPL-21608/AC3, SIMPL-22684/AC5 and AC6 and SIMPL-23302/AC1 live, and these land on the creation form. Which wins?
7. **D6 "same detail text".** Does the detail have to be the same string, or only the same message apart from the id it names?
8. **Time-bound jobs (COVERAGE Q-T1, Q-T2).** Which variable shortens the stuck-evaluation timeout (SIMPL-12206) and the retention period (SIMPL-10115, SIMPL-24269) in the test stack? Until there is an answer, those scenarios stay `@wip`.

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

Assumptions behind these fixes:
- **SR-09:** the reviewer's question 3 is still open. I followed the text of D8: "if none needs to run, the request goes to IN_REVIEW". So the scenario now expects the submit to answer 200 and the request to reach IN_REVIEW.
- **SR-05:** the three UI scenarios keep the Keycloak login part, tagged `@D66`. Each now has its own `@manual @D66` scenario for the external provider part. `run.sh api` already leaves `@manual` scenarios out.
- **SR-06:** SIMPL-268/AC1 to AC3 and SIMPL-5594/AC2 have no scenario now. COVERAGE.md gives "Not built (D78)" as the reason.
- **SR-19:** removing the tag left SIMPL-22405/AC11 without a scenario. I gave the PATCH row its own Examples block, which carries that criterion.
- **SR-15:** the attribute provider failure cases are an unreachable provider (503), and the provider answering 400 or 404 (that same status). In each, the request stays IN_REVIEW and has no participantId.

**Dry-run result:** `behave --dry-run` passes: 111 features, 739 scenarios, 3796 steps, 0 undefined steps.
- `check_tags` and `check_stubs` pass, and every Python file compiles.
- The work folder contains no em or en dashes.
- COVERAGE.md was regenerated: 531 live criteria, 503 with a scenario, 28 with a stated reason, none with a missing reason.
