# Suite review

## 1. In short

- **Scenarios reviewed:** 539 (799 with outline rows expanded). I read all 291 API and store-down scenarios (551 rows) in full, together with the step library, the support code and the load test. I checked the 248 UI scenarios by search, because they are skipped until step 60. `behave --dry-run` reports 0 undefined steps.
- **Findings:** 29 in total: 9 blocker, 6 major, 14 minor.
- **Findings per kind:**
  - Over-assertion: 6
  - Misreading: 6
  - Under-assertion: 8
  - Proof that cannot work: 2
  - Fragile: 5
  - Traceability: 1
  - Gaps: 1

## 2. Findings

| Id | Severity | Kind | Scenario | Decision or criterion | What is wrong | What the scenario should check instead |
|---|---|---|---|---|---|---|
| SR-01 | blocker | over-assertion | `03_validation_rules.feature:280`, `:294`, `:309`, `:321`, and the step "the T2IAA_M has an eIDAS rule ... catalogue attribute" in `setup_steps.py` | D24, D1, SIMPL-20251/AC1-AC3 | These bodies send `"eidasAttribute": "<uuid>"` as a bare string. The OpenAPI (binding for wire format by D1 and D24) defines `eidasAttribute` as an `EidasAttribute` object `{id}`. A correct build answers 400, so 280, 294 and 309 fail. In 321, the rows for unknown attribute, unknown condition and lower-case condition pass on the shape error, whatever the build does with the field itself. | Send `{"eidasAttribute": {"id": "{EIDAS_ATTR}"}}`, as `setup_steps.eidas_rule` already does. |
| SR-02 | blocker | over-assertion | `04_create_request.feature:9` (line 17), `:44` (line 55), `:59` "An unknown template id in the body is ignored" | D14, D1 | The scenarios assert `onboardingTemplate.id`. In both OpenAPI files the request's `onboardingTemplate` is `OnboardingTemplateData`, which has only `applicationInstructions`. No decision adds an id. A correct build fails, and scenario 59 has no other proof. | Prove the template was used through what it copies: the document slots "Main document" and "Extra document", expirationTimeframe 1000 with unit YEAR, and `onboardingTemplate.applicationInstructions` equal to the CONSUMER template's text. |
| SR-03 | blocker | misreading | `05_read_and_list.feature:23`, row "upload" | D5 steps 6 and 7, D6 | applicant2 sends a random slot id in the body. D5 answers an unknown id inside the body with 400 at step 6, before the 404 of step 7. A build that follows D5 answers 400, and the scenario expects 404. | Use R1's real slot `{DOC:R1:Main document}`, so the only failing check is ownership (404). |
| SR-04 | blocker | misreading | `06_documents_and_comments.feature:113` "An unknown document slot answers 404" | D5 step 6, D10 | The unknown slot id is in the PATCH body. D5 says an unknown id inside the body answers 400 invalidInput. D10's 404 is for a path document id (delete). | Expect 400 invalidInput, or keep 404 after the owner answers question Q2. |
| SR-05 | blocker | misreading | `03_validation_rules.feature:240` and `:249` (a used rule is deleted with 204) | D5, D36, SIMPL-24263 | D5 says deleting a validation rule "that is still used gives 409 resourceInUse". D36 lists "deleteValidationRule in-use 400 becomes 409". The OpenAPI defines `used` as "linked to an existing onboarding request". The scenarios follow SIMPL-24263 instead, so a build that follows D5 fails them. | Follow the decision that wins in the hierarchy (409 resourceInUse with the request untouched), or wait for Q1. |
| SR-06 | blocker | misreading | `14_business_logs.feature:48` "Account deletion logs the account ..." | D13, D29 | D13 says the deletion job logs `applicant_account_deleted`. D29 says jobs log with actorType SYSTEM and no actorUsername. The scenario requires actorUsername = U1, yet the same scenario expects actor SYSTEM for the job's `onboarding_request_deleted` line. | Look for `applicant_account_deleted` with actorType SYSTEM since the noted time, and no actorUsername. |
| SR-07 | blocker | over-assertion | `01_templates.feature:121` "Empty or blank application instructions are stored as absent" | D21, SIMPL-18235/AC2, AC4 | D21 fixes only that the **request** response omits `onboardingTemplate.applicationInstructions`. On the template response the AC says "property is empty". A correct build that returns null or "" fails the strict "absent" check. | On the template response, use "absent or null" (or empty). Keep the strict absence check on the request (`05:150`). |
| SR-08 | blocker | over-assertion | `17_health_and_metrics.feature:15` "Metrics carry request rate, errors and duration" | Q8, E5 | The step requires Prometheus text: the literal "participantTypes", a `_count` or `_total` suffix, and a `status=`/`outcome=` label. Q8 does not fix the format. A correct build with a JSON metrics endpoint (for example Spring actuator) fails. | Accept any format that exposes per-operation counts, errors and durations, or wait for the owner to fix the format (Q7). |
| SR-09 | blocker | over-assertion | `14_business_logs.feature:9` "... with the D29 fields" (`logs.is_business_logger`) | D29 | The logger name must sit under one of the keys logger, logger_name, loggerName or logName. D29 fixes the value 'business', not the JSON key. Spring Boot's ECS structured logging writes `log.logger`, so a correct build fails. | Accept any key, nested or dotted, whose value is 'business', or wait for the owner to fix the key (Q7). |
| SR-10 | major | over-assertion | `store_down/store_down.feature`: all 4 scenarios that expect 503 | D23, D5 step 10, D30 | D23 names the dependencies that answer 503 and the database is not among them. D5 also allows 500 internalError. A build that answers 500 internalError with a clean problem document follows the decisions. | Accept 500 internalError or 503 dependencyUnavailable, or wait for Q4. |
| SR-11 | major | proof that cannot work | Every content check evaluation: `08_evaluation.feature:58`, `:68`, `:79`, `:89`, `:105`, `:115`, `:184`, `:216` | D22, E5, E6 | The default `VALIDATION_URI_BASE` is `https://localhost/validation`, which means port 443 over TLS. E5 puts WireMock on 8090 and E6 says only "host 'localhost' is on the allow list". From inside the component, https://localhost:443 reaches no stub unless the build adds a TLS proxy that no decision asks for. On a correct build every call ends FAULT, so the SUCCESS and REJECTED rows fail. | Wait for the owner to say how an https URI on host localhost reaches the stub (Q6). Then set `VALIDATION_URI_BASE` to that and say so in the README. |
| SR-12 | major | misreading | `04_create_request.feature:44` "Ignored body members do not change the request" | D14, D31, D6 | The body sends `applicant.username` and `applicant.password`. The tier1 `Applicant` schema defines only firstName, lastName and email. D31 answers undefined properties with 400, and D6 says the password "is never accepted". D14 says applicant is ignored. A strict build can answer 400 here. | Send only schema-defined applicant members to prove "ignored". Test the password case once Q5 is answered. |
| SR-13 | major | under-assertion | `08_evaluation.feature:196` "When every execution is SUCCESS and nothing changed, a resubmit goes straight to IN_REVIEW" | D8, SIMPL-10820/AC3 | The scenario notes the execution start but never compares it. A build that re-runs every rule, or passes through EVALUATING, passes. | Assert that the execution start of P1 is unchanged. |
| SR-14 | major | under-assertion | `15_dependencies.feature:74` "An invalid eIDAS document from the provider ..." | D18 | D18 fixes 503 dependencyUnavailable. The scenario accepts any 5xx. | Expect problem "dependencyUnavailable" with status 503. |
| SR-15 | major | misreading, traceability | UI scenarios that copy overridden criterion text (see the list after this table) | D18, D28, D34, D35 | These scenarios are skipped now. Once step 60 binds them, a correct UI fails, because the decisions drop or change exactly these texts. | Rewrite these UI outcomes to the decided texts and items: 'Applicant email', the D28 labels, no CSR or credential link, no decider name. Tag them with the deciding decisions. |
| SR-16 | minor | fragile | `support/problem.py` LEAK_PATTERNS, used by every problem check | D4 | The SQL pattern `(select\|insert\|update\|delete)\b.+\b(from\|into\|set\|where)` runs on the whole body, `detail` included. A legitimate detail such as "cannot delete the mime type from ..." or "update ... set" fails a correct build. | Match SQL only in clear forms (for example `SELECT .* FROM`, in upper case or with SQL punctuation), or leave `detail` out of the SQL check. |
| SR-17 | minor | under-assertion | `04_create_request.feature:147` "A participant type without a template" | D14, D4 | D14 fixes 400 invalidInput, and D4 says tests compare the type exactly. The scenario also accepts preconditionNotMet. | Expect only "invalidInput". |
| SR-18 | minor | proof that cannot work | `01_templates.feature:321`, row "missing description"; `04_create_request.feature:107`, row "organisation missing" | D21, D14 | "Nothing stored" is proven by a filter on a name the body does not carry, so the check always passes. | Give these rows a marker that can be searched (a unique contactEmail filtered with `email=`, or a template list compared before and after). |
| SR-19 | minor | fragile | `05_read_and_list.feature:129` "Sorting by creation time, newest first" | D16 | R1 and R2 are created back to back. With second precision their creationTimestamp can be equal, which makes the order undefined. | Wait just over 1 s between the two creations. |
| SR-20 | minor | fragile | `08_evaluation.feature:175` "... runs again on resubmit" (step "ran again") | D8 | The step compares executionStart values. Two runs in the same second may carry equal values. | Wait 1.1 s before the resubmit, as the timestamp step does. |
| SR-21 | minor | under-assertion | `03_validation_rules.feature:340` "reads the eIDAS attribute catalogue" | SIMPL-20637/AC1 | The AC requires uri, friendlyName, humanReadableName, personType and category. The scenario omits humanReadableName and category. | Check all five fields. |
| SR-22 | minor | under-assertion | `13_notifications.feature:84` (escaping), `:11` (recipients) | D20, D25 | The escaping check looks only at the HTML part, so a text-only e-mail passes trivially. No scenario proves that users without the NOTARY role (manager1, other1) receive no review e-mail. | Check that the text part shows the organisation name as sent. Assert that the review mail does not go to manager1. |
| SR-23 | minor | under-assertion | `10_update_request.feature:151` "Server-owned properties cannot be written through PATCH" | D31 | `status` is not in `UpdateOnboardingRequest`, so D31 fixes 400. The scenario never checks the response. | Expect problem "invalidInput" with status 400, and the status still IN_REVIEW. |
| SR-24 | minor | fragile | `00:88`, `01:88`, `02:66`, `03:261`, `09:57` (GET and DELETE sent "with the body") | D5, D31 | These send a JSON body on GET and DELETE. A strict build may answer 400 (body not allowed) at step 6, before the expected 404. | Send no body for GET and DELETE rows. |
| SR-25 | minor | traceability | `06_documents_and_comments.feature:69` "An upload that sends its own mime type" | D11, D31 | The comment says `mimeType` is an unknown property. `UploadDocumentRequest` (allOf Document) does define `mimeType`. The 400 comes from a string where the schema wants an object. | Fix the reason, and drop the D31 tag or test a truly undefined property. |
| SR-26 | minor | under-assertion | `load/locustfile.py`, `run.sh load` | Q1 | Q1 measures with "stubs answering in 100 ms". The load run leaves WireMock at no delay, so p95 for create, approve and fetchEidasAttributes is optimistic. | Add a 100 ms global delay to the stubs for the load run, and remove it afterwards. |
| SR-27 | minor | fragile | Every Background "the CONSUMER template has the standard content" (`domain.ensure_template`, `clear_rules`) | D5, D21 | All scenarios share and rewrite the CONSUMER template. One failed cleanup leaves a request that uses a rule. Under D5, that rule's deletion then answers 409, and every later Background fails in cascade. | Make `clear_rules` tolerate 409 and report it once, or give each scenario its own template on a free participant type where possible. |
| SR-28 | minor | gaps | (none) | D12, D10, D26, D16, D11, D13, D17, D14, D23 | These decided points have no scenario, and COVERAGE.md gives no reason: (1) uploads and comments do not restart the expiry clock (D12); (2) EVALUATING allows no change by anyone (D10; the 12 s validation stub can hold it there); (3) a validly signed token with the wrong audience or issuer, and a client-credentials token, are refused (D26); (4) `size=101` on GET /mimeTypes (D16); (5) a slot of another type accepts any bytes, and a real PNG is accepted (D11); (6) the applicant deletes in EVALUATING (D13); (7) the participant is reused through the reference (D17); (8) a failed role assignment removes the request and answers 503 (D14); (9) operations with no dependency keep working while one is down (D23). | Add scenarios, or give a reason in COVERAGE.md. |
| SR-29 | minor | under-assertion | `12_eidas.feature:47`, `:59` | D4, SIMPL-20596/AC3, AC6 | The scenarios accept two problem types because no decision fixes one. D4 wants an exact type. | Fix the type after Q8. |

