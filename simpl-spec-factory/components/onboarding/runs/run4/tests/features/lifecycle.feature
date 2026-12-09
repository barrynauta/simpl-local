Feature: Onboarding request lifecycle: submit, review, approve, reject, revision
  States and moves of D7. Submit answers 200 with the full request (D9). Illegal moves answer 400 (CORRECTIONS,
  SIMPL-6270). Approval creates the participant at the Identity Provider (D17).

  @AC_SIMPL-10821_AC1 @D9 @D7
  Scenario: Submitting a request without rules sends it straight to review with the full request in the answer
    Given the flow template is prepared
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then the response status is 200
    And the response is the onboarding request "R1"
    And request "R1" reaches status IN_REVIEW

  @AC_SIMPL-7924_AC1 @D9 @D8
  Scenario: Submitting a request whose documents have rules starts the evaluation
    Given the flow template is prepared with rules:
      | name | type                   | document | validator    |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | slow-success |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And request "R1" has status EVALUATING
    And request "R1" reaches status IN_REVIEW

  @D9 @negative
  Scenario: Submitting without the mandatory documents is refused
    Given the flow template is prepared with documents A and B mandatory
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then the response status is 400
    And the response is a Simpl problem
    And the problem detail contains "Missing mandatory documents"
    And request "R1" has status IN_PROGRESS

  @AC_SIMPL-7924_AC3 @AC_SIMPL-10821_AC2 @AC_SIMPL-10820_AC4 @D7 @negative
  Scenario Outline: Submitting a request that is not IN_PROGRESS is refused
    Given applicant1 has an onboarding request "R1" in status <status>
    When applicant1 submits request "R1"
    Then the response status is 400
    And the response is a Simpl problem
    And the problem detail contains "Operation not permitted"
    And request "R1" has status <status>

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D6 @negative
  Scenario: An applicant cannot submit a foreign request
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant2 submits request "R1"
    Then the response status is 404
    And request "R1" has status IN_PROGRESS

  @AC_SIMPL-5504_AC1 @D17 @D7
  Scenario: The NOTARY approves a request in review and the participant is created
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 approves request "R1"
    Then the response status is 200
    And request "R1" has status APPROVED
    And request "R1" field "participantId" is present
    And the Identity Provider received a participant creation for request "R1"

  @AC_SIMPL-5504_AC3 @AC_SIMPL-5504_AC5 @D7 @negative
  Scenario Outline: A decided request cannot be approved
    Given applicant1 has an onboarding request "R1" in status <status>
    When notary1 approves request "R1"
    Then the response status is 400
    And the response is a Simpl problem
    And request "R1" has status <status>

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @D7 @negative
  Scenario: A request still in progress cannot be approved, rejected or sent back
    Given applicant1 has an onboarding request "R1"
    When notary1 approves request "R1"
    Then the response status is 400
    When notary1 rejects request "R1" with cause "too early"
    Then the response status is 400
    When notary1 requests a revision of request "R1"
    Then the response status is 400
    And request "R1" has status IN_PROGRESS

  @AC_SIMPL-5504_AC4 @AC_SIMPL-5505_AC5 @AC_SIMPL-6270_AC5 @D5 @negative
  Scenario: Approving, rejecting or sending back an unknown request answers 404
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/approve"
    Then the response status is 404
    And the response is a problem of type "notFound"
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/reject" with body:
      """
      {"rejectionCause": "x"}
      """
    Then the response status is 404
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/requestRevision"
    Then the response status is 404

  @AC_SIMPL-5505_AC1 @D7
  Scenario: The NOTARY rejects a request in review with a cause
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 rejects request "R1" with cause "Statutes are missing {RID}"
    Then the response status is 200
    And request "R1" has status REJECTED
    And request "R1" field "rejectionCause" is "Statutes are missing {RID}"
    When applicant1 reads request "R1"
    Then the response field "rejectionCause" is "Statutes are missing {RID}"

  @AC_SIMPL-5505_AC2 @D7 @negative
  Scenario Outline: A rejection without a valid cause is refused
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends POST "/v1/onboardingRequests/{R1}/reject" with body:
      """
      <body>
      """
    Then the response status is 400
    And request "R1" has status IN_REVIEW

    Examples:
      | body                     |
      | {}                       |
      | {"rejectionCause": ""}   |
      | {"rejectionCause": null} |

  @D7 @negative
  Scenario: A rejection cause longer than 255 characters is refused
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 rejects request "R1" with a cause of 256 characters
    Then the response status is 400
    And request "R1" has status IN_REVIEW
    When notary1 rejects request "R1" with a cause of 255 characters
    Then the response status is 200

  @AC_SIMPL-5505_AC4 @AC_SIMPL-5505_AC6 @D7 @negative
  Scenario Outline: A decided request cannot be rejected
    Given applicant1 has an onboarding request "R1" in status <status>
    When notary1 rejects request "R1" with cause "again"
    Then the response status is 400
    And request "R1" has status <status>

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-6270_AC1 @D7
  Scenario: The NOTARY sends a request in review back to the applicant
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 requests a revision of request "R1"
    Then the response status is 200
    And request "R1" has status IN_PROGRESS
    When applicant1 uploads "sample2.pdf" to document A of request "R1"
    Then the response status is 200
    When applicant1 submits request "R1"
    Then the response status is 200
    And request "R1" reaches status IN_REVIEW

  @AC_SIMPL-6270_AC2 @AC_SIMPL-6270_AC4 @D7 @negative
  Scenario Outline: A revision can be asked only for a request in review
    Given applicant1 has an onboarding request "R1" in status <status>
    When notary1 requests a revision of request "R1"
    Then the response status is 400
    And the response is a Simpl problem
    And request "R1" has status <status>

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @AC_SIMPL-6273_AC1 @D7
  Scenario: The state machine allows the full path from creation to approval and refuses shortcuts
    Given applicant1 has an onboarding request "R1"
    When notary1 approves request "R1"
    Then the response status is 400
    When applicant1 uploads "sample.pdf" to document A of request "R1"
    And applicant1 submits request "R1"
    Then the response status is 200
    And request "R1" reaches status IN_REVIEW
    When applicant1 submits request "R1"
    Then the response status is 400
    When notary1 approves request "R1"
    Then the response status is 200
    When notary1 requests a revision of request "R1"
    Then the response status is 400
    And request "R1" has status APPROVED

  @AC_SIMPL-7929_AC1 @D17
  Scenario: A new request carries the identity attributes of its template
    Given the flow template is prepared with 2 identity attributes
    And applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends GET "/v1/onboardingRequests/{R1}/identityAttributes"
    Then the response status is 200
    And the response field "." has 2 items
    And the list "." of the response has an item whose "code" is "{IA1}"
    And the list "." of the response has an item whose "code" is "{IA2}"

  @AC_SIMPL-7929_AC2 @AC_SIMPL-7929_AC3 @D17
  Scenario: The NOTARY replaces the identity attributes of a request
    Given the flow template is prepared with 2 identity attributes
    And applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends PUT "/v1/onboardingRequests/{R1}/identityAttributes" with body:
      """
      [{"code": "{IA2}"}]
      """
    Then the response status is 204
    When notary1 sends GET "/v1/onboardingRequests/{R1}/identityAttributes"
    Then the response field "." has 1 item
    And the list "." of the response has an item whose "code" is "{IA2}"

  @AC_SIMPL-7929_AC4 @D17
  Scenario: The NOTARY empties the identity attributes of a request and can still approve it
    Given the flow template is prepared with 1 identity attribute
    And applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends PUT "/v1/onboardingRequests/{R1}/identityAttributes" with body:
      """
      []
      """
    Then the response status is 204
    When notary1 sends GET "/v1/onboardingRequests/{R1}/identityAttributes"
    Then the response field "." has 0 items
    When notary1 approves request "R1"
    Then the response status is 200
    And request "R1" has status APPROVED

  @AC_SIMPL-7929_AC5 @D17 @negative
  Scenario: Identity attribute codes unknown to the data space are refused on a request
    Given the flow template is prepared with 1 identity attribute
    And applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends PUT "/v1/onboardingRequests/{R1}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}, {"code": "NO-SUCH-ATTRIBUTE-{RID}"}]
      """
    Then the response status is 400
    When notary1 sends GET "/v1/onboardingRequests/{R1}/identityAttributes"
    Then the response field "." has 1 item

  @D17
  Scenario: The NOTARY may change identity attributes while the request is still in progress
    Given the flow template is prepared with 2 identity attributes
    And applicant1 has an onboarding request "R1"
    When notary1 sends PUT "/v1/onboardingRequests/{R1}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}]
      """
    Then the response status is 204

  @D17 @negative
  Scenario Outline: Identity attributes of a decided request cannot change
    Given the flow template is prepared with 2 identity attributes
    And applicant1 has an onboarding request "R1" in status <status>
    When notary1 sends PUT "/v1/onboardingRequests/{R1}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}]
      """
    Then the response status is 409
    When notary1 sends GET "/v1/onboardingRequests/{R1}/identityAttributes"
    Then the response field "." has 2 items

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @D17 @negative
  Scenario: Identity attributes of an unknown request answer 404
    Given the identity attribute codes are known
    When notary1 sends PUT "/v1/onboardingRequests/{UNKNOWN}/identityAttributes" with body:
      """
      [{"code": "{IA1}"}]
      """
    Then the response status is 404

  @D17 @ARCH-35 @negative
  Scenario: When the Identity Provider cannot be reached the approval answers 503 and the request stays in review
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    And the Identity Provider fails participant creation for request "R1" unreachable
    When notary1 approves request "R1"
    Then the response status is 503
    And the response is a Simpl problem
    And request "R1" has status IN_REVIEW
    And request "R1" field "participantId" is absent
    When notary1 adds the comment "still usable {RID}" to request "R1"
    Then the response status is one of 200, 201

  @D17 @negative
  Scenario: When the Identity Provider answers 500 the approval passes that status on and the request stays in review
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    And the Identity Provider fails participant creation for request "R1" with status 500
    When notary1 approves request "R1"
    Then the response status is 500
    And the response is a Simpl problem
    And the response shows no internal details
    And request "R1" has status IN_REVIEW

  @D19
  Scenario: Approval does not wait for a monetisation agreement
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 approves request "R1"
    Then the response status is 200
    And request "R1" has status APPROVED
    And request "R1" field "agreement" is absent
