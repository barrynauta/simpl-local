@OFFB-4
Feature: OFFB-4 One off-boarding attempt per participant at a time

  Background:
    Given I am "operator1"

  @AC_OFFB-4_AC1 @negative
  Scenario: a second call while an attempt runs gets 409 resourceInUse and the running attempt ends on its own
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers after 8 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background
    And I wait until agent "a" of P has been called
    And I off-board P again
    Then the answer is 409 with problem type "resourceInUse"
    And the background off-boarding of P answers 201 with result "COMPLETED"
    And exactly one EmailNotification for P is published within 30 seconds
    And exactly one attempt record of P is logged

  @AC_OFFB-4_AC2 @E123 @negative
  Scenario: two calls at the same moment on two instances: one runs, the other gets 409
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers after 3 seconds with 0 agreements and 0 negotiations
    When two off-boardings of P arrive at the same moment on the two instances
    Then exactly one of the two answers is 201 and the other is 409 with problem type "resourceInUse"
    And the Contract Manager of agent "a" of P was called 1 time
    And exactly one EmailNotification for P is published within 30 seconds

  @AC_OFFB-4_AC3
  Scenario Outline: an earlier STOPPED or INTERRUPTED attempt does not block a new one
    Given P is an ACTIVE consumer whose checks pass
    And <setup>
    And P has an earlier attempt that ended <result>
    When I off-board P again
    Then the answer is 201
    And the answer is not refused with "resourceInUse"

    Examples:
      | setup                                                                    | result      |
      | the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations | STOPPED     |
      | the Identity Provider answers 503 to every revocation of P               | INTERRUPTED |

  @AC_OFFB-4_AC4 @negative
  Scenario: an earlier attempt that answered 503 does not block a new one
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back shows ACTIVE
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    When I off-board P again
    Then the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC4 @E123 @slow
  Scenario: the instance that held the lock crashed and the lock has expired: a new call is not refused
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers after 9 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until agent "a" of P has been called
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    And I wait 25 seconds
    Given the calls go to the lock-test backend
    When I off-board P again
    Then the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC5
  Scenario: an attempt running for P does not block an attempt for Q
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers after 8 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background
    And I wait until agent "a" of P has been called
    And I off-board Q
    Then the answer is 201
    And result is "COMPLETED"
    And the background off-boarding of P answers 201 with result "COMPLETED"

  @AC_OFFB-4_AC6 @E123 @negative
  Scenario: the instance that holds the lock crashed less than 120 seconds ago: 409 resourceInUse
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers after 9 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background
    And I wait until agent "a" of P has been called
    And the backend is killed
    Given the calls go to the second backend
    When I off-board P again
    Then the answer is 409 with problem type "resourceInUse"

  @AC_OFFB-4_AC7 @E107
  Scenario: a revocation that never answers ends the attempt INTERRUPTED within 60 seconds and releases the lock
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I off-board P
    Then the answer is 201
    And the call ended within 60 seconds
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And PUT status "OFFBOARDED" was not sent for P
    Given the Identity Provider now handles credential "a" of P normally
    When I off-board P again
    Then the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC10 @D132 @D148 @negative
  Scenario: an OFFBOARDED participant with a lock still held gets invalidState, not resourceInUse
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers after 9 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background
    And I wait until agent "a" of P has been called
    And the backend is killed
    Given the Identity Provider now shows P with status OFFBOARDED
    And the calls go to the second backend
    When I off-board P again
    Then the answer is 409 with problem type "invalidState"