**UI scenarios in SR-15:**
- `ui/SIMPL-4637.feature` AC1 and AC2: CSR link, credential download link, "Dataspace Authority username that manages". These are dropped by D18 and D35. The AC2 scenario is tagged only @D25.
- `ui/SIMPL-273.feature` and `ui/SIMPL-274.feature`: heading "Requester Email" (renamed by D34) and the label "accepted" (retired by D28).
- `ui/SIMPL-276.feature` and `ui/SIMPL-277.feature`: "requester email" (D34).
- `ui/SIMPL-264.feature`: "name and role of the approving authority user" (dropped by D35).
- `ui/SIMPL-4699.feature`: "username ... who rejected" (dropped by D35). Its scenario carries no D35 tag.

## 3. Questions for the decisions

1. **D5 vs SIMPL-24263 (rule deletion).** May a rule that existing requests have snapshotted be deleted (204, snapshot kept, as SIMPL-24263 and D8 suggest)? Or does D5 "still used gives 409 resourceInUse" apply? What does "used" mean when rules are snapshots?
2. **D5 vs D10 and the OpenAPI (upload slot).** An unknown slot id in the upload body: 400 invalidInput (D5 step 6, an unknown id inside the body) or 404 (the OpenAPI lists 404 for uploadDocument)?
3. **D13 and D29 (account deletion log).** Is `applicant_account_deleted` written by the job (actorType SYSTEM, no username) or for the calling user? If SYSTEM, which field identifies the deleted account without breaking the D29 privacy rules?
4. **D23 and D5 (database down).** When PostgreSQL is unreachable, is the answer 503 dependencyUnavailable or 500 internalError?
5. **D14, D31 and D6 (applicant members).** In the create body, are `applicant` members the tier1 schema does not define (username, password) ignored with the rest of `applicant` (D14)? Or do they answer 400 (D31, D6 "never accepted")?
6. **E5 and E6 (validation stub).** How does a validationUri with https and host 'localhost' reach the WireMock validation stub on 8090, without TLS, from inside the component? Which port and which certificate?
7. **Q8 and D29 (formats).** What is the metrics format on the management port (Prometheus text or JSON)? Under which JSON key does the logger name 'business' sit?
8. **D21 (template instructions).** On the template response, are empty instructions absent, null or ""?
9. **SIMPL-20596/AC3 and AC6 (eIDAS reads).** Reading eIDAS attributes before any fetch, or on a document that is not EIDAS: which problem type, preconditionNotMet or invalidInput?

