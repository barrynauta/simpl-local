Feature: OFFB-4 Only one off-boarding attempt per participant runs at a time

  Background:
    Given I am "operator1"

  @AC_OFFB-4_AC1 @OFFB-4 @negative @D132 @slow
  Scenario: a second call while an attempt runs answers 409 resourceInUse and the running attempt ends with its own result
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    And I off-board P
    Then the answer is 409 with problem type "resourceInUse"
    When the background off-boarding has ended with result "COMPLETED"
    Then exactly one attempt record of P is logged

  @AC_OFFB-4_AC2 @OFFB-4 @negative @slow
  Scenario: two calls at the same moment on two instances: one runs, the other gets 409
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I send two off-boardings of P at the same moment to two instances
    Then exactly one of the two answers is 201 and the other is 409 with problem type "resourceInUse"

  @AC_OFFB-4_AC3 @OFFB-4
  Scenario: after a STOPPED attempt a new attempt runs
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    When I off-board P again
    Then the answer is 201
    And the answer is not refused with "resourceInUse"
    And result is "STOPPED"

  @AC_OFFB-4_AC3 @OFFB-4
  Scenario: after an INTERRUPTED attempt a new attempt runs
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to every revocation of P
    When I off-board P
    Then result is "INTERRUPTED"
    When I off-board P again
    Then the answer is not refused with "resourceInUse"
    And result is "INTERRUPTED"

  @AC_OFFB-4_AC4 @OFFB-4 @slow
  Scenario: after an error answer the lock is not held
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back shows ACTIVE
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider now accepts the status change of P to OFFBOARDING
    When I off-board P again
    Then the answer is 201
    And the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC4 @OFFB-4 @E123 @slow @docker
  Scenario: after a crash and more than the lock expiry the lock does not hold
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    And I wait 30 seconds
    And I off-board P
    Then the answer is 201
    And the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC5 @OFFB-4 @slow
  Scenario: an attempt for another participant is not refused
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    And I off-board Q
    Then the answer is 201
    And result is "COMPLETED"
    When the background off-boarding has ended with result "COMPLETED"

  @AC_OFFB-4_AC6 @OFFB-4 @negative @E123 @slow @docker
  Scenario: after a crash and less than the lock expiry the lock still holds
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    And the lock-test backend is killed
    And the lock-test backend is started again and answers within the lock expiry
    And I off-board P
    Then the answer is 409 with problem type "resourceInUse"

  @AC_OFFB-4_AC7 @OFFB-4 @slow
  Scenario: a revocation that is never answered ends INTERRUPTED within 60 seconds and the lock is released
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I off-board P
    Then the answer is 201
    And the answer was given within 60 seconds
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And no PUT status "OFFBOARDED" was sent for P
    Given the Identity Provider now accepts every revocation of P
    When I off-board P again
    Then the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC10 @OFFB-4 @negative @D132 @D148 @slow
  Scenario: an offboarded participant with a held lock answers invalidState, not resourceInUse
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    And P is set to OFFBOARDED in the Identity Provider by someone else
    And I off-board P
    Then the answer is 409 with problem type "invalidState"
