Feature: Forced off-boarding requests and their confirmation (OFFB-25, OFFB-26)
  A participant whose off-boarding stopped only because a check could not be performed can be forced by two operators (four eyes).

  Background:
    Given a consumer P whose only agent does not answer, with one VALID credential and one recorded Tier 1 user

  # ---------------------------------------------------------------------------------------------- OFFB-25

  @AC_OFFB-25_AC1 @D112
  Scenario: A request is recorded as PENDING and nothing is checked or changed
    Given the first attempt of P was stopped because its contract check could not be performed
    When I request a forced off-boarding of P
    Then the response status is 201
    And the Location header of the forced request is a path ending with its id
    And the forced request has state PENDING and was requested by "operator1"
    And the forced request is based on the first attempt and carries my reason
    And the forced request expires 3 working days after it was requested
    And the participant P has status ACTIVE in the Identity Provider
    And the Identity Provider received no change for P
    And Users and Roles received no call for P
    And no contract manager of P was called
    And the Catalogue was not called for P

  @AC_OFFB-25_AC2 @negative
  Scenario Outline: A request without a valid reason is refused and nothing is recorded
    Given the first attempt of P was stopped because its contract check could not be performed
    When I request a forced off-boarding of P <reason>
    Then the response is a problem 400 of type "invalidInput"
    When I list the forced requests of P
    Then the list is empty

    Examples:
      | reason                          |
      | without a reason                |
      | with a reason of 19 characters  |
      | with a reason of 2001 characters|
      | with a reason of only spaces    |

  @AC_OFFB-25_AC3 @negative
  Scenario: A check that found something active is never overridden
    Given the contract manager of agent "a" of P reports 1 agreements and 0 negotiations
    When I off-board P
    Then the attempt has result STOPPED
    When I request a forced off-boarding of P
    Then the response is a problem 409 of type "invalidState"
    When I list the forced requests of P
    Then the list is empty

  @AC_OFFB-25_AC3 @negative
  Scenario: A participant without an attempt cannot be forced
    When I request a forced off-boarding of P
    Then the response is a problem 409 of type "invalidState"

  @AC_OFFB-25_AC4 @negative
  Scenario Outline: A participant that is not ACTIVE cannot be forced
    Given the first attempt of P was stopped because its contract check could not be performed
    And the participant status of P in the Identity Provider is set to <status>
    When I request a forced off-boarding of P
    Then the response is a problem 409 of type "invalidState"
    When I list the forced requests of P
    Then the list is empty

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-25_AC4 @negative
  Scenario: The governance authority cannot be forced
    Given the first attempt of P was stopped because its contract check could not be performed
    And P becomes the governance authority
    When I request a forced off-boarding of P
    Then the response is a problem 409 of type "invalidState"

  @AC_OFFB-25_AC5 @D132 @negative
  Scenario: A second request while one is PENDING is refused with resourceInUse
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    When I request a forced off-boarding of P
    Then the response is a problem 409 of type "resourceInUse"
    When I list the forced requests of P
    Then the list holds the forced request R with state PENDING
    And the list holds 1 requests, newest first

  @AC_OFFB-25_AC5 @D132 @negative @slow
  Scenario: A request while an attempt runs is refused with resourceInUse
    Given the first attempt of P was stopped because its contract check could not be performed
    And the contract manager of agent "a" of P answers after 6000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And I request a forced off-boarding of P
    Then the response is a problem 409 of type "resourceInUse"
    When the background call A has ended

  @AC_OFFB-25_AC6
  Scenario: A pending request is listed with the PENDING filter
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    When I list the forced requests of P with states "PENDING"
    Then the response status is 200
    And the list holds the forced request R with state PENDING

  @AC_OFFB-25_AC6 @short-expiry @slow @E107
  Scenario: A request that is not confirmed in time becomes EXPIRED and cannot be confirmed
    Given I use the second backend with the short forced-request expiry
    And the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    When I wait 26 seconds
    And I list the forced requests of P with states "PENDING"
    Then the list does not hold the forced request R
    When I list the forced requests of P with states "EXPIRED"
    Then the list holds the forced request R with state EXPIRED
    When "operator2" confirms the forced request R of P
    Then the response is a problem 409 of type "invalidState"
    When "operator2" cancels the forced request R of P
    Then the response is a problem 409 of type "invalidState"

  @AC_OFFB-25_AC7
  Scenario Outline: A pending request is cancelled by its requester or by another operator
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    When "<canceller>" cancels the forced request R of P
    Then the response status is 200
    And the forced request has state CANCELLED and was requested by "operator1"
    And the forced request member "cancelledBy" is user "<canceller>"
    When "<canceller>" cancels the forced request R of P
    Then the response is a problem 409 of type "invalidState"

    Examples:
      | canceller |
      | operator1 |
      | operator2 |

  @AC_OFFB-25_AC7 @negative
  Scenario: A CONFIRMED request cannot be cancelled
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    When "operator2" confirms the forced request R of P
    Then the attempt has result FORCED
    When "operator1" cancels the forced request R of P
    Then the response is a problem 409 of type "invalidState"

  @AC_OFFB-25_AC9 @negative
  Scenario: A body that is not JSON is refused with 415
    Given the first attempt of P was stopped because its contract check could not be performed
    When I send POST /v1/participants/{P}/forcedOffboardingRequests with body 'reason=Agent gone for good, closed by letter' and content type "text/plain"
    Then the response is a problem 415 of type "unsupportedMediaType"

  @AC_OFFB-25_AC10 @negative @D4
  Scenario: A request for an unknown participant answers 404
    When I send POST /v1/participants/{NEWUUID}/forcedOffboardingRequests with JSON '{"reason":"Agent gone for good, closed by letter of 2 December"}'
    Then the response is a problem 404 of type "resourceNotFound"

  @AC_OFFB-25_AC11 @negative @D4 @D121
  Scenario: A request with an Accept header that allows no JSON type answers 406 and records nothing
    Given the first attempt of P was stopped because its contract check could not be performed
    And I send the header "Accept" with value "text/html"
    When I request a forced off-boarding of P
    Then the response is a problem 406 of type "notAcceptable"
    When I send the header "Accept" with value "application/json"
    And I list the forced requests of P
    Then the list is empty

  @AC_OFFB-25_AC13 @D131 @negative @D4
  Scenario: The Identity Provider is down when a request is made, nothing is recorded
    Given the first attempt of P was stopped because its contract check could not be performed
    And the Identity Provider answers 503 when P is read
    When I request a forced off-boarding of P
    Then the response is a problem 503 of type "dependencyUnavailable"
    When the Identity Provider has recovered for P
    And I list the forced requests of P
    Then the list is empty

  @AC_OFFB-25_AC14 @D131 @negative @D4
  Scenario: Listing the requests of an unknown participant answers 404, never an empty list
    When I send GET /v1/participants/{NEWUUID}/forcedOffboardingRequests
    Then the response is a problem 404 of type "resourceNotFound"

  @AC_OFFB-25_AC15 @negative @D4
  Scenario: Listing with an Accept header that allows no JSON type answers 406
    Given I send the header "Accept" with value "text/html"
    When I list the forced requests of P
    Then the response is a problem 406 of type "notAcceptable"

  @AC_OFFB-25_AC17 @D131 @negative @D4
  Scenario: Listing while the Identity Provider is down answers 503
    Given the Identity Provider answers 503 when P is read
    When I list the forced requests of P
    Then the response is a problem 503 of type "dependencyUnavailable"

  @AC_OFFB-25_AC18 @negative @D4
  Scenario Outline: Cancelling an unknown participant or request answers 404
    Given the first attempt of P was stopped because its contract check could not be performed
    When I send POST <path>
    Then the response is a problem 404 of type "resourceNotFound"

    Examples:
      | path                                                                      |
      | /v1/participants/{NEWUUID}/forcedOffboardingRequests/{NEWUUID}/cancellation |
      | /v1/participants/{P}/forcedOffboardingRequests/{NEWUUID}/cancellation       |

  @AC_OFFB-25_AC19 @negative @D4 @D121
  Scenario: Cancelling with an Accept header that allows no JSON type answers 406 and the request stays PENDING
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And I send the header "Accept" with value "text/html"
    When "operator1" cancels the forced request R of P
    Then the response is a problem 406 of type "notAcceptable"
    When I send the header "Accept" with value "application/json"
    And I list the forced requests of P with states "PENDING"
    Then the list holds the forced request R with state PENDING

  @AC_OFFB-25_AC21 @negative @D4
  Scenario: Cancelling while the Identity Provider is down answers 503 and the request stays PENDING
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And the Identity Provider answers 503 when P is read
    When "operator1" cancels the forced request R of P
    Then the response is a problem 503 of type "dependencyUnavailable"
    When the Identity Provider has recovered for P
    And I list the forced requests of P with states "PENDING"
    Then the list holds the forced request R with state PENDING

  @AC_OFFB-25_AC22 @AC_OFFB-25_AC23 @D112 @E117
  Scenario Outline: The expiry counts working days in the local time of the governance authority
    Given the first attempt of P was stopped because its contract check could not be performed
    And the test clock is set to "<now>"
    When I request a forced off-boarding of P
    Then the response status is 201
    And the forced request expires at "<expires>"

    Examples:
      | now                  | expires              |
      | 2026-12-05T09:00:00Z | 2026-12-09T23:00:00Z |
      | 2026-10-23T12:00:00Z | 2026-10-28T13:00:00Z |

  # ---------------------------------------------------------------------------------------------- OFFB-26

  @AC_OFFB-26_AC1 @AC_OFFB-26_AC5
  Scenario: A second operator confirms and the participant is off-boarded with result FORCED
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And I listen for e-mail notices
    When "operator2" confirms the forced request R of P
    Then the response status is 201
    And the attempt has result FORCED
    And the attempt participant is P with status OFFBOARDED
    And the attempt was requested by "operator2"
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the attempt holds the forced request R with requester "operator1" and confirmer "operator2"
    And the attempt member "revokedCredentials" is 1
    And the attempt disabled the Tier 1 users "1" of P
    And the attempt member "notification" is one of "QUEUED,SENT"
    And the forced request R of P reads as CONFIRMED in the list
    And that request has confirmedBy "operator2" and the id of the forced attempt
    And the status OFFBOARDING of P is set before any credential change
    And every suspension of P comes before the first revocation
    And the status OFFBOARDED of P is set after every revocation
    And every update of a Tier 1 user of P comes before the status OFFBOARDED
    And exactly one e-mail notice for P is published within 30 seconds

  @AC_OFFB-26_AC2 @negative
  Scenario: The requester cannot confirm the own request
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    When "operator1" confirms the forced request R of P
    Then the response is a problem 409 of type "sameOperator"
    And no contract manager of P was called
    And the Identity Provider received no change for P
    When I list the forced requests of P with states "PENDING"
    Then the list holds the forced request R with state PENDING

  @AC_OFFB-26_AC3
  Scenario: A check that now finds an active contract stops the forced attempt
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And the contract manager of agent "a" of P now reports 1 agreements and 0 negotiations
    When "operator2" confirms the forced request R of P
    Then the response status is 201
    And the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the participant P has status ACTIVE in the Identity Provider
    And the Identity Provider received no change for P
    And the forced request R of P reads as CONFIRMED in the list
    When "operator2" confirms the forced request R of P
    Then the response is a problem 409 of type "invalidState"

  @AC_OFFB-26_AC4 @negative
  Scenario: A CANCELLED request cannot be confirmed
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And "operator1" cancels the forced request R of P
    When "operator2" confirms the forced request R of P
    Then the response is a problem 409 of type "invalidState"
    And no contract manager of P was called

  @AC_OFFB-26_AC4 @negative
  Scenario: A CONFIRMED request cannot be confirmed again
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    When "operator2" confirms the forced request R of P
    Then the attempt has result FORCED
    When "operator3" confirms the forced request R of P
    Then the response is a problem 409 of type "invalidState"

  @AC_OFFB-26_AC6 @AD-04
  Scenario: An error after the mark ends INTERRUPTED and an ordinary repeat finishes it
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And the Identity Provider answers 503 to every revocation of P
    When "operator2" confirms the forced request R of P
    Then the response status is 201
    And the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt holds the forced request R with requester "operator1" and confirmer "operator2"
    When the revocation faults of the Identity Provider for P are removed
    And I off-board P again
    Then the attempt has result COMPLETED
    And the attempt has an empty checks list
    And no contract manager of P was called
    When I read the attempt A2 of P
    Then the attempt holds the forced request R with requester "operator1" and confirmer "operator2"

  @AC_OFFB-26_AC7 @negative
  Scenario: A participant set to OFFBOARDING meanwhile refuses the confirmation
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And the participant status of P in the Identity Provider is set to OFFBOARDING
    When "operator2" confirms the forced request R of P
    Then the response is a problem 409 of type "invalidState"
    And no contract manager of P was called
    And the Identity Provider received no change for P

  @AC_OFFB-26_AC8 @D132 @negative @slow
  Scenario: A running attempt refuses the confirmation with resourceInUse and the request stays PENDING
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And the contract manager of agent "a" of P answers after 6000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And "operator2" confirms the forced request R of P
    Then the response is a problem 409 of type "resourceInUse"
    When I list the forced requests of P with states "PENDING"
    Then the list holds the forced request R with state PENDING
    When the background call A has ended

  @AC_OFFB-26_AC10 @negative @D4
  Scenario: A request id that is not a UUID answers 400 and nothing runs
    Given the first attempt of P was stopped because its contract check could not be performed
    And I am authenticated as "operator2"
    When I send POST /v1/participants/{P}/forcedOffboardingRequests/not-a-uuid/confirmation
    Then the response is a problem 400 of type "invalidInput"
    And no contract manager of P was called

  @AC_OFFB-26_AC11 @negative @D4
  Scenario: An unknown request id answers 404 and nothing runs
    Given the first attempt of P was stopped because its contract check could not be performed
    And I am authenticated as "operator2"
    When I send POST /v1/participants/{P}/forcedOffboardingRequests/{NEWUUID}/confirmation
    Then the response is a problem 404 of type "resourceNotFound"
    And no contract manager of P was called

  @AC_OFFB-26_AC12 @negative @D4 @D121
  Scenario: An Accept header that allows no JSON type answers 406 and the request stays PENDING
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And I am authenticated as "operator2"
    And I send the header "Accept" with value "text/html"
    When I send POST /v1/participants/{P}/forcedOffboardingRequests/{R}/confirmation
    Then the response is a problem 406 of type "notAcceptable"
    And no contract manager of P was called
    When I send the header "Accept" with value "application/json"
    And I list the forced requests of P with states "PENDING"
    Then the list holds the forced request R with state PENDING

  @AC_OFFB-26_AC14 @negative
  Scenario: The state of the request is checked before who confirms
    Given the first attempt of P was stopped because its contract check could not be performed
    And "operator1" has requested a forced off-boarding R of P
    And "operator1" cancels the forced request R of P
    When "operator1" confirms the forced request R of P
    Then the response is a problem 409 of type "invalidState"
    And no contract manager of P was called