## Answers of the test writer (45b)

I fixed 27 of the 29 review findings and rejected 2 (SR-11 and SR-18's 04 row). The dry run is clean. One judgement call to check is SR-05: I fixed only the single DELETE and kept the bulk-PUT scenario as SIMPL-24263/AC2 has it.

- SR-01: fixed. `eidasAttribute` is now sent as `{"id": ...}` in the four scenarios and in the setup step.
- SR-02: fixed. The scenarios now prove which template was used through its copied document slots and its `onboardingTemplate.applicationInstructions`, not through `onboardingTemplate.id`.
- SR-03: fixed. The upload row now uses R1's real slot, so the only failing check is ownership (404).
- SR-04: fixed. The scenario now accepts 400 invalidInput or 404 resourceNotFound, because D5 step 6 and the OpenAPI disagree and no decision settles it. It also checks that nothing was stored.
- SR-05: fixed in part:
  - The single DELETE of a rule a request uses now expects 409 resourceInUse and checks the rule is still listed (D5, and D36 "deleteValidationRule in-use 400 becomes 409").
  - The bulk PUT scenario (`03:249`) stays as it was. D36's 409 list does not include updateValidationRules, so SIMPL-24263/AC2 still decides it.
- SR-06: fixed. The scenario now expects `applicant_account_deleted` with actorType SYSTEM and no actorUsername.
- SR-07: fixed. On the template response, empty instructions may be absent, null or empty.
- SR-08: fixed. The metrics check now accepts Prometheus text or a JSON metrics endpoint.
- SR-09: fixed. Any key, nested or dotted, whose value is 'business' counts as the logger name.
- SR-10: fixed. The store-down scenarios accept 503 dependencyUnavailable or 500 internalError.
- SR-11: rejected, because E6 decides that the validation stub's host is 'localhost' and is on the allow list in the test environment. Making that https URI reach the stub is the stack's job. The URI is configurable through `VALIDATION_URI_BASE`, and the README now says so.
- SR-12: fixed. The ignored `applicant` member now sends only fields the schema defines.
- SR-13: fixed. The scenario now asserts that the rule's execution start is unchanged.
- SR-14: fixed. The scenario expects 503 dependencyUnavailable and carries @D18.
- SR-15: fixed:
  - The UI generator now applies the D18, D28, D34 and D35 texts and tags.
  - SIMPL-4637/AC2 is retired, with D18 as the reason, and the UI features are regenerated.
- SR-16: fixed. The leak check now matches only clear upper-case SQL.
- SR-17: fixed. The scenario expects invalidInput only.
- SR-18: fixed for `01_templates.feature`, which now checks that no template exists for the free participant type. For `04_create_request.feature`, rejected, because the reviewer's suggested proof cannot work: D34 makes the `email` filter match the applicant's e-mail, not `contactEmail`. That row instead compares applicant1's list of requests before and after.
- SR-19: fixed. The scenario waits more than a second between the two creations.
- SR-20: fixed. Noting the execution start now waits 1.1 s.
- SR-21: fixed. The catalogue check now covers all five fields.
- SR-22: fixed. The text part must show the organisation name as sent, and manager1 and other1 get no review e-mail.
- SR-23: fixed. The scenario expects 400 invalidInput and the status still IN_REVIEW.
- SR-24: fixed. GET and DELETE are now sent without a body.
- SR-25: fixed. I corrected the comment and dropped the @D31 tag.
- SR-26: fixed. The load test sets a 100 ms delay on all stubs during the run and resets it after.
- SR-27: fixed. Rule cleanup falls back to the bulk PUT when a rule is still in use.
- SR-28: fixed:
  - Four new scenarios: nobody may comment while EVALUATING, the applicant deletes while EVALUATING, `size=0` and `size=101` on GET /mimeTypes, and operations keep working while the Identity Provider is down.
  - The other five points have reasons in `COVERAGE.md`.
- SR-29: fixed. Both scenarios expect preconditionNotMet (D5 step 9).

**Dry run:** 82 features, 803 scenarios once outline rows are expanded (542 before), 3546 steps, 0 undefined. The coverage check reports 0 tag errors and no criterion without a reason.
