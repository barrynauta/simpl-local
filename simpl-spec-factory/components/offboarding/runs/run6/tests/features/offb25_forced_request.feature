Feature: OFFB-25 The Governance Authority requests a forced off-boarding when a check could not be performed

  Background:
    Given I am "operator1"

  @AC_OFFB-25_AC1 @OFFB-25 @D152 @D112
  Scenario: a request is recorded as PENDING and nothing else changes
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And I look only at the calls from now on
    When "operator1" requests a forced off-boarding of P
    Then the answer is 201
    And the Location header is a path to the forced request in the body
    And state is "PENDING"
    And requestedBy is the subject of "operator1"
    And basedOnOffboardingId is the id of "A0"
    And expiresAt is 3 working days after requestedAt
    And the Identity Provider shows P with status "ACTIVE"
    And no state-changing call was sent for P to any neighbour or agent
    And no Contract Manager was called for P
    And the Catalogue was not called for P

  @AC_OFFB-25_AC2 @OFFB-25 @negative @D120 @Q103
  Scenario Outline: a reason that is missing, too short, only spaces or too long gives 400 and records nothing
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    When <request>
    Then the answer is 400 with problem type "invalidInput"
    And no forced request is recorded for P

    Examples:
      | request                                                                  |
      | "operator1" requests a forced off-boarding of P without a reason         |
      | "operator1" requests a forced off-boarding of P with a reason of 19 characters   |
      | "operator1" requests a forced off-boarding of P with a reason of 2001 characters |

  @AC_OFFB-25_AC2 @OFFB-25 @negative
  Scenario: a reason of spaces only gives 400
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    When "operator1" requests a forced off-boarding of P with the reason "                              "
    Then the answer is 400 with problem type "invalidInput"
    And no forced request is recorded for P

  @AC_OFFB-25_AC3 @OFFB-25 @negative
  Scenario: a latest attempt with a FAILED check is never overridden
    Given P is an ACTIVE consumer whose checks pass
    And P has a stopped attempt with a FAILED contract check
    When "operator1" requests a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request is recorded for P

  @AC_OFFB-25_AC3 @OFFB-25 @negative
  Scenario: a participant without an attempt cannot be forced
    Given P is an ACTIVE consumer whose checks pass
    When "operator1" requests a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request is recorded for P

  @AC_OFFB-25_AC4 @OFFB-25 @negative
  Scenario Outline: an OFFBOARDING or OFFBOARDED participant cannot be forced
    Given participant P has the status "<status>"
    When "operator1" requests a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request is recorded for P

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-25_AC4 @OFFB-25 @negative
  Scenario: the governance authority cannot be forced
    Given participant P is the governance authority
    When "operator1" requests a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And no forced request is recorded for P

  @AC_OFFB-25_AC5 @OFFB-25 @negative
  Scenario: a second request while one is PENDING gives 409 resourceInUse
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator1" requests a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    And the forced requests of P are listed with states "PENDING" and I find 1 requests

  @AC_OFFB-25_AC5 @OFFB-25 @negative @slow
  Scenario: a request while an attempt is running gives 409 resourceInUse
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    And "operator1" requests a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    And no forced request is recorded for P

  @AC_OFFB-25_AC6 @OFFB-25 @E117 @E120 @D146
  Scenario: a request is listed as PENDING and after 3 working days as EXPIRED, and cannot be confirmed
    Given P is an ACTIVE consumer whose checks pass
    And the test clock is set to "2026-11-02T09:00:00Z"
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    Then the forced requests of P are listed with states "PENDING" and I find 1 requests
    Given the test clock is set to "2026-11-06T09:00:00Z"
    Then the forced requests of P are listed with states "PENDING" and I find 0 requests
    And the request "R" of P has the state "EXPIRED"
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC7 @OFFB-25 @negative
  Scenario: the requester or another operator can cancel, a second cancellation gives 409
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" cancels the forced request of P
    Then the answer is 200
    And state is "CANCELLED"
    And cancelledBy is the subject of "operator2"
    When "operator1" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC7 @OFFB-25 @negative
  Scenario: the requester can cancel their own request
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator1" cancels the forced request of P
    Then the answer is 200
    And state is "CANCELLED"
    And cancelledBy is the subject of "operator1"

  @AC_OFFB-25_AC7 @OFFB-25 @negative
  Scenario: a CONFIRMED request cannot be cancelled
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And "operator2" confirms the forced request of P
    When "operator1" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC8 @OFFB-25 @negative @OWA-API3
  Scenario Outline: without the role IATTR_M the calls give 403, without a token 401, and nothing changes
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I am "<user>"
    When I send "<method>" to "<path>"
    Then the answer is <code> with problem type "<ptype>"
    And the request "R" of P has the state "PENDING"

    Examples:
      | user    | method | path                                                  | code | ptype                  |
      | notary1 | POST   | /v1/participants/{P}/forcedOffboardingRequests        | 403  | accessDenied           |
      | notary1 | GET    | /v1/participants/{P}/forcedOffboardingRequests        | 403  | accessDenied           |
      | notary1 | POST   | /v1/participants/{P}/forcedOffboardingRequests/{R}/cancellation | 403 | accessDenied     |

  @AC_OFFB-25_AC8 @OFFB-25 @negative @OWA-API3
  Scenario Outline: without a token the calls give 401
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I am not authenticated
    When I send "<method>" to "<path>"
    Then the answer is 401 with problem type "authenticationRequired"

    Examples:
      | method | path                                                           |
      | POST   | /v1/participants/{P}/forcedOffboardingRequests                 |
      | GET    | /v1/participants/{P}/forcedOffboardingRequests                 |
      | POST   | /v1/participants/{P}/forcedOffboardingRequests/{R}/cancellation |

  @AC_OFFB-25_AC9 @OFFB-25 @negative @D120
  Scenario: a body that is not application/json gives 415
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests" with content type "text/plain" and body 'reason'
    Then the answer is 415 with problem type "unsupportedMediaType"

  @AC_OFFB-25_AC10 @OFFB-25 @negative
  Scenario: an unknown participant gives 404 and records nothing
    Given no participant P exists in the Identity Provider
    When "operator1" requests a forced off-boarding of P
    Then the answer is 404 with problem type "resourceNotFound"
    And the answer is 404 in the problem form

  @AC_OFFB-25_AC11 @OFFB-25 @negative
  Scenario: an Accept header that allows no JSON gives 406
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests" with the header "Accept" set to "text/html" and JSON '{"reason": "A reason of more than twenty characters"}'
    Then the answer is 406 with problem type "notAcceptable"
    And no forced request is recorded for P

  @AC_OFFB-25_AC13 @OFFB-25 @negative @D131
  Scenario: the Identity Provider cannot be reached: 503 on creation
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And the Identity Provider answers 503 to the read of P
    When "operator1" requests a forced off-boarding of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And the answer is 503 in the problem form

  @AC_OFFB-25_AC14 @OFFB-25 @negative @D131
  Scenario: listing for an unknown participant gives 404, never an empty list
    Given no participant P exists in the Identity Provider
    When I list the forced requests of P
    Then the answer is 404 with problem type "resourceNotFound"
    And the answer is 404 in the problem form

  @AC_OFFB-25_AC15 @OFFB-25 @negative
  Scenario: listing with an Accept header that allows no JSON gives 406
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/v1/participants/{P}/forcedOffboardingRequests" with the header "Accept" set to "text/html"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-25_AC17 @OFFB-25 @negative @D131
  Scenario: listing while the Identity Provider cannot be reached gives 503
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the read of P
    When I list the forced requests of P
    Then the answer is 503 with problem type "dependencyUnavailable"

  @AC_OFFB-25_AC18 @OFFB-25 @negative
  Scenario: cancelling a request that does not exist gives 404
    Given P is an ACTIVE consumer whose checks pass
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/10ad0000-0000-4000-8000-000000000404/cancellation"
    Then the answer is 404 with problem type "resourceNotFound"
    And the answer is 404 in the problem form

  @AC_OFFB-25_AC18 @OFFB-25 @negative
  Scenario: cancelling for an unknown participant gives 404
    Given no participant P exists in the Identity Provider
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/10ad0000-0000-4000-8000-000000000404/cancellation"
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC19 @OFFB-25 @negative
  Scenario: cancelling with an Accept header that allows no JSON gives 406 and the request stays PENDING
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/{R}/cancellation" with the header "Accept" set to "text/html"
    Then the answer is 406 with problem type "notAcceptable"
    And the request "R" of P has the state "PENDING"

  @AC_OFFB-25_AC21 @OFFB-25 @negative
  Scenario: cancelling while the Identity Provider cannot be reached gives 503 and the request stays PENDING
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider answers 503 to the read of P
    When "operator1" cancels the forced request of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider can be reached again for P
    Then the request "R" of P has the state "PENDING"

  @AC_OFFB-25_AC22 @OFFB-25 @A36 @E117 @E120 @D112
  Scenario: a request made on a Saturday counts from Monday and expires after three working days
    Given P is an ACTIVE consumer whose checks pass
    And the test clock is set to "2026-12-05T09:00:00Z"
    And P can be forced
    When "operator1" requests a forced off-boarding of P
    Then the answer is 201
    And expiresAt is "2026-12-09T23:00:00Z" within 1 seconds

  @AC_OFFB-25_AC23 @OFFB-25 @A36 @E117 @E120 @D112
  Scenario: the local time of day is kept across the end of summer time
    Given P is an ACTIVE consumer whose checks pass
    And the test clock is set to "2026-10-23T12:00:00Z"
    And P can be forced
    When "operator1" requests a forced off-boarding of P
    Then the answer is 201
    And expiresAt is "2026-10-28T13:00:00Z" within 1 seconds
