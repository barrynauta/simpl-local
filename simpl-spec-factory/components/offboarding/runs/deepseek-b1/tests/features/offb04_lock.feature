Feature: OFFB-4 Only one off-boarding attempt per participant runs at a time

  Background:
    Given I am "operator1"

  @AC_OFFB-4_AC1 @slow
  Scenario: a second call while an attempt runs gives 409 resourceInUse
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 7 seconds
    When I start the off-boarding of P in the background
    And I wait until a Contract Manager of P has been called
    And "operator2" off-boards P
    Then the answer is 409 with problem type "resourceInUse"
    And the attempt of the background call is COMPLETED
    And exactly one attempt record of P is logged

  @AC_OFFB-4_AC2 @Q105 @slow
  Scenario Outline: two calls at the same moment to <where>: exactly one runs
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 4 seconds
    When two off-boardings of P are sent at the same moment to the <where>
    Then one answer is 201 and the other is 409 with problem type "resourceInUse"
    And exactly one attempt record of P is logged

    Examples:
      | where        |
      | same backend |
      | two backends |

  @AC_OFFB-4_AC3
  Scenario: after a STOPPED attempt a new attempt runs
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    When I off-board P again
    Then the answer is 201

  @AC_OFFB-4_AC3
  Scenario: after an INTERRUPTED attempt a new attempt runs
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the revocation of credential "a" of P
    When I off-board P
    Then result is "INTERRUPTED"
    When I off-board P again
    Then the answer is 201

  @AC_OFFB-4_AC4
  Scenario: after a 503 answer the lock is free
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 when P is set to OFFBOARDING
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider now accepts every status change of P
    When I off-board P again
    Then the answer is 201
    And result is "COMPLETED"

  # Still locked: on the main backend (lock TTL 120 s), so a restart of up to 60 s (E123) fits inside the lock.
  @AC_OFFB-4_AC6 @E123 @docker @slow @negative
  Scenario: a crashed instance keeps the lock
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until a Contract Manager of P has been called
    And the backend is killed
    And the backend is started again and answers
    Given the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations
    When I off-board P
    Then less than 110 seconds have passed since the background off-boarding started
    And the answer is 409 with problem type "resourceInUse"

  # Expiry: on the lock-test backend (lock TTL 20 s, E123).
  @AC_OFFB-4_AC6 @AC_OFFB-4_AC4 @E123 @docker @slow
  Scenario: the lock of a crashed instance expires, then a new call runs
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 8 seconds
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until a Contract Manager of P has been called
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    Given the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations
    When I wait 22 seconds
    And I off-board P
    Then the answer is 201

  @AC_OFFB-4_AC5 @slow
  Scenario: another participant is not blocked
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 7 seconds
    When I start the off-boarding of P in the background
    And I wait until a Contract Manager of P has been called
    And I off-board Q
    Then the answer is 201
    And result is "COMPLETED"
    And the attempt of the background call is COMPLETED

  @AC_OFFB-4_AC7 @E107 @slow
  Scenario: a revocation that is never answered ends the call within 60 seconds as INTERRUPTED
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I off-board P
    Then the answer is 201
    And the answer arrives within 60 seconds
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And PUT status OFFBOARDED was not sent for P
    Given the Identity Provider now accepts every revocation of P
    When I off-board P again
    Then the answer is 201

  @AC_OFFB-4_AC10 @D132 @D148 @E123 @docker @slow @negative
  Scenario: an OFFBOARDED participant with a held lock gives invalidState, not resourceInUse
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until a Contract Manager of P has been called
    Given the Identity Provider now shows P with status OFFBOARDED
    When I off-board P
    Then the background off-boarding is still running, so the lock is held
    And the answer is 409 with problem type "invalidState"
