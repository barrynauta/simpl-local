@lifecycle
Feature: The state machine of an onboarding request

  IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED (D7). Every illegal move answers 400
  'Operation not permitted' (D7 amended 9 Dec). Submit answers 200 with the full request (D9).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-10821_AC1 @D9 @D7
  Scenario: Submit without rules moves the request straight to IN_REVIEW
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "status.value" is "IN_REVIEW"
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-7924_AC1 @D9 @D8
  Scenario: Submit with a rule on an uploaded document moves the request to EVALUATING
    Given the validation service answers "SUCCESS" for "slow" after 6000 ms
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "slow"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"

  @AC_SIMPL-7924_AC2 @AC_SIMPL-10820_AC1 @D8 @D9
  Scenario: Resubmitting after a return for correction with an updated document evaluates again
    Given the validation service answers "REJECTED" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And the validation service answers "SUCCESS" for "v" after 4000 ms
    And "applicant1" has uploaded the file "statutes-v2.pdf" as the document "Statutes" of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "C1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-10820_AC2 @D8
  Scenario: Resubmitting with a FAULT execution from an earlier round evaluates it again
    Given the validation service answers "REJECTED" for "r"
    And the validation service answers status 500 for "f"
    And the template has a rule "REQ"
      """
      {"type": "content", "document": "Statutes", "uri": "r", "required": true}
      """
    And the template has a rule "OPT"
      """
      {"type": "content", "document": "Main document", "uri": "f"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has uploaded the document "Main document" of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And the validation service answers "SUCCESS" for "f" after 4000 ms
    And the validation service answers "SUCCESS" for "r"
    And "applicant1" has uploaded the file "statutes-v2.pdf" as the document "Statutes" of "R1"
    When "applicant1" submits "R1"
    Then the response field "status.value" is "EVALUATING"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "OPT" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-10820_AC3 @D8
  Scenario: Resubmitting after a revision with every execution SUCCESS and nothing changed goes straight to IN_REVIEW
    Given the validation service answers "SUCCESS" for "ok"
    And the template has a rule "OK1"
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the rule "OK1" of "R1" has the execution status "SUCCESS"
    And "notary1" has requested a revision of "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the response field "status.value" is "IN_REVIEW"
    And the request "R1" has status "IN_REVIEW"
    And the validation service was not called for "ok"

  @D8
  Scenario: Resubmitting after a document change re-runs only the changed document and goes to IN_REVIEW
    Given the validation service answers "SUCCESS" for "ok"
    And the validation service answers "REJECTED" for "bad"
    And the template has a rule "OK1"
      """
      {"type": "content", "document": "Main document", "uri": "ok"}
      """
    And the template has a rule "BAD"
      """
      {"type": "content", "document": "Statutes", "uri": "bad", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has uploaded the document "Main document" of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And I save the execution end of the rule "OK1" of "R1" as "END"
    And the validation service answers "SUCCESS" for "bad"
    And "applicant1" has uploaded the file "statutes-v2.pdf" as the document "Statutes" of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the execution end of the rule "OK1" of "R1" is still the saved "END"

  @D8
  Scenario: A REJECTED execution is not re-run when its document did not change
    Given the validation service answers "REJECTED" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And I mark the stub journal
    When "applicant1" submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"
    And the validation service was not called for "v"

  @AC_SIMPL-7924_AC3 @AC_SIMPL-10820_AC4 @AC_SIMPL-10821_AC2 @D7 @negative
  Scenario Outline: Submit outside IN_PROGRESS answers 400 'Operation not permitted': <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" submits "R1"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Operation not permitted"
    And the request "R1" has status "<status>"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D7 @negative
  Scenario: Submit while evaluating answers 400
    Given "applicant1" has an onboarding request "R1" in status "EVALUATING"
    When "applicant1" submits "R1"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Operation not permitted"

  @D9 @negative
  Scenario: Submit with a mandatory document missing answers 400 and nothing changes
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" submits "R1"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Missing mandatory documents"
    And the request "R1" has status "IN_PROGRESS"

  @D6 @negative
  Scenario: The NOTARY cannot submit an applicant's request
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/submit"
    Then the response is an error with status 403
    And the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-5504_AC1 @D7 @D17
  Scenario: The NOTARY approves a request in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And the request "R1" has status "APPROVED"

  @AC_SIMPL-5504_AC3 @AC_SIMPL-5504_AC5 @D7 @negative
  Scenario Outline: Approving a request in status <status> answers 400 and nothing changes
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Operation not permitted"
    And the request "R1" has status "<status>"

    Examples:
      | status      |
      | APPROVED    |
      | REJECTED    |
      | IN_PROGRESS |

  @AC_SIMPL-5504_AC4 @D5 @negative
  Scenario: Approving an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/approve"
    Then the response is a problem "notFound" with status 404

  @AC_SIMPL-5505_AC1 @D7
  Scenario: The NOTARY rejects a request in review with a cause
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      {"rejectionCause": "Statutes unsigned {RID}"}
      """
    Then the response status is 200
    And the request "R1" has status "REJECTED"
    And the request "R1" field "rejectionCause" is "Statutes unsigned {RID}"

  @AC_SIMPL-5505_AC2 @D7 @negative
  Scenario Outline: A rejection with <case> answers 400 and nothing changes
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the request "R1" has status "IN_REVIEW"

    Examples:
      | case               | body                                |
      | no cause           | {}                                  |
      | an empty cause     | {"rejectionCause": ""}              |
      | a cause too long   | {"rejectionCause": "{STR:256:r}"}   |

  @D7
  Scenario: A rejection cause of 255 characters is accepted
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      {"rejectionCause": "{STR:255:r}"}
      """
    Then the response status is 200

  @AC_SIMPL-5505_AC4 @AC_SIMPL-5505_AC6 @D7 @negative
  Scenario Outline: Rejecting a request in status <status> answers 400 and nothing changes
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      {"rejectionCause": "Again {RID}"}
      """
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Operation not permitted"
    And the request "R1" has status "<status>"

    Examples:
      | status      |
      | REJECTED    |
      | APPROVED    |
      | IN_PROGRESS |

  @AC_SIMPL-5505_AC5 @D5 @negative
  Scenario: Rejecting an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/reject" with the body
      """
      {"rejectionCause": "Unknown {RID}"}
      """
    Then the response is a problem "notFound" with status 404

  @AC_SIMPL-6270_AC1 @D7
  Scenario: The NOTARY requests a revision of a request in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response status is 200
    And the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-6270_AC2 @AC_SIMPL-6270_AC4 @D7 @negative
  Scenario Outline: A revision request in status <status> answers 400 'Operation not permitted'
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Operation not permitted"
    And the request "R1" has status "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @AC_SIMPL-6270_AC5 @D5 @negative
  Scenario: A revision request on an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/requestRevision"
    Then the response is a problem "notFound" with status 404

  @AC_SIMPL-6273_AC1 @D7 @negative
  Scenario Outline: The state machine refuses <action> on an EVALUATING request
    Given "applicant1" has an onboarding request "R1" in status "EVALUATING"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/<action>" with the body
      """
      {"rejectionCause": "x"}
      """
    Then the response is a problem "badRequest" with status 400
    And the request "R1" has status "EVALUATING"

    Examples:
      | action          |
      | approve         |
      | reject          |
      | requestRevision |

  @AC_SIMPL-6273_AC2 @D7
  Scenario: Every status change sets the time of the last status change
    Given "applicant1" has an onboarding request "R1"
    And I save the request "R1" field "lastStatusUpdateTimestamp" as "T0"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And 1 seconds have passed
    When "applicant1" submits "R1"
    Then the request "R1" field "lastStatusUpdateTimestamp" differs from the saved "T0"
    And I save the request "R1" field "lastStatusUpdateTimestamp" as "T1"
    And 1 seconds have passed
    And "notary1" has requested a revision of "R1"
    And the request "R1" field "lastStatusUpdateTimestamp" differs from the saved "T1"

  @D7
  Scenario: Uploading a document does not change the time of the last status change
    Given "applicant1" has an onboarding request "R1"
    And I save the request "R1" field "lastStatusUpdateTimestamp" as "T0"
    And 1 seconds have passed
    When "applicant1" has uploaded all mandatory documents of "R1"
    Then the request "R1" field "lastStatusUpdateTimestamp" is still the saved "T0"
