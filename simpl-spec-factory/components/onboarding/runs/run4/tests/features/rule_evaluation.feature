Feature: Rule evaluation on submit
  Submitting a request runs the rule snapshot taken at creation (D8). Content checks call the external validation
  service with a client-credentials token of onboarding-sa; 204 is SUCCESS, 400 with errors is REJECTED, anything else
  is FAULT (D22). The outcome sets the next status (SIMPL-10611).

  @AC_SIMPL-10611_AC1 @D8 @D22
  Scenario: All rules succeed and none is for approval: the request goes to review
    Given the flow template is prepared with rules:
      | name | type                    | document | validator | forApproval |
      | C1   | DOCUMENT_CONTENT_CHECK  | A        | success   | false       |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |           | false       |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then the response status is 200
    And request "R1" reaches status IN_REVIEW
    And the rule execution of "C1" on request "R1" is SUCCESS
    And the rule execution of "P1" on request "R1" is SUCCESS

  @D22 @OWASP-08
  Scenario: The validation service is called with the document and a client-credentials token of onboarding-sa
    Given the flow template is prepared with rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And the validator of rule "C1" was called 1 time
    And the validator of rule "C1" was called with a client credentials token of onboarding-sa
    And the validator of rule "C1" received the uploaded document

  @AC_SIMPL-10611_AC2 @D8 @D17
  Scenario: All rules succeed and one is for approval: the request is approved automatically
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | forApproval |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   | true        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status APPROVED
    And request "R1" field "participantId" is present
    And the Identity Provider received a participant creation for request "R1"

  @AC_SIMPL-10611_AC3 @D8 @D22
  Scenario Outline: A rule that cannot be evaluated ends FAULT and the request goes to review
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | <answer>  | true     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And the rule execution of "C1" on request "R1" is FAULT

    Examples:
      | answer                  |
      | fault                   |
      | bad-gateway             |
      | rejected-without-errors |
      | timeout                 |

  @AC_SIMPL-10611_AC4 @D8
  Scenario: A rejected rule that is not required does not stop the review
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  | false    |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And the rule execution of "C1" on request "R1" is REJECTED
    And the rule execution of "C1" on request "R1" has a remark

  @AC_SIMPL-10611_AC5 @D8 @D7
  Scenario: A rejected required rule returns the request to the applicant for correction
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  | true     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_PROGRESS
    And the rule execution of "C1" on request "R1" is REJECTED

  @D8 @D7
  Scenario: A required rejection wins over a fault and over auto approval
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required | forApproval |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  | true     | false       |
      | C2   | DOCUMENT_CONTENT_CHECK | A        | fault     | true     | false       |
      | C3   | DOCUMENT_CONTENT_CHECK | A        | success   | false    | true        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_PROGRESS

  @D8
  Scenario: A fault wins over auto approval
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | forApproval |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | fault     | false       |
      | C2   | DOCUMENT_CONTENT_CHECK | A        | success   | true        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW

  @D8
  Scenario: A presence check on an empty optional slot is rejected
    Given the flow template is prepared with rules:
      | name | type                    | document | required |
      | P1   | DOCUMENT_PRESENCE_CHECK | B        | false    |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And the rule execution of "P1" on request "R1" is REJECTED

  @D8
  Scenario: A composite rule with strategy ALL is rejected when one child is rejected
    Given the flow template is prepared with rules:
      | name | type      | strategy | children | required |
      | K1   | COMPOSITE | ALL      | A,B      | true     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_PROGRESS

  @D8
  Scenario: A composite rule with strategy AT_LEAST_ONE succeeds when one child succeeds
    Given the flow template is prepared with rules:
      | name | type      | strategy     | children | required |
      | K1   | COMPOSITE | AT_LEAST_ONE | A,B      | true     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW

  @AC_SIMPL-7924_AC4 @D8
  Scenario: An inactive rule, a rule not yet valid and an expired rule are not linked to a new request
    Given the flow template is prepared with rules:
      | name | type                    | document | active | validSince | validTo |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        | false  | past       |         |
      | P2   | DOCUMENT_PRESENCE_CHECK | A        | true   | future     |         |
      | P3   | DOCUMENT_PRESENCE_CHECK | A        | true   | past       | past    |
      | P4   | DOCUMENT_PRESENCE_CHECK | A        | true   | past       |         |
    And applicant1 has an onboarding request "R1"
    Then request "R1" has no execution of rule "P1"
    And request "R1" has no execution of rule "P2"
    And request "R1" has no execution of rule "P3"
    And the rule execution of "P4" on request "R1" is NOT_EXECUTED

  @D8 @D52
  Scenario: Rules added to the template after creation do not apply to an existing request
    Given the flow template is prepared
    And applicant1 has an onboarding request "R1"
    And the flow template is prepared with rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  |
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And request "R1" has no execution of rule "C1"

  @AC_SIMPL-7924_AC2 @AC_SIMPL-10820_AC1 @D8 @D9
  Scenario: After a correction the applicant updates the document and submits again; the rule runs again
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  | true     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_PROGRESS
    And the validator of rule "C1" answers slow-success
    When applicant1 uploads "sample2.pdf" to document A of request "R1"
    And applicant1 submits request "R1"
    Then the response status is 200
    And request "R1" has status EVALUATING
    And request "R1" reaches status IN_REVIEW
    And the rule execution of "C1" on request "R1" is SUCCESS
    And the validator of rule "C1" was called 2 times

  @D8
  Scenario: A rejected rule is not run again when its document did not change
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  | true     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_PROGRESS
    When applicant1 submits request "R1"
    Then the response status is 200
    When 5 seconds pass
    Then the validator of rule "C1" was called 1 time

  @AC_SIMPL-10820_AC2 @D8
  Scenario: After a correction, rules that ended FAULT run again on the next submit
    Given the flow template is prepared with rules:
      | name | type                   | document | validator | required |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | rejected  | true     |
      | C2   | DOCUMENT_CONTENT_CHECK | B        | fault     | false    |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And applicant1 has uploaded "sample.png" to document B of request "R1"
    And request "R1" has been submitted and is IN_PROGRESS
    And the validator of rule "C2" answers slow-success
    When applicant1 submits request "R1"
    Then the response status is 200
    And request "R1" has status EVALUATING
    And the rule execution of "C2" on request "R1" becomes SUCCESS
    And the validator of rule "C2" was called 2 times

  @AC_SIMPL-10820_AC3 @D8
  Scenario: After a revision request with all rules successful and no change, a new submit goes straight to review
    Given the flow template is prepared with rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 requests a revision of request "R1"
    When applicant1 submits request "R1"
    Then the response status is 200
    And request "R1" reaches status IN_REVIEW
    And the validator of rule "C1" was called 1 time

  @D10 @D8
  Scenario: Deleting a document resets its rule executions
    Given the flow template is prepared with rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 requests a revision of request "R1"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the rule execution of "C1" on request "R1" is NOT_EXECUTED

  @AC_SIMPL-6362_AC1 @D7 @D8
  Scenario: The NOTARY re-runs the rules that ended FAULT
    Given the flow template is prepared with rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | fault     |
      | C2   | DOCUMENT_CONTENT_CHECK | A        | success   |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And the validator of rule "C1" answers slow-success
    When notary1 sends POST "/v1/onboardingRequests/{R1}/evaluateFaultRules"
    Then the response status is 204
    And request "R1" has status EVALUATING
    And request "R1" reaches status IN_REVIEW
    And the rule execution of "C1" on request "R1" is SUCCESS
    And the validator of rule "C1" was called 2 times
    And the validator of rule "C2" was called 1 time

  @AC_SIMPL-6362_AC2 @D7 @negative
  Scenario: Re-running rules when none ended FAULT is refused
    Given the flow template is prepared with rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When notary1 sends POST "/v1/onboardingRequests/{R1}/evaluateFaultRules"
    Then the response status is 400
    And the problem detail contains "Validation rule executions in FAULT status not found"
    And request "R1" has status IN_REVIEW

  @D7 @negative
  Scenario: Re-running rules is possible only for a request in review
    # D7 (confirmed) gives 409 for a wrong status; CORRECTIONS keeps 400 only for submit, approve, reject and
    # requestRevision, while the published OpenAPI has no 409 here. Both codes are accepted (COVERAGE question).
    Given applicant1 has an onboarding request "R1"
    When notary1 sends POST "/v1/onboardingRequests/{R1}/evaluateFaultRules"
    Then the response status is one of 400, 409
    And request "R1" has status IN_PROGRESS

  @AC_SIMPL-24263_AC1 @D8 @D52
  Scenario: A rule that a request has run can be deleted; the request keeps its result
    Given the flow template is prepared with rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{TPL}/validationRules/{RULE.P1}"
    Then the response status is 204
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{TPL}/validationRules"
    Then the list "content" of the response has no item whose "name" is "P1 {RID}"
    And the rule execution of "P1" on request "R1" is SUCCESS

  @AC_SIMPL-24263_AC2 @D52 @D8
  Scenario: A bulk update without a rule that a request has run deletes it; the request keeps its result
    Given the flow template is prepared with rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{TPL}/validationRules" with body:
      """
      {"content": []}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{TPL}/validationRules"
    Then the response field "content" has 0 items
    And the rule execution of "P1" on request "R1" is SUCCESS

  @AC_SIMPL-12206_AC1 @AC_SIMPL-12206_AC2 @AC_SIMPL-12206_AC3 @D7 @wip
  Scenario: A request stuck in EVALUATING beyond the evaluation timeout goes to review with its unfinished rules FAULT
    # Not runnable: the build profile gives no short evaluation timeout or job interval (E6 names an override but no
    # value), and a stuck evaluation needs a backend shutdown during evaluation. Question in COVERAGE.md.
    Given the flow template is prepared with rules:
      | name | type                   | document | validator    |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | slow-success |
    And applicant1 has an onboarding request "R1"
    And the component fails internally by stopping during the evaluation of request "R1"
    Then request "R1" reaches status IN_REVIEW
    And the rule execution of "C1" on request "R1" is FAULT
