Feature: Rule snapshot and evaluation of an onboarding request (API)
  At creation a request copies the template's enabled and valid rules (snapshot). On submit
  the rules run; when every execution has ended the request moves on by the precedence of
  decision D8: a REJECTED required rule returns it for correction, a FAULT sends it to
  review, all SUCCESS with an auto approval rule and an identity attribute approves it,
  anything else sends it to review.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"},
                     {"name": "Balance", "mandatory": false, "mime": "application/pdf", "type": "UPLOAD"}]}
      """

  # ---- submit without and with rules (SIMPL-10821, SIMPL-7924) -------------------------------

  @AC_SIMPL-10821_AC1 @D7 @D9
  Scenario: Submitting a request without rules moves it straight to IN_REVIEW
    Given applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"
    And the request "R" has status "IN_REVIEW"

  @AC_SIMPL-10821_AC2 @AC_SIMPL-7924_AC3 @AC_SIMPL-10820_AC4 @D5 @D7 @negative
  Scenario Outline: Submitting a request that is not IN_PROGRESS is refused (<status>)
    Given applicant1 has an onboarding request "R" in status "<status>"
    When applicant1 submits "R"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the request "R" has status "<status>"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @AC_SIMPL-7924_AC1 @D7 @D8 @D9
  Scenario: Submitting a request with a rule on an uploaded document moves it to EVALUATING
    Given the validation service answers "SUCCESS" for "ok" after 3000 ms
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "ok", "name": "Content {RID}"}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R" reaches status "IN_REVIEW"

  @AC_SIMPL-7924_AC2 @D8 @D9
  Scenario: Resubmitting after a rule-linked document was updated moves the request to EVALUATING
    Given the validation service answers "REJECTED" for "flip"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "flip", "name": "Content {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    And applicant1 has submitted "R"
    And the request "R" reaches status "IN_PROGRESS"
    And the validation service answers "SUCCESS" for "flip" after 3000 ms
    And applicant1 has uploaded the document "Statutes" of "R"
    When applicant1 submits "R"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R" reaches status "IN_REVIEW"

  @AC_SIMPL-7924_AC4 @D8
  Scenario: A disabled rule is not copied into a new request
    Given the template "T" has a rule "ON"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Enabled {RID}", "active": true}
      """
    And the template "T" has a rule "OFF"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Disabled {RID}", "active": false}
      """
    When applicant1 has an onboarding request "R"
    Then the request "R" has a snapshot of the rule "Enabled {RID}"
    And the request "R" has no snapshot of the rule "Disabled {RID}"

  @AC_SIMPL-7924_AC4 @D8
  Scenario: A disabled rule is not evaluated on submit
    Given the template "T" has a rule "OFF"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Disabled {RID}", "active": false, "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"

  @D8
  Scenario: A rule that is not yet valid is not copied into a new request
    Given the template "T" has a rule "LATER"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Later {RID}", "validSince": "{now+1d}"}
      """
    And the template "T" has a rule "NOW"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Now {RID}"}
      """
    When applicant1 has an onboarding request "R"
    Then the request "R" has a snapshot of the rule "Now {RID}"
    And the request "R" has no snapshot of the rule "Later {RID}"

  @D8
  Scenario: A rule whose validity has ended is not copied into a new request
    Given the template "T" has a rule "OLD"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Old {RID}", "validSince": "{now-2d}", "validTo": "{now-1d}"}
      """
    When applicant1 has an onboarding request "R"
    Then the request "R" has no snapshot of the rule "Old {RID}"

  @D8
  Scenario: A rule added after a request was created does not change that request
    Given applicant1 has an onboarding request "R"
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "After {RID}"}
      """
    When applicant1 has an onboarding request "R2"
    Then the request "R" has no snapshot of the rule "After {RID}"
    And the request "R2" has a snapshot of the rule "After {RID}"

  @D8
  Scenario: Changing a rule after a request was created does not change that request's snapshot
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Before {RID}"}
      """
    And applicant1 has an onboarding request "R"
    And I save the rule body for template "T" with the id of rule "P" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Changed {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}" with body
      """
      {B}
      """
    Then the response status is 200
    And the request "R" has a snapshot of the rule "Before {RID}"
    And the request "R" has no snapshot of the rule "Changed {RID}"

  # ---- outcomes (SIMPL-10611, D8) ----------------------------------------------------------------

  @AC_SIMPL-10611_AC1 @D8
  Scenario: All rules SUCCESS without an auto approval rule moves the request to IN_REVIEW
    Given the validation service answers "SUCCESS" for "ok"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "ok", "name": "Content {RID}", "forApproval": false}
      """
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "forApproval": false}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the rule execution "Content {RID}" of "R" has status "SUCCESS"
    And the rule execution "Presence {RID}" of "R" has status "SUCCESS"
    When notary1 sends GET "/v1/onboardingRequests/{R.id}"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"

  @AC_SIMPL-10611_AC2 @D8 @D17
  Scenario: All rules SUCCESS with an auto approval rule and an identity attribute approves the request
    Given the stub journal is marked
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "forApproval": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "APPROVED"
    And the Identity Provider received at least 1 participant creation call for "R"
    When notary1 sends GET "/v1/onboardingRequests/{R.id}"
    Then the response field "status.value" is "APPROVED"
    And the response field "participantId" is a UUID
    And the Security Attributes Provider received the identity attributes of "R"

  @D17 @D8 @D23 @negative
  Scenario: An automatic approval whose participant creation fails leaves the request IN_REVIEW
    Given the stub journal is marked
    And the Identity Provider answers status 503 to participant creation
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "forApproval": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the request "R" field "participantId" is absent

  @D17 @D8 @D23 @negative
  Scenario: An automatic approval whose attribute assignment fails deletes the participant again
    Given the stub journal is marked
    And the Security Attributes Provider answers status 503 to attribute assignment
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "forApproval": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the request "R" field "participantId" is absent
    And the Identity Provider received at least 1 participant creation call for "R"
    And the Identity Provider received a participant deletion

  @AC_SIMPL-10611_AC3 @D8 @D22
  Scenario: A FAULT execution moves the request to IN_REVIEW
    Given the validation service answers status 500 for "err"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "err", "name": "Content {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the rule execution "Content {RID}" of "R" has status "FAULT"

  @AC_SIMPL-10611_AC4 @D8
  Scenario: A REJECTED rule that is not required moves the request to IN_REVIEW
    Given the validation service answers "REJECTED" for "no"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "no", "name": "Content {RID}", "required": false}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the rule execution "Content {RID}" of "R" has status "REJECTED"

  @AC_SIMPL-10611_AC5 @D7 @D8
  Scenario: A REJECTED required rule returns the request for correction
    Given the validation service answers "REJECTED" for "no"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "no", "name": "Content {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_PROGRESS"
    And the rule execution "Content {RID}" of "R" has status "REJECTED"

  @D8
  Scenario: A REJECTED required rule wins over a FAULT
    Given the validation service answers "REJECTED" for "no"
    And the validation service answers status 500 for "err"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "no", "name": "Rejected {RID}", "required": true}
      """
    And the template "T" has a rule "C2"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "err", "name": "Fault {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_PROGRESS"

  @D8
  Scenario: A FAULT prevents automatic approval
    Given the validation service answers status 500 for "err"
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "forApproval": true}
      """
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "err", "name": "Fault {RID}", "required": false}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the request "R" stays in status "IN_REVIEW" for 3 seconds

  @D8
  Scenario: A REJECTED rule that is not required prevents automatic approval
    Given the validation service answers "REJECTED" for "no"
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "forApproval": true}
      """
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "no", "name": "Rejected {RID}", "required": false}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the request "R" stays in status "IN_REVIEW" for 3 seconds

  @D8 @D17
  Scenario: Without an identity attribute an auto approval rule does not approve the request
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": 0}
      """
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "forApproval": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the request "R" stays in status "IN_REVIEW" for 3 seconds

  @D8
  Scenario: A presence check rule on a document without content is REJECTED
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Balance present {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_PROGRESS"
    And the rule execution "Balance present {RID}" of "R" has status "REJECTED"

  # ---- composite semantics (D8) -------------------------------------------------------------------

  @D8
  Scenario Outline: A required composite rule combines its children (<strategy>: <first> and <second>)
    Given the validation service answers "<first>" for "first"
    And the validation service answers <second_answer> for "second"
    And the template "T" has a rule "X"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "<strategy>", "required": true, "rules": [
        {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "first", "name": "First {RID}", "required": false},
        {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "second", "name": "Second {RID}", "required": false}]}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "<request_status>"

    Examples:
      | strategy     | first    | second   | second_answer | request_status |
      | ALL          | SUCCESS  | SUCCESS  | "SUCCESS"     | IN_REVIEW      |
      | ALL          | SUCCESS  | REJECTED | "REJECTED"    | IN_PROGRESS    |
      | ALL          | REJECTED | FAULT    | status 500    | IN_REVIEW      |
      | AT_LEAST_ONE | SUCCESS  | REJECTED | "REJECTED"    | IN_REVIEW      |
      | AT_LEAST_ONE | REJECTED | REJECTED | "REJECTED"    | IN_PROGRESS    |
      | AT_LEAST_ONE | REJECTED | FAULT    | status 500    | IN_REVIEW      |
      | AT_LEAST_ONE | SUCCESS  | FAULT    | status 500    | IN_REVIEW      |

  # ---- content check call (D22) ---------------------------------------------------------------------

  @D22 @D60 @OWA-API10
  Scenario: The content check sends the document to the validation service
    Given the validation service answers "SUCCESS" for "payload"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "payload", "name": "Content {RID}"}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the validation service received a call for "payload" with the fields "documentId,filename,mimeType,content"

  @D22 @OWA-API10
  Scenario Outline: An unusable answer of the validation service sets FAULT (<label>)
    Given <answer>
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "bad", "name": "Content {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW"
    And the rule execution "Content {RID}" of "R" has status "FAULT"
    And the validation service received 0 calls for "target"

    Examples:
      | label           | answer                                                        |
      | status 503      | the validation service answers status 503 for "bad"           |
      | redirect        | the validation service redirects "bad" to the rule target "target" |
      | invalid body    | the validation service answers an invalid body for "bad"      |
      | unknown outcome | the validation service answers "MAYBE" for "bad"              |
      | read timeout    | the validation service answers "SUCCESS" for "bad" after 12000 ms |

  # ---- resubmission (SIMPL-10820, D8) --------------------------------------------------------------

  @AC_SIMPL-10820_AC1 @D8
  Scenario: After a return for correction, an updated rule-linked document is evaluated again
    Given the validation service answers "REJECTED" for "flip"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "flip", "name": "Content {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    And applicant1 has submitted "R"
    And the request "R" reaches status "IN_PROGRESS"
    And the validation service answers "SUCCESS" for "flip" after 3000 ms
    And applicant1 has uploaded the document "Statutes" of "R"
    When applicant1 submits "R"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R" reaches status "IN_REVIEW"
    And the rule execution "Content {RID}" of "R" has status "SUCCESS"

  @AC_SIMPL-7924_AC2 @AC_SIMPL-10820_AC1 @D8
  Scenario: A SUCCESS execution runs again when its document content changes after a revision
    Given the validation service answers "SUCCESS" for "again"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "again", "name": "Content {RID}", "required": true}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    And applicant1 has submitted "R"
    And the request "R" reaches status "IN_REVIEW"
    And the rule execution "Content {RID}" of "R" has status "SUCCESS"
    And notary1 sends POST "/v1/onboardingRequests/{R.id}/requestRevision"
    And the response status is 200
    And applicant1 uploads the document "Statutes" of "R" with 2048 bytes of pdf content
    And the response status is 200
    When applicant1 submits "R"
    Then the response status is 200
    And the request "R" reaches status "IN_REVIEW"
    And the validation service received 2 calls for "again"

  @AC_SIMPL-10820_AC2 @D8
  Scenario: After a return for correction, FAULT and REJECTED executions run again without a document change
    Given the validation service answers "REJECTED" for "no"
    And the validation service answers status 500 for "err"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "no", "name": "Rejected {RID}", "required": true}
      """
    And the template "T" has a rule "C2"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "err", "name": "Fault {RID}", "required": false}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    And applicant1 has submitted "R"
    And the request "R" reaches status "IN_PROGRESS"
    And the validation service answers "SUCCESS" for "no" after 3000 ms
    And the validation service answers "SUCCESS" for "err"
    When applicant1 submits "R"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R" reaches status "IN_REVIEW"
    And the validation service received 2 calls for "no"
    And the validation service received 2 calls for "err"

  @AC_SIMPL-10820_AC3 @D8 @D7
  Scenario: After a revision request with every rule SUCCESS and no document change, resubmit goes to IN_REVIEW
    Given the validation service answers "SUCCESS" for "ok"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "ok", "name": "Content {RID}"}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    And applicant1 has submitted "R"
    And the request "R" reaches status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R.id}/requestRevision"
    And the response status is 200
    And the request "R" reaches status "IN_PROGRESS"
    When applicant1 submits "R"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"
    And the validation service received 1 calls for "ok"

  # ---- retry failed rules (SIMPL-6362) --------------------------------------------------------------

  @AC_SIMPL-6362_AC1 @D7 @D8
  Scenario: The NOTARY retries the FAULT executions of a request in review
    Given the validation service answers status 500 for "err"
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "err", "name": "Content {RID}"}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    And applicant1 has submitted "R"
    And the request "R" reaches status "IN_REVIEW"
    And the validation service answers "SUCCESS" for "err" after 3000 ms
    When notary1 sends POST "/v1/onboardingRequests/{R.id}/evaluateFaultRules"
    Then the response status is 204
    And the request "R" has status "EVALUATING"
    And the request "R" reaches status "IN_REVIEW"
    And the rule execution "Content {RID}" of "R" has status "SUCCESS"

  @D8
  Scenario: Retrying failed rules runs only the FAULT executions
    Given the validation service answers "SUCCESS" for "ok"
    And the validation service answers status 500 for "err"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "ok", "name": "Ok {RID}"}
      """
    And the template "T" has a rule "C2"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "err", "name": "Fault {RID}"}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    And applicant1 has submitted "R"
    And the request "R" reaches status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R.id}/evaluateFaultRules"
    Then the response status is 204
    And the request "R" reaches status "IN_REVIEW"
    And the validation service received 1 calls for "ok"
    And the validation service received 2 calls for "err"

  @AC_SIMPL-6362_AC2 @D5 @negative
  Scenario: Retrying failed rules without a FAULT execution is refused
    Given applicant1 has an onboarding request "R" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R.id}/evaluateFaultRules"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Validation rule executions in FAULT status not found"
    And the request "R" has status "IN_REVIEW"

  @D7 @negative
  Scenario: Retrying failed rules on a request that is not in review is refused
    Given applicant1 has an onboarding request "R"
    When notary1 sends POST "/v1/onboardingRequests/{R.id}/evaluateFaultRules"
    Then the response is a problem "invalidState" with status 409
    And the request "R" has status "IN_PROGRESS"

  @D26 @OWASP-02 @negative
  Scenario: Only a NOTARY may retry failed rules
    Given applicant1 has an onboarding request "R" in status "IN_REVIEW"
    When applicant1 sends POST "/v1/onboardingRequests/{R.id}/evaluateFaultRules"
    Then the response is a problem "accessDenied" with status 403
    And the request "R" has status "IN_REVIEW"

  # ---- stuck evaluation job (SIMPL-12206) ----------------------------------------------------------

  @AC_SIMPL-12206_AC1 @AC_SIMPL-12206_AC2 @D7 @Q7 @wip
  Scenario: A request stuck in EVALUATING beyond the evaluation timeout moves to IN_REVIEW
    # @wip: needs ONBOARDING_EVALUATION_TIMEOUT shortened; the test stack keeps the 15 minute
    # default (build profile timing lists only the expiry length and job intervals), and the
    # validation read timeout of 10 s ends every evaluation long before.
    Given the validation service answers "SUCCESS" for "stuck" after 1200000 ms
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "stuck", "name": "Content {RID}"}
      """
    And applicant1 has an onboarding request "R"
    And applicant1 has uploaded all mandatory documents of "R"
    When applicant1 submits "R"
    Then the request "R" reaches status "IN_REVIEW" within 1000 seconds
    And the rule execution "Content {RID}" of "R" has status "FAULT"

  @AC_SIMPL-12206_AC3 @Q7 @wip
  Scenario: A failing stuck-job run is rolled back and retried on the next run
    # @wip: needs a fault injected into the job itself (for example the store failing in the
    # middle of a run); not observable from outside without a test switch in the component.
    Given applicant1 has an onboarding request "R"
