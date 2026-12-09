# Suite review

## 1. In short

- **Scenarios reviewed:** 427 (scenario outlines counted once), in 22 feature files. I read the API features, the step library (`api_steps.py`), `domain.py` and `stubs.py` in full. For the UI features (Gherkin only, skipped until step 60) I checked the tags and quoted texts. I also read the decisions (full text in `decisions.json`), `CORRECTIONS.md`, the published OpenAPI and the cited stories.
- **Dry run:** `behave --dry-run` parses every feature and finds no undefined steps.
- **Findings: 31.** 7 blockers, 13 major, 11 minor.
- **By kind:** misreading 5, over-assertion 6, under-assertion 8, proof that cannot work 4, fragile 5, traceability 1, gaps 2.

## 2. Findings

| Id | Sev | Kind | Scenario | Decision / criterion | What is wrong | Check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | misreading | business_log.feature:17 "A status change by a user..."; :28 "...by the evaluation engine..."; expiry.feature:39 "The expiry is logged..." | D29 (build: operation names as spec, lower case); SIMPL-32181 AC2, AC3 | The spec name is `ONBOARDING_REQUEST_STATUS_CHANGE`, so `onboarding_request_status_change` in lower case. The step searches for `onboarding_request_status_changed`, which a build that follows the spec never writes. COVERAGE contradiction 13 says the operation names are not fixed, but D29 fixes them. | Match the operation value exactly: `onboarding_request_status_change`. |
| SR-02 | blocker | misreading | reference_data.feature:30 "The T2IAA_M user changes a status label..." (also the label clean-up in environment.py) | D28, D36 (build: setLabel as published) | The published setLabel takes `label` as a required query parameter and answers 204 with no body. The scenario sends a JSON body and expects 200 with `label` in the body. A correct build answers 400. | PATCH `?label=...`, expect 204, then check the label with GET /onboardingStatus. Restore the label the same way. |
| SR-03 | blocker | misreading | requests_read_update.feature:158 "The NOTARY updates the expiration timeframe, its unit and the credential id" | D18 (confirmed): credentialId is accepted only on APPROVED, 409 otherwise | The scenario sets credentialId on an IN_PROGRESS request and expects 200. No scenario checks the 409. | Split it. Timeframe on IN_PROGRESS gives 200. credentialId on APPROVED gives 200. credentialId on IN_PROGRESS gives 409 and nothing is stored. |
| SR-04 | blocker | over-assertion | notifications.feature:27, :35, :47, :56, :64 (applicant e-mails) | D20 | D20 fixes a subject pattern only for the NOTARY e-mail. The step requires the applicant's subject to contain the organisation name. A correct build with a different subject fails. | Match by recipient plus the run id or request id in the body. Check the organisation name, status label and cause in the body. |
| SR-05 | blocker | over-assertion | business_log.feature:17, :28; expiry.feature:39 (step `log_change`) | D29 | The step requires the old status to appear in the line before the new one. Key order in JSON is not fixed. | Parse the JSON and check that one value equals the old status and another equals the new status, in any order. |
| SR-06 | blocker | over-assertion | validation_rules.feature:60, :125, :213 ("The type of a presence / content check / composite rule cannot be changed") | SIMPL-10510 AC5, SIMPL-6364 AC5, SIMPL-8499 AC6 | Only SIMPL-20251 (eIDAS rules) quotes "The rule type cannot be modified". These three criteria require only 400. | Check 400 and the problem format. At :125 and :213, add a GET that shows the rule is unchanged. |
| SR-07 | blocker | misreading | rule_evaluation.feature:267 "Re-running rules is possible only for a request in review" | D7, D5 (confirmed): wrong status gives 409 invalidState | CORRECTIONS keeps 400 only for submit, approve, reject and requestRevision. evaluateFaultRules is not on that list. A build that follows D7 answers 409 and fails. | Expect 409, or get an owner answer first (Q2). |
| SR-08 | major | over-assertion | expiry.feature:9 (cause contains "inactivity"); expiry.feature:29 (e-mail contains "REJECTED" and "inactivity") | D12 (settled), D20 | D12 only *suggests* "Closed due to inactivity" (upstream uses "Request expired"). It also says the expiry e-mail follows the upstream template "until owners fix AC6". A build that follows upstream fails both checks. | Check that rejectionCause is non-empty. In the e-mail, check the recipient and the organisation, and that the body carries the stored rejectionCause. Raise Q4. |
| SR-09 | major | over-assertion | business_log.feature:18 (log contains "notary1") | D29, SIMPL-32181 AC2 ("identifier of the user") | The identifier may be the Keycloak sub rather than the username. | Accept either sub or username, as the step "names the applicant account" already does. |
| SR-10 | major | misreading | templates.feature:66 "deletes an unused template" (GET afterwards gives 204) | D5 and D21 (confirmed) say 404; CORRECTIONS says 204 | The decisions and CORRECTIONS disagree. The scenario follows CORRECTIONS, so a build that follows D5 and D21 fails. | Owner question Q3. Until it is answered, accept 204 or 404 and check that the template is gone from the list. |
| SR-11 | major | under-assertion | templates.feature:346 "A document template that a rule uses cannot be removed" | D5, D21: 409 resourceInUse | The scenario also accepts 422, so a build that breaks D21 passes. | Expect 409, or get Q3 answered. |
| SR-12 | major | proof that cannot work | requests_read_update.feature:17 and :280 ("...same detail") | D6 | The detail text is compared for two different ids. A detail that names the requested id will always differ, yet still reveals nothing. | Compare type, title and detail with the id masked. Raise Q6. |
| SR-13 | major | fragile | requests_create.feature:163 "A management user cannot create a request"; auth_roles.feature:174 | D14, D26, E2 (gateway route table) | Authority-realm users call `/onboardingManagementApi/tier1/v2/...`. Whether that route exists is not known, so the answer may be 404. auth_roles.feature:212 accepts 403 or 404 for the same pattern. | Accept 403 or 404, keep "nothing stored", and raise Q8. |
| SR-14 | major | proof that cannot work | eidas.feature:145 "CONTAINS is case-sensitive" | D24 | The value is `{EIDAS.PART_OTHER_CASE}x`. The trailing "x" alone makes it fail to match, so a case-insensitive build also gives REJECTED. When the value has no letters, the value is just "x". | Use the swapped-case substring with no suffix. Fail the Given step when the value has no letters. |
| SR-15 | major | under-assertion | business_log.feature:7, :17 ("names the actor USER") | D29, SIMPL-32181 | The check is a substring "user" anywhere in the line, which key names such as `actorUsername` satisfy. | Require a JSON value equal to "USER" (and to "SYSTEM" in the SYSTEM checks). |
| SR-16 | major | under-assertion | lifecycle.feature:62 "The NOTARY approves..."; rule_evaluation.feature:33 (automatic approval) | D17 (build: IdP create and SAP assign) | Only "participantId present" is checked. A build that skips the Security Attributes Provider, or invents a participantId, passes. | Check the WireMock journal: POST participants with this organisation, and the identity-attribute assignment with the request's codes. |
| SR-17 | major | proof that cannot work | health.feature:9, :13, :20, :29 (store_down) | D30 (settled to upstream actuator), D55 dropped | These scenarios need a backend that starts and serves requests without its database. No live decision requires that. An upstream-like Spring Boot backend with Liquibase does not start without a database. | Mark them @wip until Q9 is answered, or have the environment check that the backend is running before the scenarios assert anything. |
| SR-18 | major | over-assertion | errors_and_format.feature:126; mime_types.feature:86 | D4; CORRECTIONS (unsupported value gives 422) | The MimeType schema has no required fields. A missing value may be treated as unsupported (422 published, 415 upstream). | Accept 400 or 422 for create. Raise Q10. |
| SR-19 | major | proof that cannot work | notifications.feature:86 "The applicant gets no e-mail when the request is only submitted" | D20 | "No e-mail" is proven only for subjects that contain the organisation name. If the applicant subjects do not contain it (SR-04), the check passes trivially. | Look for any e-mail to the applicant that carries the run id. |
| SR-20 | major | gap | (none) | D11: decoded size 1 byte to 10 MiB, 413 above | No scenario covers more than 10 MiB (413) or empty content. COVERAGE gives no reason. | Add uploads of 10 MiB + 1 byte (413, nothing stored), 0 bytes (400) and exactly 10 MiB (200). |
| SR-21 | minor | under-assertion | lifecycle.feature:15 | SIMPL-7924 AC1, D7 | The submit answer may be IN_REVIEW, but the next line requires EVALUATING. The two lines are inconsistent. | Require EVALUATING in the submit answer. |
| SR-22 | minor | fragile | comments.feature:49 (then "comments has 0 items") | D25 | `as_list` fails when the build leaves out an empty `comments` array. | Treat an absent field as empty. |
| SR-23 | minor | fragile | requests_read_update.feature:107 (sort, newest first) | D34 (tag) | No decision fixes sorting. Timestamps are compared as strings, which goes wrong when the number of fraction digits differs. | Parse the dates. Tag the scenario with the OpenAPI sort parameter instead of D34. |
| SR-24 | minor | traceability | validation_rules.feature:382 (@D13 on a rule delete); templates.feature:388 (@D73, dropped); comments.feature:110 (@D25 on a length limit from the OpenAPI); errors_and_format.feature:84 (@D14 on server-owned fields) | Various | Each tag names a decision that does not fix what the scenario checks. | Retag: D52/D8, the OpenAPI maxLength, and D6. |
| SR-25 | minor | under-assertion | documents.feature:142, :157 (requested document slot) | D10: the new slot is mandatory, hasContent false | `mandatory` is never checked. | Check `mandatory` is true, or that submitting with the slot empty gives 400 'Missing mandatory documents'. |
| SR-26 | minor | under-assertion | business_log.feature:41, :54 (deletion logs) | SIMPL-31516 AC1, AC2 (creation date) | `CREATED` is remembered but never checked. | Check that the date part of creationTimestamp appears in the line. |
| SR-27 | minor | gap | (none) | D22 (timeout or 400 without errors gives FAULT); D24 (multi-valued attribute: first value); D10 (no change during EVALUATING); D26 (401 without a token on participantTypes and version) | No scenario covers these, and COVERAGE gives no reason. | Add a slow-fault stub above 10 s, a 400 answer without `errors`, an upload or comment during EVALUATING (409), and anonymous GET /participantTypes (once Q8 is answered). |
| SR-28 | minor | under-assertion | notifications.feature:75 (HTML-escaped values) | D20 | The check passes when the e-mail has no HTML part. | Require that an HTML part exists, or check the escaped form explicitly. |
| SR-29 | minor | fragile | expiry.feature (all) | E6 | The 180 s EXPIRY_WAIT works only if the build's test interval is shorter. No value is fixed. COVERAGE notes this. | Get a fixed value into the build profile (COVERAGE question 1). |
| SR-30 | minor | fragile | reference_data.feature:17 (fixed labels) | D28 | The labels stay correct only if an earlier run's label clean-up worked, and SR-02 breaks that clean-up. | Restore labels before the check, or compare by value. |
| SR-31 | minor | under-assertion | errors_and_format.feature:84 (server-owned properties) | D6 | Only "not APPROVED" is checked. rejectionCause, participantId and credentialId are never checked. | When the answer is 201, check that those fields are absent or unchanged. |

