@evaluation
Feature: Rule evaluation and the outcome of a submitted request

  Outcome order (D8): a required REJECTED returns the request to IN_PROGRESS; else a FAULT goes to IN_REVIEW;
  all SUCCESS with a rule for approval goes to APPROVED; else IN_REVIEW. The validator (D22) answers 204 for
  SUCCESS, 400 with errors for REJECTED, anything else is FAULT; it is called with a bearer token.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-10611_AC1 @D8
  Scenario: All rules SUCCESS and none for approval: IN_REVIEW
    Given the validation service answers "SUCCESS" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "SUCCESS"
    And the rule "P1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-10611_AC2 @D8 @D17
  Scenario: All rules SUCCESS and one for approval: APPROVED automatically
    Given the validation service answers "SUCCESS" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true, "forApproval": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "APPROVED"

  @D8 @D17
  Scenario: Automatic approval needs no identity attribute on the request
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And the template has a presence check rule "P1" on "Statutes" that is required and for approval
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "APPROVED"

  @AC_SIMPL-10611_AC3 @D8 @D22
  Scenario Outline: A validator answer of <answer> is a FAULT and the request goes to IN_REVIEW
    Given the validation service answers status <answer> for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true, "forApproval": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "FAULT"

    Examples:
      | answer |
      | 500    |
      | 502    |
      | 400    |
      | 404    |

  @D22 @negative
  Scenario: A validator that answers after the 10 s timeout gives a FAULT
    Given the validation service answers "SUCCESS" for "slow" after 12000 ms
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "slow"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "FAULT"

  @AC_SIMPL-10611_AC4 @D8
  Scenario: A REJECTED rule that is not required: IN_REVIEW
    Given the validation service answers "REJECTED" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": false}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "REJECTED"
    And the execution of the rule "C1" of "R1" has a remark

  @AC_SIMPL-10611_AC5 @D8 @D7
  Scenario: A REJECTED required rule returns the request for correction: IN_PROGRESS
    Given the validation service answers "REJECTED" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And the rule "C1" of "R1" has the execution status "REJECTED"

  @D8
  Scenario: A required REJECTED wins over a FAULT
    Given the validation service answers "REJECTED" for "r"
    And the validation service answers status 500 for "f"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "r", "required": true}
      """
    And the template has a rule "C2"
      """
      {"type": "content", "document": "Statutes", "uri": "f", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"

  @D8
  Scenario: A presence check on an optional document left empty is REJECTED
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And the rule "P1" of "R1" has the execution status "REJECTED"

  @D8
  Scenario Outline: Composite strategy <strategy> with children <a> and <b> gives <outcome>
    Given the validation service answers "<a>" for "a"
    And the validation service answers "<b>" for "b"
    And the template has a rule "K1"
      """
      {"type": "composite", "strategy": "<strategy>", "required": false, "children": [
        {"type": "content", "document": "Statutes", "uri": "a"},
        {"type": "content", "document": "Statutes", "uri": "b"}]}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "K1" of "R1" has the execution status "<outcome>"

    Examples:
      | strategy     | a        | b        | outcome  |
      | ALL          | SUCCESS  | SUCCESS  | SUCCESS  |
      | ALL          | SUCCESS  | REJECTED | REJECTED |
      | ALL          | 500      | REJECTED | REJECTED |
      | ALL          | SUCCESS  | 500      | FAULT    |
      | AT_LEAST_ONE | REJECTED | SUCCESS  | SUCCESS  |
      | AT_LEAST_ONE | 500      | SUCCESS  | SUCCESS  |
      | AT_LEAST_ONE | 500      | REJECTED | REJECTED |
      | AT_LEAST_ONE | 500      | 500      | FAULT    |

  @D22 @OWA-API10
  Scenario: The validator is called with a bearer token of the onboarding service account
    Given the validation service answers "SUCCESS" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the validation service was called 1 times for "v"
    And the validation service was called for "v" with a bearer token
    And the rule "C1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-6362_AC1 @D7 @D8
  Scenario: The NOTARY re-runs the FAULT executions; only those are evaluated again
    Given the validation service answers status 500 for "f"
    And the validation service answers "SUCCESS" for "s"
    And the template has a rule "CF"
      """
      {"type": "content", "document": "Statutes", "uri": "f"}
      """
    And the template has a rule "CS"
      """
      {"type": "content", "document": "Statutes", "uri": "s"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "CF" of "R1" has the execution status "FAULT"
    And the validation service answers "SUCCESS" for "f" after 4000 ms
    And I mark the stub journal
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/evaluateFaultRules"
    Then the response status is one of "200,204"
    And the request "R1" has status "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "CF" of "R1" has the execution status "SUCCESS"
    And the validation service was not called for "s"

  @AC_SIMPL-6362_AC2 @D7 @negative
  Scenario: Re-running FAULT executions when there are none answers 400
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/evaluateFaultRules"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Validation rule executions in FAULT status not found"
    And the request "R1" has status "IN_REVIEW"

  @D7 @D5 @negative
  Scenario Outline: Re-running FAULT executions outside IN_REVIEW answers 400: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/evaluateFaultRules"
    Then the response is a problem "badRequest" with status 400
    And the request "R1" has status "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |

  @D8 @D52
  Scenario: A rule changed after the request was created is evaluated as it was when linked
    Given the validation service answers "SUCCESS" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "manager1" puts the rule "C1" with
      """
      {"type": "content", "document": "Statutes", "uri": "changed", "required": true}
      """
    And "applicant1" has uploaded all mandatory documents of "R1"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the validation service was called for "v"
    And the validation service was not called for "changed"
