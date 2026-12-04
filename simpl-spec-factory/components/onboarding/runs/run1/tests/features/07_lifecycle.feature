Feature: Request lifecycle: submit, approve, reject and revision
  The state machine of D7: IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED.
  Approve and reject only from IN_REVIEW; final states answer 409 (D5, D7).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-10821_AC1 @AC_SIMPL-6273_AC1 @D9 @D7 @D8
  Scenario: Submit without rules moves the request to IN_REVIEW and answers the request body
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "id" is "{R1}"
    And the response field "status.value" is present
    And "R1" finishes its evaluation with the status "IN_REVIEW"

  @AC_SIMPL-6273_AC2 @D7
  Scenario: Each status change moves the last status update time, other changes do not
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded the mandatory documents of "R1"
    When I note the timestamps of "R1"
    And "applicant1" adds the comment "No status change {RID}" to "R1"
    Then the last update date of "R1" is unchanged
    When "applicant1" submits "R1"
    Then "R1" finishes its evaluation with the status "IN_REVIEW"
    And the last update date of "R1" has changed

  @D9 @D5 @negative
  Scenario: Submit with a mandatory document missing answers 400 'Missing mandatory documents'
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" submits "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Missing mandatory documents"
    And "R1" has the status "IN_PROGRESS"

  @D9
  Scenario: An optional document may stay empty
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded "minimal.pdf" to the document "Main document" of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200

  @AC_SIMPL-10821_AC2 @AC_SIMPL-7924_AC3 @AC_SIMPL-10820_AC4 @D7 @D5 @negative
  Scenario Outline: Submit outside IN_PROGRESS answers 409 'Operation not permitted': <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" submits "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And "R1" has the status "<status>"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D5 @negative
  Scenario: Submit of an unknown request answers 404
    When "applicant1" sends POST "/v1/onboardingRequests/{UUID}/submit"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ approve

  @AC_SIMPL-5504_AC1 @D7 @D17 @E6
  Scenario: The NOTARY approves a request in IN_REVIEW; the participant is created
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" approves "R1"
    Then the response status is 200
    And the response shows the status "APPROVED" with the label "Approved"
    And "R1" has a participant id
    And the Identity Provider received a participant creation for "R1"
    And the Security Attributes Provider received the identity attribute "{CODE1}" for "R1"

  @AC_SIMPL-5504_AC3 @AC_SIMPL-5504_AC5 @AC_SIMPL-5505_AC6 @D7 @D5 @negative
  Scenario Outline: A decided request cannot be approved again: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" approves "R1"
    Then the response is a problem "invalidState" with status 409
    And "R1" has the status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @D7 @negative
  Scenario: A request in IN_PROGRESS cannot be approved
    Given "applicant1" has created the onboarding request "R1"
    When "notary1" approves "R1"
    Then the response is a problem "invalidState" with status 409
    And "R1" has the status "IN_PROGRESS"
    And "R1" has no participant id

  @AC_SIMPL-5504_AC4 @D5 @negative
  Scenario: Approving an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/approve"
    Then the response is a problem "resourceNotFound" with status 404

  @D5 @D17 @negative
  Scenario: Approving a request without identity attributes answers 400 preconditionNotMet
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" sets the identity attributes of "R1" to ""
    When "notary1" approves "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And "R1" has the status "IN_REVIEW"
    And the Identity Provider received no participant creation for "R1"

  # ------------------------------------------------------------------ reject

  @AC_SIMPL-5505_AC1 @D7 @BLG-oas-rdonly
  Scenario: The NOTARY rejects a request in IN_REVIEW with a cause
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" rejects "R1" with the cause "Statutes unreadable {RID}"
    Then the response status is 200
    And the response shows the status "REJECTED" with the label "Rejected"
    And the response field "rejectionCause" is "Statutes unreadable {RID}"

  @AC_SIMPL-5505_AC2 @D7 @negative @BLG-req-valid
  Scenario Outline: A rejection without a valid cause answers 400 and keeps the status: <case>
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" rejects "R1" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And "R1" has the status "IN_REVIEW"

    Examples:
      | case            | body                                  |
      | missing cause   | {}                                    |
      | empty cause     | {"rejectionCause": ""}                |
      | cause too long  | {"rejectionCause": "{LONG:256}"}      |
      | no body         |                                       |

  @D7
  Scenario: A cause of 255 characters is accepted
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" rejects "R1" with the cause "{LONG:255}"
    Then the response status is 200

  @AC_SIMPL-5505_AC4 @AC_SIMPL-5505_AC6 @D7 @D5 @negative
  Scenario Outline: A decided request cannot be rejected: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" rejects "R1" with the cause "Again {RID}"
    Then the response is a problem "invalidState" with status 409
    And "R1" has the status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @D7 @negative
  Scenario: A request in IN_PROGRESS cannot be rejected by the NOTARY
    Given "applicant1" has created the onboarding request "R1"
    When "notary1" rejects "R1" with the cause "Too early {RID}"
    Then the response is a problem "invalidState" with status 409
    And "R1" has the status "IN_PROGRESS"

  @AC_SIMPL-5505_AC5 @D5 @negative
  Scenario: Rejecting an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/reject" with the body
      """
      {"rejectionCause": "nowhere"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ revision

  @AC_SIMPL-6270_AC1 @D7 @D10
  Scenario: The NOTARY requests a revision; the request returns to IN_PROGRESS and can be resubmitted
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" requests a revision of "R1"
    Then the response status is 200
    And "R1" has the status "IN_PROGRESS"
    When "applicant1" submits "R1"
    Then the response status is 200
    And "R1" finishes its evaluation with the status "IN_REVIEW"

  @AC_SIMPL-6270_AC2 @AC_SIMPL-6270_AC4 @D7 @D5 @negative
  Scenario Outline: A revision outside IN_REVIEW answers 409: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" requests a revision of "R1"
    Then the response is a problem "invalidState" with status 409
    And "R1" has the status "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @AC_SIMPL-6270_AC5 @D5 @negative
  Scenario: A revision of an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/requestRevision"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-6270_AC3 @D5 @negative
  Scenario: A revision requested by the applicant answers 403 and changes nothing
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "applicant1" requests a revision of "R1"
    Then the response is a problem "accessDenied" with status 403
    And "R1" has the status "IN_REVIEW"

  @D26 @OWA-API3
  Scenario: A user with both NOTARY and T2IAA_M roles may review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "both1" approves "R1"
    Then the response status is 200
