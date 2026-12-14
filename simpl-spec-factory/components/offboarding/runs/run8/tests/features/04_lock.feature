Feature: OFFB-4 One attempt per participant at a time

  Background:
    Given I am "operator1"

  @AC_OFFB-4_AC1 @AC_OFFB-4_AC5 @D132 @slow @negative @OFFB-4
  Scenario: a second attempt while one runs gets 409, another participant is not blocked
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 6 seconds
    And Q is an ACTIVE consumer whose checks pass
    When I start the off-boarding of P in the background
    And I wait until the agent "a" of P has been called
    And "operator2" off-boards P
    Then the answer is 409 with problem type "resourceInUse"
    When I off-board Q
    Then the answer is 201
    And result is "COMPLETED"
    When the background call has answered
    Then the answer is 201
    And result is "COMPLETED"
    And exactly 1 attempt record of P is logged

  @AC_OFFB-4_AC2 @D132 @OFFB-4
  Scenario: two calls at the same moment on two instances: one runs, the other gets 409
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 3 seconds
    When I off-board P on both instances at the same moment
    Then one answer is 201 and the other is 409 with problem type "resourceInUse"
    And exactly 1 attempt record of P is logged
    And the Contract Manager of agent "a" of P was called 1 times

  @AC_OFFB-4_AC3 @OFFB-4
  Scenario: after a STOPPED attempt a new attempt runs
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    When I off-board P again
    Then the answer is 201
    And result is "STOPPED"

  @AC_OFFB-4_AC4 @OFFB-4
  Scenario: after a 503 the lock is free again
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to setting P to OFFBOARDING
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider accepts setting P to OFFBOARDING again
    When I off-board P
    Then the answer is 201

  @AC_OFFB-4_AC6 @AC_OFFB-4_AC4 @E123 @D132 @docker @slow @OFFB-4
  Scenario: a lock left by a killed instance holds until it expires, then is free
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 8 seconds
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the agent "a" of P has been called
    And the lock-test backend is killed
    And I off-board P
    Then the answer is 409 with problem type "resourceInUse"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    And the lock-test backend is started again and answers
    When I wait 25 seconds
    Given the calls go to the lock-test backend
    When I off-board P
    Then the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC7 @slow @OFFB-4
  Scenario: a revocation that never answers ends the attempt INTERRUPTED within 60 seconds
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I off-board P
    Then the answer came within 62 seconds
    And the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the status of P was never set to "OFFBOARDED"
    Given the Identity Provider now accepts every revocation of P
    When I off-board P
    Then the answer is not refused with "resourceInUse"

  @AC_OFFB-4_AC10 @D148 @D132 @docker @slow @negative @OFFB-4
  Scenario: an OFFBOARDED participant with a held lock answers invalidState
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 8 seconds
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the agent "a" of P has been called
    And the lock-test backend is killed
    Given P has status "OFFBOARDED" at the Identity Provider
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
