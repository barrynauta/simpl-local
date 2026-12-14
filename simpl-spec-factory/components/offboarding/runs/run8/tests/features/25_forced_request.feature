Feature: OFFB-25 A forced off-boarding is requested when a check could not be performed

  Background:
    Given I am "operator1"

  @AC_OFFB-25_AC1 @D112 @D137 @OFFB-25
  Scenario: the request is PENDING, based on the stopped attempt, and changes nothing
    Given P can be forced
    When I look only at the calls from now on
    And I request a forced off-boarding of P with reason "Agent is gone, contracts ended, letter of 2 December 2026."
    Then the answer is 201
    And the forced request is PENDING, asked by "operator1", based on the last attempt, with reason "Agent is gone, contracts ended, letter of 2 December 2026."
    And expiresAt is 3 working days after requestedAt in Europe/Brussels
    And the timestamps of the forced request have at most microsecond precision
    And the Location header is the path of the forced request of P
    And no write call was made for P
    And no Contract Manager was called for P
    And the Catalogue was not called for P

  @AC_OFFB-25_AC2 @NFR-04 @negative @OFFB-25
  Scenario Outline: an invalid reason records no request
    Given P can be forced
    When I request a forced off-boarding of P with the body <body>
    Then the answer is 400 with problem type "invalidInput"
    And P has no forced request

    Examples:
      | body                                                          |
      | {}                                                            |
      | {"reason": "too short 19 chars."}                             |
      | {"reason": "                        "}                        |
      | REASON_2001                                                   |
      | {"reason": "Long enough reason for the request.", "extra": 1} |

  @D120 @negative @OFFB-25
  Scenario: a creation with no body at all is 400
    Given P can be forced
    When I request a forced off-boarding of P with no body
    Then the answer is 400 with problem type "invalidInput"
    And P has no forced request

  @AC_OFFB-25_AC3 @negative @OFFB-25
  Scenario: an older NOT_POSSIBLE attempt does not count once the latest attempt FAILED
    Given P can be forced
    And the Contract Manager of agent "a" of P now reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And P has no forced request

  @AC_OFFB-25_AC3 @negative @OFFB-25
  Scenario: a FAILED check can never be forced
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And the Catalogue answers 409 for P
    When I off-board P
    And I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And P has no forced request

  @AC_OFFB-25_AC3 @negative @OFFB-25
  Scenario: without an attempt there is nothing to force
    Given P is an ACTIVE consumer whose checks pass
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And P has no forced request

  @AC_OFFB-25_AC4 @negative @OFFB-25
  Scenario Outline: a participant that is not ACTIVE, or is the authority, cannot be forced
    Given P can be forced
    And <state>
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And P has no forced request

    Examples:
      | state                                               |
      | P has status "OFFBOARDING" at the Identity Provider |
      | P has status "OFFBOARDED" at the Identity Provider  |
      | P is the governance authority                       |

  @AC_OFFB-25_AC5 @D132 @negative @OFFB-25
  Scenario: a second request while one is pending
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" requests a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    And P has exactly 1 forced requests

  @AC_OFFB-25_AC5 @D132 @slow @negative @OFFB-25
  Scenario: a request while an attempt runs
    Given P can be forced
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations after 6 seconds
    And I look only at the calls from now on
    When I start the off-boarding of P in the background
    And I wait until the agent "a" of P has been called
    And "operator2" requests a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    When the background call has answered
    Then P has no forced request

  @AC_OFFB-25_AC6 @E107 @D112 @D146 @slow @OFFB-25
  Scenario: an unconfirmed request expires and cannot be confirmed
    Given the calls go to the short-expiry backend
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I list the forced requests of P with states "PENDING"
    Then the list holds the request with state "PENDING"
    When I wait 25 seconds
    And I list the forced requests of P
    Then the list holds the request with state "EXPIRED"
    When I list the forced requests of P with states "PENDING"
    Then the list does not hold the request
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @D146 @E117 @OFFB-25
  Scenario: a passed expiresAt shows EXPIRED at once
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the test clock is moved 10 days ahead
    When I list the forced requests of P
    Then the list holds the request with state "EXPIRED"
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC7 @OFFB-25
  Scenario Outline: any operator may cancel a pending request, only once
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "<user>" cancels the forced request of P
    Then the answer is 200
    And the forced request is "CANCELLED", cancelled by "<user>"
    When "operator3" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

    Examples:
      | user      |
      | operator1 |
      | operator2 |

  @AC_OFFB-25_AC7 @OFFB-25
  Scenario: a confirmed request cannot be cancelled
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    And "operator1" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC7 @D146 @OFFB-25
  Scenario: an expired request cannot be cancelled
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the test clock is moved 10 days ahead
    When "operator1" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC8 @OWA-API5 @negative @OFFB-25
  Scenario Outline: the forced operations need IATTR_M and a token
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When <who> calls the <operation> of P
    Then the answer is <status> with problem type "<type>"
    And P still has one PENDING forced request

    Examples:
      | who        | operation    | status | type                   |
      | "notary1"  | creation     | 403    | accessDenied           |
      | "notary1"  | list         | 403    | accessDenied           |
      | "other1"   | cancellation | 403    | accessDenied           |
      | "no token" | creation     | 401    | authenticationRequired |
      | "no token" | list         | 401    | authenticationRequired |
      | "no token" | cancellation | 401    | authenticationRequired |

  @AC_OFFB-25_AC9 @D120 @negative @OFFB-25
  Scenario: a creation body that is not application/json is 415
    Given P can be forced
    When I request a forced off-boarding of P with the content type "text/plain"
    Then the answer is 415 with problem type "unsupportedMediaType"
    And P has no forced request

  @AC_OFFB-25_AC10 @AC_OFFB-25_AC14 @negative @OFFB-25
  Scenario: an unknown participant is 404 on creation and on the list
    Given P is unknown to the Identity Provider
    When I request a forced off-boarding of P
    Then the answer is 404 with problem type "resourceNotFound"
    When I list the forced requests of P
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC11 @AC_OFFB-25_AC15 @negative @OFFB-25
  Scenario: an Accept header without JSON is 406 on creation and list
    Given P can be forced
    When I request a forced off-boarding of P with the header "Accept" set to "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And P has no forced request
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests" with the header "Accept" set to "application/xml"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-25_AC13 @AC_OFFB-25_AC17 @D131 @negative @OFFB-25
  Scenario: the Identity Provider down: 503 on creation and list, nothing recorded
    Given P can be forced
    And the Identity Provider cannot be reached for P
    When I request a forced off-boarding of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    When I list the forced requests of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider can be reached again for P
    Then P has no forced request

  @AC_OFFB-25_AC18 @OWA-API1 @negative @OFFB-25
  Scenario: cancelling an unknown request or participant is 404
    Given P can be forced
    When I send "POST" to "/participants/{P}/forcedOffboardingRequests/{RAND}/cancellation"
    Then the answer is 404 with problem type "resourceNotFound"
    When I send "POST" to "/participants/{RAND}/forcedOffboardingRequests/{RAND}/cancellation"
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC19 @negative @OFFB-25
  Scenario: an Accept header without JSON on a cancellation is 406 and changes nothing
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I cancel the forced request of P with the header "Accept" set to "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And P still has one PENDING forced request

  @AC_OFFB-25_AC21 @D131 @negative @OFFB-25
  Scenario: the Identity Provider down on a cancellation is 503 and changes nothing
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider cannot be reached for P
    When "operator1" cancels the forced request of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider can be reached again for P
    Then P still has one PENDING forced request

  @AC_OFFB-25_AC22 @E117 @D112 @OFFB-25
  Scenario: a Saturday request counts from Monday 00:00
    Given the test clock is set to "2026-12-05T09:00:00Z"
    And P can be forced
    When "operator1" requests a forced off-boarding of P
    Then the answer is 201
    And expiresAt is "2026-12-09T23:00:00Z" within 0 seconds

  @AC_OFFB-25_AC23 @E117 @D112 @OFFB-25
  Scenario: the local time of day is kept across the end of summer time
    Given the test clock is set to "2026-10-23T12:00:00Z"
    And P can be forced
    When "operator1" requests a forced off-boarding of P
    Then the answer is 201
    And expiresAt is "2026-10-28T13:00:00Z" within 120 seconds

  @AC_OFFB-25_AC18 @OWA-API1 @negative @OFFB-25
  Scenario: the request of another participant cannot be cancelled under P
    Given P can be forced
    And Q can be forced
    And "operator1" has requested a forced off-boarding of Q
    When "operator2" cancels the forced request of Q under the path of P
    Then the answer is 404 with problem type "resourceNotFound"
    And Q still has one PENDING forced request
