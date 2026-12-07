Feature: A second operator confirms a forced off-boarding (OFFB-26)

  Background:
    Given I am "operator1"

  @AC_OFFB-26_AC1 @AC_OFFB-26_AC5 @D103
  Scenario: A confirmation by the second operator runs the off-boarding with result FORCED
    Given participant "P" is ACTIVE and its contract check is not possible
    And participant "P" holds credentials "VALID"
    And Onboarding has recorded 1 Tier 1 accounts for "P"
    And a pending forced request of "P" by "operator1" exists
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer status is 201
    And the attempt shows result "FORCED" and participant status "OFFBOARDED"
    And the attempt was requested by "operator2"
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
    And the attempt holds the forced request of "P" requested by "operator1" and confirmed by "operator2"
    And the attempt reason is the reason of the forced request
    And the attempt counts are 1 revoked, 0 failed revocations, 1 disabled accounts and 0 failed accounts
    And the attempt lists the disabled accounts 1 of "P"
    And the attempt notification is "QUEUED" or "SENT"
    And the status changes and credential changes of "P" are in order
      | step            |
      | PUT OFFBOARDING |
      | PATCH SUSPENDED |
      | PATCH REVOKED   |
      | PUT OFFBOARDED  |
    When I list the forced requests of "P"
    Then the forced request list holds the request in state "CONFIRMED"
    And the listed forced request was confirmed by "operator2" in this attempt
    And exactly one e-mail notice for "P" is published within 60 seconds

  @AC_OFFB-26_AC2 @negative
  Scenario: The requester cannot confirm and nothing runs
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    When I confirm the forced request of "P"
    Then the answer is a problem 409 of type "sameOperator"
    And no write call reached any neighbour for "P"
    And the participant "P" is still ACTIVE at the Identity Provider
    And agent "A1" received no call from the last request
    And the Catalogue received no call from the last request for "P"
    When I list the forced requests of "P" with states "PENDING"
    Then the forced request list holds the request in state "PENDING"

  @AC_OFFB-26_AC3 @AC_OFFB-26_AC4 @negative
  Scenario: A check that now finds something active stops the attempt and the request is used up
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    And the contract check of "P" can now be performed with 1 agreements and 0 negotiations
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer status is 201
    And the attempt has result "STOPPED"
    And the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_CONTRACTS" has activeCount 1
    And the participant "P" is still ACTIVE at the Identity Provider
    And no write call reached any neighbour for "P"
    When I confirm the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"

  @AC_OFFB-26_AC4 @negative
  Scenario Outline: A request that is CANCELLED or CONFIRMED cannot be confirmed
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    And the forced request of "P" is made <state>
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"
    And no write call reached any neighbour for "P"

    Examples:
      | state     |
      | CANCELLED |
      | CONFIRMED |

  @AC_OFFB-26_AC6 @negative
  Scenario: An error after the mark gives INTERRUPTED and the ordinary repeat finishes without the checks
    Given participant "P" is ACTIVE and its contract check is not possible
    And participant "P" holds credentials "VALID"
    And a pending forced request of "P" by "operator1" exists
    And the Identity Provider answers 503 to every revocation of "P"
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer status is 201
    And the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    And the attempt holds the forced request of "P" requested by "operator1" and confirmed by "operator2"
    And I note the first attempt
    Given the Identity Provider no longer fails the credential calls of "P"
    When I off-board "P" again
    Then the attempt has result "COMPLETED"
    And the attempt has no checks
    And agent "A1" was called 0 times
    When I read the first attempt of "P"
    Then the stored attempt is as it was answered
    And the attempt holds the forced request of "P" requested by "operator1" and confirmed by "operator2"

  @AC_OFFB-26_AC7 @negative
  Scenario Outline: A request is refused when the participant was set to OFFBOARDING or OFFBOARDED meanwhile
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    And the Identity Provider now shows "P" with status "<status>"
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"
    And no write call reached any neighbour for "P"

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-26_AC8 @negative @slow
  Scenario: A confirmation while an attempt is running gives resourceInUse and the request stays PENDING
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    And agent "A1" answers 6000 milliseconds late with 0 agreements and 0 negotiations
    When I start the off-boarding of "P" in the background
    And I wait 2 seconds
    And I am "operator2"
    And I confirm the forced request of "P"
    Then the answer is a problem 409 of type "resourceInUse"
    When the background call has ended
    And I list the forced requests of "P"
    Then the forced request list holds the request in state "PENDING"

  @AC_OFFB-26_AC9 @negative @OWASP-01
  Scenario Outline: A caller without IATTR_M or without a token cannot confirm and nothing runs
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    And <caller>
    And I send the correlation id "t-{RID}-fc"
    When I confirm the forced request of "P"
    Then the answer is a problem <status> of type "<type>"
    And a structured log line with the correlation id I sent mentions "<status>"
    And no write call reached any neighbour for "P"
    And the participant "P" is still ACTIVE at the Identity Provider
    And I am "operator1"
    When I list the forced requests of "P" with states "PENDING"
    Then the forced request list holds the request in state "PENDING"

    Examples:
      | caller                | status | type                   |
      | I am "notary1"        | 403    | accessDenied           |
      | I present no token    | 401    | authenticationRequired |

  @AC_OFFB-26_AC10 @negative @BLG-err-problem
  Scenario: A request id that is not a UUID gives 400 and nothing runs
    Given participant "P" is ACTIVE and its contract check is not possible
    And I am "operator2"
    When I confirm the forced request "not-a-uuid" of "P"
    Then the answer is a problem 400 of type "invalidInput"
    And the neighbours received no write call at all
    And no attempt of "P" is recorded

  @AC_OFFB-26_AC11 @negative @BLG-err-problem
  Scenario: A request that does not exist gives 404 and nothing runs
    Given participant "P" is ACTIVE and its contract check is not possible
    And I am "operator2"
    When I confirm the forced request "00000000-0000-4000-8000-0000000000ff" of "P"
    Then the answer is a problem 404 of type "resourceNotFound"
    And agent "A1" was called 0 times
    And no attempt of "P" is recorded

  @AC_OFFB-26_AC12 @negative @API-37
  Scenario: An Accept header that allows no JSON gives 406 and the request stays PENDING
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    And the Accept header is "application/xml"
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer is a problem 406 of type "notAcceptable"
    And no write call reached any neighbour for "P"
    Given the Accept header is "application/json"
    When I list the forced requests of "P"
    Then the forced request list holds the request in state "PENDING"

  @AC_OFFB-26_AC14 @negative @A30
  Scenario Outline: The state is checked before the operator, also for the requester
    Given participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    And the forced request of "P" is made <state>
    When I confirm the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"
    And no write call reached any neighbour for "P"

    Examples:
      | state     |
      | CANCELLED |
      | CONFIRMED |

  @AC_OFFB-26_AC14 @negative @A30 @slow
  Scenario: The requester gets invalidState for an EXPIRED request
    Given I call the backend with the short forced request expiry
    And participant "P" is ACTIVE and its contract check is not possible
    And a pending forced request of "P" by "operator1" exists
    When I wait 30 seconds
    And I confirm the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"
