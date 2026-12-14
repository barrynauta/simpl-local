Feature: The NOTARY decides on a request: approve, reject, request a revision (state machine)
  The NOTARY decides only from IN_REVIEW. APPROVED and REJECTED are final. Every illegal status move
  answers 400 "Operation not permitted" (D7 as amended 9 Dec 2026, CORRECTIONS). Approval creates the
  participant in the Identity Provider and assigns the request's identity attributes in the Security
  Attributes Provider (D17 as settled).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ approve (SIMPL-5504)

  @AC_SIMPL-5504_AC1 @D7 @D17 @D29 @D28 @DDD-12
  Scenario: The NOTARY approves a request in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And I mark the stub journal
    When "notary1" approves "R1"
    Then the response status is 200
    And the response field "status.value" is "APPROVED"
    And the response field "status.label" is "approved" ignoring case
    And the request "R1" has the status "APPROVED"
    And the request "R1" field "participantId" is present
    And the Identity Provider received 1 participant creation call since the mark
    And the Security Attributes Provider received 1 attribute assignment call since the mark
    And the last attribute assignment since the mark carries the codes "ONB_TEST_ALPHA"
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "USER"
    And that business log line shows the move from "IN_REVIEW" to "APPROVED"

  @AC_SIMPL-5504_AC2 @D26 @E2 @OWASP-02 @negative
  Scenario Outline: <user> without the NOTARY role cannot approve
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "<user>" sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the gateway refuses the call with status 403
    And the request "R1" has the status "IN_REVIEW"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |
      | other1     |

  @AC_SIMPL-5504_AC3 @AC_SIMPL-5504_AC5 @D7 @negative
  Scenario Outline: Approving a request that is already <status> answers 400 and changes nothing
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" approves "R1"
    Then the response is a problem "operationNotPermitted" with status 400
    And the problem detail contains "Operation not permitted"
    And the request "R1" has the status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-5504_AC4 @D5 @negative
  Scenario: Approving an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/approve"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ reject (SIMPL-5505)

  @AC_SIMPL-5505_AC1 @D7 @D29
  Scenario: The NOTARY rejects a request in review with a cause
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And I mark the stub journal
    When "notary1" rejects "R1" with the cause "Statutes are not signed {RID}"
    Then the response status is 200
    And the response field "status.value" is "REJECTED"
    And the request "R1" has the status "REJECTED"
    And the request "R1" field "rejectionCause" is "Statutes are not signed {RID}"
    And the Identity Provider received 0 participant creation calls since the mark
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "USER"
    And that business log line shows the move from "IN_REVIEW" to "REJECTED"

  @AC_SIMPL-5505_AC2 @D7 @negative
  Scenario Outline: Rejecting without a valid cause answers 400 (<case>)
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has the status "IN_REVIEW"

    Examples:
      | case          | body                     |
      | no cause      | {}                       |
      | null cause    | {"rejectionCause": null} |
      | empty cause   | {"rejectionCause": ""}   |

  @AC_SIMPL-5505_AC3 @D26 @E2 @OWASP-02 @negative
  Scenario Outline: <user> without the NOTARY role cannot reject
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "<user>" sends POST "/v1/onboardingRequests/{R1.id}/reject" with the body
      """
      {"rejectionCause": "Not allowed {RID}"}
      """
    Then the gateway refuses the call with status 403
    And the request "R1" has the status "IN_REVIEW"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |

  @AC_SIMPL-5505_AC4 @AC_SIMPL-5505_AC6 @D7 @negative
  Scenario Outline: Rejecting a request that is already <status> answers 400 and changes nothing
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" rejects "R1" with the cause "Second decision {RID}"
    Then the response is a problem "operationNotPermitted" with status 400
    And the problem detail contains "Operation not permitted"
    And the request "R1" has the status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-5505_AC5 @D5 @negative
  Scenario: Rejecting an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/reject" with the body
      """
      {"rejectionCause": "Unknown {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ request a revision (SIMPL-6270)

  @AC_SIMPL-6270_AC1 @D7 @D29
  Scenario: The NOTARY requests a revision: the same request goes back to IN_PROGRESS
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" requests a revision of "R1"
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "status.value" is "IN_PROGRESS"
    And the request "R1" has the status "IN_PROGRESS"
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "USER"
    And that business log line shows the move from "IN_REVIEW" to "IN_PROGRESS"

  @AC_SIMPL-6270_AC2 @D7 @negative
  Scenario Outline: A revision of a request in <status> answers 400 "Operation not permitted"
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" requests a revision of "R1"
    Then the response is a problem "operationNotPermitted" with status 400
    And the problem detail contains "Operation not permitted"
    And the request "R1" has the status "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |

  @AC_SIMPL-6270_AC3 @D5 @D26 @E2 @OWASP-02 @negative
  Scenario Outline: <user> without the NOTARY role cannot request a revision (403, D5)
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "<user>" sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the gateway refuses the call with status 403
    And the request "R1" has the status "IN_REVIEW"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |

  @AC_SIMPL-6270_AC4 @D7 @negative
  Scenario Outline: A revision of a request that is already <status> answers 400
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" requests a revision of "R1"
    Then the response is a problem "operationNotPermitted" with status 400
    And the request "R1" has the status "<status>"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-6270_AC5 @D5 @negative
  Scenario: A revision of an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/requestRevision"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ the state machine (SIMPL-6273)

  @AC_SIMPL-6273_AC1 @AC_SIMPL-5504_AC5 @AC_SIMPL-5505_AC6 @D7 @DDD-12 @negative
  Scenario Outline: The NOTARY's <action> on a request in <status> is refused with 400
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/<action>"
    Then the response is a problem "operationNotPermitted" with status 400
    And the problem detail contains "Operation not permitted"
    And the request "R1" has the status "<status>"

    Examples:
      | status      | action             |
      | IN_PROGRESS | approve            |
      | IN_PROGRESS | evaluateFaultRules |
      | EVALUATING  | approve            |
      | EVALUATING  | evaluateFaultRules |
      | APPROVED    | evaluateFaultRules |
      | REJECTED    | evaluateFaultRules |

  @AC_SIMPL-6273_AC1 @D7 @negative
  Scenario Outline: Rejecting a request in <status> is refused with 400
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" rejects "R1" with the cause "Too early {RID}"
    Then the response is a problem "operationNotPermitted" with status 400
    And the request "R1" has the status "<status>"

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |

  @AC_SIMPL-6273_AC2 @D7
  Scenario: Every status change records the time of the latest status change
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" reads "R1"
    And I save the response field "lastStatusUpdateTimestamp" as "T0"
    And 2 seconds have passed
    When "notary1" requests a revision of "R1"
    And "notary1" reads "R1"
    Then the response field "lastStatusUpdateTimestamp" differs from "{T0}"

  # ------------------------------------------------------------------ approval and its neighbours (D17)

  @D17 @D8
  Scenario: The approval passes the identity attributes the NOTARY chose to the Security Attributes Provider
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to "ONB_TEST_BETA, ONB_TEST_GAMMA"
    And I mark the stub journal
    When "notary1" approves "R1"
    Then the response status is 200
    And the last attribute assignment since the mark carries the codes "ONB_TEST_BETA, ONB_TEST_GAMMA"

  @D17
  Scenario: Approval with an empty set of identity attributes creates the participant and skips the assignment
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to ""
    And I mark the stub journal
    When "notary1" approves "R1"
    Then the response status is 200
    And the request "R1" has the status "APPROVED"
    And the Identity Provider received 1 participant creation call since the mark
    And the Security Attributes Provider received 0 attribute assignment calls since the mark

  @D17 @D23 @ARCH-35 @ARCH-06 @API-44 @negative
  Scenario: The Identity Provider is unreachable: approval answers 503 and the request stays in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider is unreachable for participant creation
    When "notary1" approves "R1"
    Then the response is a problem with status 503
    And the response reveals no internals
    And the request "R1" has the status "IN_REVIEW"

  @D17 @ARCH-35 @negative
  Scenario: The Identity Provider answers 500: approval answers the dependency's status and the request stays in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers participant creation with status 500
    When "notary1" approves "R1"
    Then the response status is 500
    And the response reveals no internals
    And the request "R1" has the status "IN_REVIEW"

  @D17 @D23 @ARCH-35 @negative
  Scenario: The Security Attributes Provider is unreachable: approval answers 503, nothing is committed, no compensation
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Security Attributes Provider is unreachable for the attribute assignment
    And I mark the stub journal
    When "notary1" approves "R1"
    Then the response is a problem with status 503
    And the request "R1" has the status "IN_REVIEW"
    And the Identity Provider received 0 participant deletion calls since the mark

  @D17 @ARCH-35 @negative
  Scenario: The Security Attributes Provider answers 500: approval answers the dependency's status
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the Security Attributes Provider answers the attribute assignment with status 500
    When "notary1" approves "R1"
    Then the response status is 500
    And the request "R1" has the status "IN_REVIEW"

  # ------------------------------------------------------------------ credentialId (D18 as amended) and the timeframe (D12)

  @D18
  Scenario Outline: <user> stores a valid credentialId on a request in <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "<user>" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{B58:48}"}
      """
    Then the response status is 200
    And the response field "credentialId" matches "^[1-9A-HJ-NP-Za-km-z]+$"
    And the request "R1" field "credentialId" is present

    Examples:
      | user       | status      |
      | applicant1 | APPROVED    |
      | notary1    | APPROVED    |
      | notary1    | IN_PROGRESS |
      | applicant1 | IN_REVIEW   |

  @D18 @negative
  Scenario Outline: A credentialId that is not base58btc of exactly 48 bytes answers 400 (<case>)
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "<value>"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "credentialId" is absent or null

    Examples:
      | case                 | value          |
      | 32 bytes             | {B58:32}       |
      | 49 bytes             | {B58:49}       |
      | not base58 alphabet  | 0OIl{B58:44}   |

  @D18 @D6 @negative
  Scenario: Another applicant cannot set the credentialId of a request it does not own
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "applicant2" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{B58:48}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R1" field "credentialId" is absent or null

  @D12
  Scenario Outline: The NOTARY changes the expiration timeframe of a request in <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 3, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 200
    And the request "R1" field "expirationTimeframe" is "3"
    And the request "R1" field "expirationTimeframeTimeUnit" is "YEAR"

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |
      | APPROVED    |

  @D12 @negative
  Scenario Outline: An expiration timeframe outside 0 to 1000 HOUR, DAY or YEAR answers 400 (<case>)
    Given "applicant1" has an onboarding request "R1"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "expirationTimeframeTimeUnit" is "DAY"

    Examples:
      | case         | body                                                                    |
      | above 1000   | {"expirationTimeframe": 1001, "expirationTimeframeTimeUnit": "DAY"}     |
      | negative     | {"expirationTimeframe": -1, "expirationTimeframeTimeUnit": "DAY"}       |
      | unknown unit | {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "MINUTE"}     |

  @D12 @D6 @negative
  Scenario: The applicant may not change the expiration timeframe
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 1, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
