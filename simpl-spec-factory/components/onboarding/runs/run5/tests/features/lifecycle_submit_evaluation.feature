Feature: The applicant submits; the rules are evaluated; the NOTARY retries failed rules
  Submit answers 200 with the full request (D9, also where criteria say 204). With rule executions to run
  the request goes to EVALUATING, else to IN_REVIEW (D7, D8). The evaluation ends, first match wins:
  a required rule REJECTED -> IN_PROGRESS; a FAULT -> IN_REVIEW; all SUCCESS with a forApproval rule ->
  APPROVED; otherwise IN_REVIEW (D8 as settled). The validator is called as POST {validationUri}/v1/validate
  with a client-credentials token of onboarding-sa: 204 SUCCESS, 400 with errors REJECTED, anything else
  or a timeout of 10 s FAULT (D22 as confirmed). Every validator lives at its own per-scenario path.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ submit without rules (SIMPL-10821)

  @AC_SIMPL-10821_AC1 @D9 @D7 @D28
  Scenario: Submitting a request without rules moves it to IN_REVIEW and answers 200 with the request
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "status.value" is "IN_REVIEW"
    And the response field "status.label" is "in review" ignoring case
    And the response field "organization" is "{R1.organization}"
    And the request "R1" has the status "IN_REVIEW"

  @AC_SIMPL-7924_AC3 @AC_SIMPL-10821_AC2 @AC_SIMPL-10820_AC4 @D7 @negative
  Scenario Outline: Submitting a request in <status> answers 400 "Operation not permitted"
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" submits "R1"
    Then the response is a problem "operationNotPermitted" with status 400
    And the problem detail contains "Operation not permitted"
    And the request "R1" has the status "<status>"

    Examples:
      | status     |
      | EVALUATING |
      | IN_REVIEW  |
      | APPROVED   |
      | REJECTED   |

  @D9 @D5 @negative
  Scenario: Submitting without every mandatory document answers 400 "Missing mandatory documents"
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" submits "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Missing mandatory documents"
    And the request "R1" has the status "IN_PROGRESS"

  @D6 @OWASP-02 @negative
  Scenario: An applicant cannot submit a request of another applicant
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant2" submits "R1"
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R1" has the status "IN_PROGRESS"

  @D26 @E2 @negative
  Scenario: The NOTARY cannot submit for the applicant
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "notary1" submits "R1"
    Then the gateway refuses the call with status 403
    And the request "R1" has the status "IN_PROGRESS"

  # ------------------------------------------------------------------ submit with rules (SIMPL-7924)

  @AC_SIMPL-7924_AC1 @D9 @D8 @D22
  Scenario: Submitting a request with a content rule moves it to EVALUATING, then to IN_REVIEW
    Given the validation service answers "SUCCESS" for "ok" after 4000 ms
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "SUCCESS"
    And the validation service received 1 call for "ok" since the mark

  @AC_SIMPL-7924_AC2 @D9 @D8
  Scenario: After a revision, submitting with an updated document that has rules moves the request to EVALUATING
    Given the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And "notary1" has requested a revision of "R1"
    And "applicant1" has uploaded the document "Statutes" of "R1"
    And the validation service answers "SUCCESS" for "ok" after 4000 ms
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the validation service received 1 call for "ok" since the mark

  @AC_SIMPL-7924_AC4 @D8
  Scenario: A disabled rule is not copied into a new request and is never evaluated
    Given the validation service answers "SUCCESS" for "on" after 3000 ms
    And the validation service answers "SUCCESS" for "off"
    And the template has a rule "ON"
      """
      {"type": "content", "document": "Statutes", "uri": "on", "required": true}
      """
    And the template has a rule "OFF"
      """
      {"type": "content", "document": "Statutes", "uri": "off", "required": true, "active": false}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response field "status.value" is "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "ON" of "R1" has the execution status "SUCCESS"
    And the request "R1" has no execution of the rule "OFF"
    And the validation service received 0 calls for "off" since the mark

  @D8
  Scenario: A rule whose validity ended before the request was created is not copied into it
    Given the validation service answers "SUCCESS" for "old"
    And the template has a rule "OLD"
      """
      {"type": "content", "document": "Statutes", "uri": "old", "required": true,
       "validSince": "{NOW:-3d}", "validTo": "{NOW:-1d}"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"
    And the request "R1" has no execution of the rule "OLD"
    And the validation service received 0 calls for "old" since the mark

  # ------------------------------------------------------------------ re-submission (SIMPL-10820)

  @AC_SIMPL-10820_AC1 @D8 @D9
  Scenario: After an automatic return for correction, the updated document is evaluated again
    Given the validation service answers "REJECTED" for "c"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "c", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And "applicant1" has uploaded the document "Statutes" of "R1"
    And the validation service answers "SUCCESS" for "c" after 4000 ms
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "SUCCESS"
    And the validation service received 1 call for "c" since the mark

  @AC_SIMPL-10820_AC2 @D8 @D9
  Scenario: A FAULT execution runs again on re-submission; an unchanged REJECTED one does not
    Given the validation service answers "REJECTED" for "req"
    And the validation service answers "FAULT" for "flt"
    And the template has a rule "REQ"
      """
      {"type": "content", "document": "Statutes", "uri": "req", "required": true}
      """
    And the template has a rule "FLT"
      """
      {"type": "content", "document": "Annex", "uri": "flt", "required": false}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has uploaded the document "Annex" of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And the rule "FLT" of "R1" has the execution status "FAULT"
    And the validation service answers "SUCCESS" for "flt" after 4000 ms
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the rule "FLT" of "R1" reaches the execution status "SUCCESS"
    And the request "R1" reaches status "IN_PROGRESS"
    And the rule "REQ" of "R1" has the execution status "REJECTED"
    And the validation service received 1 call for "flt" since the mark
    And the validation service received 0 calls for "req" since the mark

  @AC_SIMPL-10820_AC3 @D8 @D9
  Scenario: Re-submitting with every execution SUCCESS and no document changed goes straight to IN_REVIEW
    Given the validation service answers "SUCCESS" for "ok"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And "notary1" has requested a revision of "R1"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"
    And the validation service received 0 calls for "ok" since the mark

  # ------------------------------------------------------------------ outcome of the evaluation (SIMPL-10611)

  @AC_SIMPL-10611_AC1 @D8
  Scenario: Every rule SUCCESS and none for approval: the request goes to IN_REVIEW
    Given the validation service answers "SUCCESS" for "ok"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true, "forApproval": false}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "SUCCESS"
    And "notary1" reads "R1"
    And the response status is 200

  @AC_SIMPL-10611_AC2 @D8 @D17 @D29
  Scenario: Every rule SUCCESS and one for approval: the request is approved automatically
    Given the validation service answers "SUCCESS" for "ok"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true, "forApproval": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "APPROVED"
    And the request "R1" field "participantId" is present
    And the Identity Provider received 1 participant creation call since the mark
    And the Security Attributes Provider received 1 attribute assignment call since the mark
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "SYSTEM"
    And that business log line shows the move from "EVALUATING" to "APPROVED"

  @AC_SIMPL-10611_AC3 @D8 @D22 @negative
  Scenario Outline: The validator answers <code>: the execution is FAULT and the request goes to IN_REVIEW
    Given the validation service answers status <code> for "v"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "FAULT"

    Examples:
      | code |
      | 500  |
      | 502  |
      | 503  |
      | 200  |

  @AC_SIMPL-10611_AC3 @D8 @D22 @negative
  Scenario: The validator answers 400 without errors: the execution is FAULT, not REJECTED
    Given the validation service answers status 400 without errors for "v"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "FAULT"

  @AC_SIMPL-10611_AC3 @D8 @D22 @negative
  Scenario: The validator answers after more than 10 seconds: the execution is FAULT
    Given the validation service answers "SUCCESS" for "late" after 13000 ms
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "late", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "FAULT"

  @AC_SIMPL-10611_AC4 @D8 @D22
  Scenario: A rule that is not required is REJECTED: the request goes to IN_REVIEW with the validator's remark
    Given the validation service answers "REJECTED" for "nr"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "nr", "required": false}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "REJECTED"
    And the rule execution "C" of "R1" has a remark

  @AC_SIMPL-10611_AC5 @D8 @D7 @D29
  Scenario: A required rule is REJECTED: the request goes back to IN_PROGRESS (temporarily rejected)
    Given the validation service answers "REJECTED" for "rq"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "rq", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And the rule "C" of "R1" has the execution status "REJECTED"
    And the rule execution "C" of "R1" has a remark
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "SYSTEM"
    And that business log line shows the move from "EVALUATING" to "IN_PROGRESS"

  @D8
  Scenario: A required presence check on an empty document is REJECTED and the request goes back to IN_PROGRESS
    Given the template has a presence check rule "P" on "Annex" that is required and not for approval
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And the rule "P" of "R1" has the execution status "REJECTED"

  @D8
  Scenario: A required REJECTED rule wins over a FAULT: the request goes back to IN_PROGRESS
    Given the validation service answers "REJECTED" for "rq"
    And the validation service answers "FAULT" for "ft"
    And the template has a rule "RQ"
      """
      {"type": "content", "document": "Statutes", "uri": "rq", "required": true}
      """
    And the template has a rule "FT"
      """
      {"type": "content", "document": "Statutes", "uri": "ft", "required": false}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"

  @D8
  Scenario Outline: A required composite rule <strategy> with children <first> and <second> sends the request to <target>
    Given the validation service answers "<first>" for "a"
    And the validation service answers "<second>" for "b"
    And the template has a rule "K"
      """
      {"type": "composite", "strategy": "<strategy>", "required": true,
       "children": [{"type": "content", "document": "Statutes", "uri": "a"},
                    {"type": "content", "document": "Statutes", "uri": "b"}]}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "<target>"

    Examples:
      | strategy     | first    | second   | target      |
      | ALL          | SUCCESS  | SUCCESS  | IN_REVIEW   |
      | ALL          | SUCCESS  | REJECTED | IN_PROGRESS |
      | ALL          | FAULT    | REJECTED | IN_PROGRESS |
      | AT_LEAST_ONE | REJECTED | SUCCESS  | IN_REVIEW   |
      | AT_LEAST_ONE | REJECTED | REJECTED | IN_PROGRESS |

  # ------------------------------------------------------------------ the validation call (D22 as confirmed)

  @D22 @AC_SIMPL-7924_AC1
  Scenario: The validation call carries a client-credentials token of onboarding-sa and the document in base64
    Given the validation service answers "SUCCESS" for "tok"
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "tok", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C" of "R1" has the execution status "SUCCESS"
    And the validation call for "tok" carries a client-credentials token of "onboarding-sa"
    And the validation call for "tok" sends the document name and its content in base64

  # ------------------------------------------------------------------ retry of failed rules (SIMPL-6362)

  @AC_SIMPL-6362_AC1 @D7 @D8
  Scenario: The NOTARY retries the FAULT executions: only they run again and the request goes through EVALUATING
    Given the validation service answers "FAULT" for "flt"
    And the validation service answers "SUCCESS" for "fine"
    And the template has a rule "FLT"
      """
      {"type": "content", "document": "Statutes", "uri": "flt", "required": true}
      """
    And the template has a rule "FINE"
      """
      {"type": "content", "document": "Statutes", "uri": "fine", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "FLT" of "R1" has the execution status "FAULT"
    And the validation service answers "SUCCESS" for "flt" after 4000 ms
    And I mark the stub journal
    When "notary1" retries the failed rules of "R1"
    Then the response status is 204
    And the request "R1" has the status "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "FLT" of "R1" has the execution status "SUCCESS"
    And the validation service received 1 call for "flt" since the mark
    And the validation service received 0 calls for "fine" since the mark

  @AC_SIMPL-6362_AC2 @D5 @negative
  Scenario: Retrying when no execution is FAULT answers 400 with the story's message
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" retries the failed rules of "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Validation rule executions in FAULT status not found"
    And the request "R1" has the status "IN_REVIEW"

  # ------------------------------------------------------------------ stuck evaluation job (SIMPL-12206)

  @AC_SIMPL-12206_AC1 @AC_SIMPL-12206_AC2 @D7 @wip
  Scenario: A request stuck in EVALUATING beyond the evaluation timeout goes to IN_REVIEW with FAULT executions
    # wip: the build profile has no short evaluation timeout for tests (only the job interval override, E6),
    # so the job cannot be observed in a test run. Question listed in COVERAGE.md.
    Given the validation service answers "SUCCESS" for "stuck" after 600000 ms
    And the template has a rule "C"
      """
      {"type": "content", "document": "Statutes", "uri": "stuck", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW" within the job wait
    And the rule "C" of "R1" has the execution status "FAULT"
    And every NOTARY gets an e-mail with the subject "{ORG:R1} - Onboarding Request Ready for Review"

  @AC_SIMPL-12206_AC3 @D7 @wip
  Scenario: A failing run of the stuck evaluation job is rolled back and retried on the next run
    # wip: a technical failure of the job cannot be provoked through the API; listed in COVERAGE.md.
    Given "applicant1" has an onboarding request "R1" in status "EVALUATING"
    Then the request "R1" reaches status "IN_REVIEW" within the job wait
