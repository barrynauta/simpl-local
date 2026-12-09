@OFFB-25
Feature: OFFB-25 An operator requests a forced off-boarding when a check could not be performed

  Background:
    Given I am "operator1"

  @AC_OFFB-25_AC1 @D112 @D137
  Scenario: a forced request is recorded PENDING with the stopped attempt, the reason and an expiry after 3 working days
    Given participant P is ACTIVE
    And P can be forced
    When I look only at the calls from now on
    And I request a forced off-boarding of P
    Then the answer is 201
    And the answer matches the ForcedOffboardingRequest schema
    And the Location header is the path of the forced request
    And the forced request has state "PENDING"
    And the forced request was requested by "operator1" with the forced reason, based on the stopped attempt of P
    And expiresAt is 3 working days after requestedAt
    And no state-changing call was made for P
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-25_AC2 @API-38 @negative
  Scenario Outline: an invalid reason gives 400 and no request is recorded
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P with a reason of <n> <unit>
    Then the answer is 400 with problem type "invalidInput"
    And no forced request of P is recorded

    Examples:
      | n    | unit       |
      | 19   | characters |
      | 2001 | characters |
      | 30   | spaces     |

  @AC_OFFB-25_AC2 @D120 @negative
  Scenario: a body without reason gives 400 and no request is recorded
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P with the JSON body
      """
      {}
      """
    Then the answer is 400 with problem type "invalidInput"
    And no forced request of P is recorded

  @AC_OFFB-25_AC3 @negative
  Scenario: a latest attempt with a FAILED check is never overridden
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And P has an earlier attempt that ended STOPPED
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request of P is recorded

  @AC_OFFB-25_AC3 @negative
  Scenario: a participant without any attempt cannot be forced
    Given P is an ACTIVE consumer whose checks pass
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request of P is recorded

  @AC_OFFB-25_AC4 @negative
  Scenario Outline: an OFFBOARDING or OFFBOARDED participant cannot be forced
    Given participant P is ACTIVE
    And P can be forced
    And the Identity Provider now shows P with status <status>
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request of P is recorded

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-25_AC4 @negative
  Scenario: the governance authority cannot be forced
    Given participant P is ACTIVE
    And P is the governance authority
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request of P is recorded

  @AC_OFFB-25_AC5 @Q103 @negative
  Scenario: a second request while one is PENDING gives 409 resourceInUse
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" requests a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    And exactly one forced request of P is recorded

  @AC_OFFB-25_AC5 @negative
  Scenario: a request while an attempt runs gives 409 resourceInUse
    Given participant P is ACTIVE
    And P can be forced
    And the Contract Manager of agent "a" of P answers after 8 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background
    And I wait until agent "a" of P has been called
    And I request a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    And the background off-boarding of P answers 201
    And no forced request of P is recorded

  @AC_OFFB-25_AC6 @D146
  Scenario: a PENDING request is listed for states=PENDING
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I list the forced requests of P with states "PENDING"
    Then the answer is 200
    And the list holds the forced request of P with state "PENDING"

  @AC_OFFB-25_AC6 @AC_OFFB-26_AC4 @D146 @E107 @slow
  Scenario: after the short expiry the request is EXPIRED, no longer PENDING, and cannot be confirmed
    Given the calls go to the short-expiry backend
    And participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P
    Then the answer is 201
    When I wait 22 seconds
    And I list the forced requests of P
    Then the answer is 200
    And the list holds the forced request of P with state "EXPIRED"
    When I list the forced requests of P with states "PENDING"
    Then the list holds no forced request
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC7
  Scenario Outline: the requester or another operator cancels a PENDING request; a second cancellation gives 409
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "<canceller>" cancels the forced request of P
    Then the answer is 200
    And the forced request has state "CANCELLED"
    And cancelledBy is the subject of "<canceller>"
    When "<canceller>" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

    Examples:
      | canceller |
      | operator1 |
      | operator2 |

  @AC_OFFB-25_AC7 @negative
  Scenario: a CONFIRMED request cannot be cancelled
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    When "operator1" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC7 @E107 @slow @negative
  Scenario: an EXPIRED request cannot be cancelled
    Given the calls go to the short-expiry backend
    And participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P
    Then the answer is 201
    When I wait 22 seconds
    And "operator2" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC8 @negative
  Scenario: without IATTR_M the creation, the list and the cancellation give 403 and nothing changes
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I send the header "X-Correlation-Id" with the value "offb-{RID}-ac8"
    And I am "notary1"
    When I list the forced requests of P
    Then the answer is 403 with problem type "accessDenied"
    When "notary1" cancels the forced request of P
    Then the answer is 403 with problem type "accessDenied"
    And the forced request of P has state "PENDING"
    And a structured log line carries my correlation id, the participant id of P and the status 403

  @AC_OFFB-25_AC8 @negative
  Scenario: without IATTR_M a creation gives 403 and no request is recorded
    Given participant P is ACTIVE
    And P can be forced
    And I am "notary1"
    When I request a forced off-boarding of P
    Then the answer is 403 with problem type "accessDenied"
    And no forced request of P is recorded

  @AC_OFFB-25_AC8 @negative
  Scenario: without a token the creation, the list and the cancellation give 401 and nothing changes
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I am not authenticated
    When I request a forced off-boarding of P
    Then the answer is 401 with problem type "authenticationRequired"
    When I list the forced requests of P
    Then the answer is 401 with problem type "authenticationRequired"
    When I cancel the forced request id "{R}" of P
    Then the answer is 401 with problem type "authenticationRequired"
    And exactly one forced request of P is recorded
    And the forced request of P has state "PENDING"

  @AC_OFFB-25_AC9 @D120 @negative
  Scenario: a body not sent as application/json gives 415
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P with the content type "text/plain" and the body
      """
      {"reason": "The participant closed its business and its agent is gone, case GA-2026-117."}
      """
    Then the answer is 415 with problem type "unsupportedMediaType"
    And no forced request of P is recorded

  @AC_OFFB-25_AC10 @negative
  Scenario: an unknown participant gives 404 after the participant read
    Given participant Q does not exist
    When I request a forced off-boarding of Q
    Then the answer is 404 with problem type "resourceNotFound"
    And no state-changing call was made for Q

  @AC_OFFB-25_AC11 @negative
  Scenario: an Accept header without JSON gives 406 and no request is recorded
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P with the Accept header "text/html"
    Then the answer is 406 with problem type "notAcceptable"
    And no forced request of P is recorded

  @AC_OFFB-25_AC13 @negative
  Scenario: the Identity Provider cannot be reached: the creation gives 503 and no request is recorded
    Given participant P is ACTIVE
    And P can be forced
    And the Identity Provider cannot be reached when P is read
    When I request a forced off-boarding of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider can be read again for P
    Then no forced request of P is recorded

  @AC_OFFB-25_AC14 @negative
  Scenario: the list of an unknown participant gives 404, never an empty list
    Given participant Q does not exist
    When I list the forced requests of Q
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC15 @negative
  Scenario: the list with an Accept header without JSON gives 406
    Given participant P is ACTIVE
    When I list the forced requests of P with the Accept header "text/html"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-25_AC17 @D131 @negative
  Scenario: the list while the Identity Provider cannot be reached gives 503
    Given participant P is ACTIVE
    And the Identity Provider cannot be reached when P is read
    When I list the forced requests of P
    Then the answer is 503 with problem type "dependencyUnavailable"

  @AC_OFFB-25_AC18 @negative
  Scenario: cancelling a request of an unknown participant gives 404
    Given participant Q does not exist
    When I cancel the forced request id "3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11" of Q
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC18 @negative
  Scenario: cancelling an unknown request gives 404
    Given participant P is ACTIVE
    When I cancel the forced request id "3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11" of P
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC19 @negative
  Scenario: cancelling with an Accept header without JSON gives 406 and the request stays PENDING
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" cancels the forced request of P with the Accept header "text/html"
    Then the answer is 406 with problem type "notAcceptable"
    And the forced request of P has state "PENDING"

  @AC_OFFB-25_AC21 @negative
  Scenario: cancelling while the Identity Provider cannot be reached gives 503 and the request stays PENDING
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider cannot be reached when P is read
    When "operator2" cancels the forced request of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider can be read again for P
    Then the forced request of P has state "PENDING"

  @AC_OFFB-25_AC22 @D112 @E117 @E120
  Scenario: a request on Saturday counts from Monday 00:00 local time
    When the test clock is set to 2026-12-05T09:00:00Z
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P
    Then the answer is 201
    And expiresAt is "2026-12-09T23:00:00Z"

  @AC_OFFB-25_AC23 @D112 @E117 @E120
  Scenario: the local time of day is kept across the end of summer time
    When the test clock is set to 2026-10-23T12:00:00Z
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P
    Then the answer is 201
    And expiresAt is "2026-10-28T13:00:00Z"
