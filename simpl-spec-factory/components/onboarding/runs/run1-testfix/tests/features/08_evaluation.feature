Feature: Rule evaluation on submit
  On submit the snapshotted rules run (D8); the outcome decides the next status:
  a required REJECTED returns the request to IN_PROGRESS, any FAULT goes to IN_REVIEW,
  all SUCCESS with a forApproval rule and an identity attribute approves, else IN_REVIEW.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-7924_AC1 @AC_SIMPL-10611_AC1 @D8 @D7
  Scenario: All rules succeed and none is for approval: IN_REVIEW
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "P1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-10611_AC2 @D8 @D17 @E6
  Scenario: All rules succeed and one is for approval: automatic approval
    Given the template has a presence check rule "P1" on "Main document" that is required and for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" reaches the status "APPROVED"
    And "R1" has a participant id
    And the Identity Provider received a participant creation for "R1"

  @D8 @D17
  Scenario: All rules succeed and one is for approval, but no identity attribute: IN_REVIEW
    Given the template has no identity attributes
    And the template has a presence check rule "P1" on "Main document" that is required and for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And "R1" has no participant id

  @AC_SIMPL-10611_AC5 @D8 @D7
  Scenario: A required rule is REJECTED: the request returns to IN_PROGRESS
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_PROGRESS"
    And the rule "P1" of "R1" has the execution status "REJECTED"

  @AC_SIMPL-10611_AC4 @D8
  Scenario: A rule that is not required is REJECTED: IN_REVIEW
    Given the template has a presence check rule "P1" on "Extra document" that is not required and for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "P1" of "R1" has the execution status "REJECTED"

  @AC_SIMPL-10611_AC3 @D8 @D22
  Scenario: A content check whose service fails ends FAULT: IN_REVIEW
    Given the template has a content check rule "C1" on "Main document" that is required and for approval
    And the validation service answers HTTP 500 for the rule "C1"
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "FAULT"

  @D8 @D22
  Scenario: FAULT wins over a REJECTED rule that is not required
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the template has a presence check rule "P1" on "Extra document" that is not required and not for approval
    And the validation service answers HTTP 500 for the rule "C1"
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "FAULT"

  @D8 @D22
  Scenario: A required REJECTED wins over a FAULT
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And the validation service answers HTTP 500 for the rule "C1"
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_PROGRESS"

  @D22 @D8
  Scenario Outline: The validation service answer sets the content check outcome: <answer>
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the validation service answers "<answer>" for the rule "C1"
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "<status>"

    Examples:
      | answer   | status   |
      | SUCCESS  | SUCCESS  |
      | REJECTED | REJECTED |
      | NONSENSE | FAULT    |

  @D22 @D8
  Scenario: Remarks of the validation service are kept on the execution
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the validation service answers "REJECTED" for the rule "C1"
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "C1" of "R1" has an execution with a remark

  @D22 @D23 @D8 @NFR-07
  Scenario: A validation service slower than the read timeout ends FAULT
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the validation service answers "SUCCESS" for the rule "C1" after 12 seconds
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "FAULT"

  @AC_SIMPL-7924_AC4 @D8
  Scenario Outline: A rule that is not active and valid at creation is not snapshotted: <kind>
    Given the template has a <kind> rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "P1" of "R1" has no execution

    Examples:
      | kind                         |
      | disabled presence check      |
      | expired presence check       |
      | not yet valid presence check |

  @D8
  Scenario: A rule added after the request was created does not apply to it
    Given "applicant1" has created the onboarding request "R1"
    And the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "P1" of "R1" has no execution

  @D8
  Scenario Outline: Composite rule <strategy>: <outcome>
    Given the template has a composite rule "K1" with the strategy "<strategy>" over presence checks on "Main document" and "Extra document" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "<status>"
    And the rule "K1" of "R1" has the execution status "<outcome>"

    Examples:
      | strategy     | outcome  | status      |
      | ALL          | REJECTED | IN_PROGRESS |
      | AT_LEAST_ONE | SUCCESS  | IN_REVIEW   |

  # ------------------------------------------------------------------ resubmission

  @AC_SIMPL-10820_AC1 @AC_SIMPL-7924_AC2 @D8
  Scenario: After a return for correction the updated document is evaluated again
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has the onboarding request "R1" that a required rule returned for correction
    And "applicant1" has uploaded "minimal.pdf" to the document "Extra document" of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "P1" of "R1" has the execution status "SUCCESS"

  @D8
  Scenario: A required REJECTED rule runs again on resubmit even if its document did not change
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has the onboarding request "R1" that a required rule returned for correction
    When I note the execution start of the rule "P1" of "R1"
    And "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_PROGRESS"
    And the rule "P1" of "R1" ran again

  @AC_SIMPL-10820_AC2 @D8 @D22
  Scenario: A FAULT left from an earlier run runs again on resubmit
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And the validation service answers HTTP 500 for the rule "C1"
    And "applicant1" has the onboarding request "R1" that a required rule returned for correction
    And the validation service answers "SUCCESS" for the rule "C1"
    And "applicant1" has uploaded "minimal.pdf" to the document "Extra document" of "R1"
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-10820_AC3 @D8
  Scenario: When every execution is SUCCESS and nothing changed, a resubmit goes straight to IN_REVIEW
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    And "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" requests a revision of "R1"
    When I note the execution start of the rule "P1" of "R1"
    And "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "P1" of "R1" has the execution status "SUCCESS"
    And the rule "P1" of "R1" did not run again

  @D10 @D8
  Scenario: Deleting a document resets its rule executions to NOT_EXECUTED
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has the onboarding request "R1" that a required rule returned for correction
    And "applicant1" has uploaded "minimal.pdf" to the document "Extra document" of "R1"
    When "applicant1" deletes the content of the document "Extra document" of "R1"
    Then the rule "P1" of "R1" has the execution status "NOT_EXECUTED"

  # ------------------------------------------------------------------ retry of FAULT executions

  @AC_SIMPL-6362_AC1 @D8 @D7 @D22
  Scenario: The NOTARY retries FAULT executions; the request goes through EVALUATING again
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the validation service answers HTTP 500 for the rule "C1"
    And "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the validation service answers "SUCCESS" for the rule "C1"
    When "notary1" retries the failed rules of "R1"
    Then the response status is 204
    And "R1" finishes its evaluation with the status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-6362_AC2 @D5 @negative
  Scenario: Retrying without FAULT executions answers 400 preconditionNotMet
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" retries the failed rules of "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Validation rule executions in FAULT status not found"
    And "R1" has the status "IN_REVIEW"

  @D7 @D5 @negative
  Scenario: Retrying outside IN_REVIEW answers 409
    Given "applicant1" has created the onboarding request "R1"
    When "notary1" retries the failed rules of "R1"
    Then the response is a problem "invalidState" with status 409

  @D5 @negative
  Scenario: Retrying on an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/evaluateFaultRules"
    Then the response is a problem "resourceNotFound" with status 404

  @wip @AC_SIMPL-12206_AC1 @AC_SIMPL-12206_AC2 @D8 @Q7 @NFR-07
  Scenario: An evaluation stuck beyond the timeout is ended by the stuck job
    # The evaluation timeout stays PT15M in the build profile, so this cannot be observed in a run.
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the validation service answers "SUCCESS" for the rule "C1" after 12 seconds
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then "R1" reaches the status "IN_REVIEW" within the job time

  # ------------------------------------------------------------------ the EVALUATING window

  @D10 @D7 @D22 @negative
  Scenario: Nobody may comment on a request while it is EVALUATING
    # The validation service answers after 6 seconds (below the 10 s read timeout of D22),
    # which holds the request in EVALUATING long enough to try a change.
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the validation service answers "SUCCESS" for the rule "C1" after 6 seconds
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    And "applicant1" submits "R1"
    And "R1" has the status "EVALUATING"
    When "applicant1" adds the comment "During evaluation {RID}" to "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    When "notary1" adds the comment "During evaluation {RID}" to "R1"
    Then the response is a problem "invalidState" with status 409
    And "R1" finishes its evaluation with the status "IN_REVIEW"
    And "R1" has no comments

  @AC_SIMPL-31515_AC1 @D13 @D22
  Scenario: The applicant deletes its request while it is EVALUATING
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the validation service answers "SUCCESS" for the rule "C1" after 6 seconds
    And "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    And "applicant1" submits "R1"
    And "R1" has the status "EVALUATING"
    When "applicant1" deletes the onboarding request "R1"
    Then the response status is 204
    And the onboarding request "R1" no longer exists
    And no onboarding request with the organisation of "R1" exists