## 3. Questions for the decisions

1. **D18 vs SIMPL-22405 AC1 and the D36 build line.** May the NOTARY or the owner set credentialId before APPROVED? D18 says 409. AC1 sets no status condition. D36's build line keeps only the "SIMPL-22405 limits".
2. **D5 and D7 (409) vs CORRECTIONS (400).** Which code applies to evaluateFaultRules outside IN_REVIEW, and to PUT identityAttributes on a final request? CORRECTIONS lists only four operations.
3. **D5 and D21 vs CORRECTIONS.** Does GET of an unknown template answer 404 or 204? Does removing a document template that a rule uses answer 409 or 422?
4. **D12 and D20.** Which literal rejectionCause does expiry set? Does the expiry e-mail have to carry the status label and the cause (D20), or follow the upstream template (D12)?
5. **D29.** In status-change logs, is "the identifier of the user" the username or the sub? Please confirm the operation name `onboarding_request_status_change`.
6. **D6.** Is the "same detail text" rule met when the detail names the requested id?
7. **D20.** Are the applicant e-mail subjects free? D20 binds only the NOTARY subject.
8. **E2 vs D26.** What does the gateway answer an authority-realm user on `/tier1/v2` paths? Do D26's rules still hold now that E2 says the component validates nothing: 401 on participantTypes and version, the nosniff and no-store headers, and validation "behind the gateway"?
9. **Store down.** With D55 dropped, must a backend start and answer a 5xx problem when PostgreSQL is unreachable?
10. **createMimeType without a value.** 400 or 422?

## Answers of the test writer (45b)

- SR-01: fixed. SIMPL-32181 names the operation ONBOARDING_REQUEST_STATUS_CHANGE, and the D29 build line says spec names in lower case. The suite now expects exactly `onboarding_request_status_change`.
- SR-02: fixed. setLabel now sends `?label=` as a query parameter and expects 204, then reads the label back with GET. The label clean-up after each scenario uses the same call.
- SR-03: fixed. The scenario now runs on an APPROVED request, so it holds under D18. I did not add the 409 case: the D36 build line keeps only the SIMPL-22405 limits, which set no status condition. This is now a question in COVERAGE.md.
- SR-04: fixed. Applicant e-mails are matched by recipient and run id. The organisation, status label and cause are checked in the body, not the subject.
- SR-05: fixed. The log line is parsed as JSON. The operation, old status and new status must each be a value, in any key order.
- SR-06: fixed. The three rule-type changes now check 400 and the problem format. The content and composite cases also read the rule back to show its type is unchanged.
- SR-07: fixed. The scenario accepts 400 or 409 and checks the status did not change. D7 says 409, but the published OpenAPI has no 409 for evaluateFaultRules, so this is a COVERAGE question.
- SR-08: fixed. Expiry now checks only that a rejection cause is set. The expiry e-mail is checked for recipient and organisation only, because D12 keeps the upstream e-mail template.
- SR-09: fixed. The user can be named by Keycloak sub or by username.
- SR-10: fixed. The check after deleting a template accepts 204 or 404, and the template must be gone from the list.
- SR-11: fixed. The scenario expects 409 only, per D21 and D5.
- SR-12: fixed. The problem type, title and detail are compared with every id masked.
- SR-13: fixed. Both scenarios accept 403 or 404 and still prove nothing was stored.
- SR-14: fixed. The case check uses the swapped-case substring with no suffix. A new Given step fails when the eIDAS value has no letters.
- SR-15: fixed. The actor must be a JSON value equal to USER or SYSTEM.
- SR-16: fixed for the Identity Provider: both approval scenarios now require exactly one participant creation for the request's organisation in the stub journal. The Security Attributes Provider part is rejected: there is no contract for it in the inputs, so its path and body are not fixed.
- SR-17: rejected. Line 23 of the build profile (`build.yaml`) provides the store-down backend (api_store_down on 8399, "stack.sh store-down-up"), and D30 expects readiness to fail when the database is unreachable. As a cheap guard, a @store_down scenario now fails at the start with a clear message when that backend is not running.
- SR-18: fixed. Both MIME type cases accept 400 or 422.
- SR-19: fixed. "No e-mail" now means no e-mail at all to the applicant that carries the run id.
- SR-20: fixed. Added uploads of exactly 10 MiB (200), 10 MiB plus 1 byte (413, nothing stored) and 0 bytes (400, nothing stored).
- SR-21: fixed. The submit answer must be EVALUATING.
- SR-22: fixed. A missing array now counts as empty.
- SR-23: fixed. Sorting compares parsed dates. The tag is now @D36, since the sort parameter comes from the published contract.
- SR-24: fixed. The rule delete is retagged @D52, the dropped @D73 tag is removed, the comment length limit is retagged @D36 (published maxLength), and the server-owned fields scenario is retagged @D6.
- SR-25: fixed. A requested slot must have `mandatory` true.
- SR-26: fixed. Both deletion logs must contain the creation date.
- SR-27: fixed in part. Added a validator timeout above 10 s and a 400 without errors (both must end FAULT), plus a 409 for upload and comment during EVALUATING. Not added, with the reasons in COVERAGE.md: the anonymous `/participantTypes` check waits on the gateway question, and a multi-valued eIDAS attribute cannot be set up from the suite.
- SR-28: fixed. The e-mail must have an HTML part, and the value must appear in escaped form.
- SR-29: rejected. E6 names the test override for the expiry interval, but the value belongs in the build profile, not the suite. It stays as COVERAGE question 1.
- SR-30: fixed. The fixed-labels scenario first resets all five labels to the D28 values.
- SR-31: fixed. When the create answers 201, rejectionCause, participantId and credentialId must be absent or null.

Dry run: `behave --dry-run` parses all 24 features with no undefined steps (431 scenarios, 482 after outline expansion). `./run.sh dry-run` exits 0. The coverage check reports no problems: 531 live criteria, 488 covered by a runnable scenario, 37 only by @wip ones, 6 not covered. The stub fixtures match the contracts, and no em or en dashes remain in any file.
