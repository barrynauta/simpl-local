Feature: One attempt per participant at a time (OFFB-4)
  The lock sits in the shared store, expires after 120 seconds and is checked after the participant is read.

  @AC_OFFB-4_AC1 @slow
  Scenario: A second call while an attempt runs gets 409 resourceInUse and the first attempt ends with its own result
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P answers after 6000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And I off-board P
    Then the response is a problem 409 of type "resourceInUse"
    When the background call A has ended
    Then the background call A answered 201 with result COMPLETED
    And the contract manager of agent "a" of P was called 1 times
    And the participant P has status OFFBOARDED in the Identity Provider

  @AC_OFFB-4_AC2 @slow
  Scenario: Two calls at the same moment on two backends, exactly one runs
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P answers after 3000 milliseconds with 0 agreements and 0 negotiations
    When two calls to off-board P arrive at the same moment, one on each backend
    Then exactly one of the two calls answered 201 and the other answered 409 resourceInUse
    And the contract manager of agent "a" of P was called exactly once for the two calls

  @AC_OFFB-4_AC2 @slow
  Scenario: Two calls at the same moment on the same backend, exactly one runs
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P answers after 3000 milliseconds with 0 agreements and 0 negotiations
    When two calls to off-board P arrive at the same moment on the same backend
    Then exactly one of the two calls answered 201 and the other answered 409 resourceInUse
    And the contract manager of agent "a" of P was called exactly once for the two calls

  @AC_OFFB-4_AC3
  Scenario: A new attempt runs after an attempt ended STOPPED
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P reports 1 agreements and 0 negotiations
    When I off-board P
    Then the attempt has result STOPPED
    When the contract manager of agent "a" of P now reports 0 agreements and 0 negotiations
    And I off-board P again
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-4_AC3
  Scenario: A new attempt runs after an attempt ended INTERRUPTED
    Given a consumer P that passes its check
    And the Identity Provider answers 503 to every revocation of P
    And P holds the credentials "VALID"
    When I off-board P
    Then the attempt has result INTERRUPTED
    When the revocation faults of the Identity Provider for P are removed
    And I off-board P again
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-4_AC4
  Scenario: A new attempt is not refused after an error answer
    Given a consumer P that passes its check
    And the Identity Provider answers 503 when P is read
    When I off-board P
    Then the response is a problem 503 in the problem form
    When the Identity Provider has recovered for P
    And I off-board P again
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-4_AC4 @slow @crash
  Scenario: A lock left by a crashed backend is released after 120 seconds
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P answers after 40000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And the backend is killed
    And the backend has come back
    And the contract manager of agent "a" of P now reports 0 agreements and 0 negotiations
    And I wait 125 seconds
    And I off-board P
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-4_AC5 @slow
  Scenario: An attempt for another participant is not refused
    Given a consumer P that passes its check
    And a consumer Q that passes its check
    And the contract manager of agent "a" of P answers after 6000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And I off-board Q
    Then the response status is 201
    And the attempt has result COMPLETED
    When the background call A has ended
    Then the background call A answered 201 with result COMPLETED

  @AC_OFFB-4_AC6 @slow @crash
  Scenario: A lock left by a crashed backend still holds within 120 seconds
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P answers after 40000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And the backend is killed
    And the backend has come back
    And the lock of call A is still younger than 100 seconds
    And I off-board P
    Then the response is a problem 409 of type "resourceInUse"

  @AC_OFFB-4_AC7 @slow
  Scenario: A change step that does not answer ends the attempt INTERRUPTED within 60 seconds and releases the lock
    Given a consumer P that passes its check
    And P holds the credentials "VALID"
    And the Identity Provider holds the revocation of credential 1 of P without answering
    When I off-board P
    Then the response status is 201
    And the answer arrived within 60 seconds of the call
    And the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the participant P has status OFFBOARDING in the Identity Provider
    When the revocation faults of the Identity Provider for P are removed
    And I off-board P again
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-4_AC10 @D132 @slow
  Scenario: A participant that is already OFFBOARDED answers invalidState, not resourceInUse, while a lock is held
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P answers after 6000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And the Identity Provider shows P as OFFBOARDED meanwhile
    And I off-board P
    Then the response is a problem 409 of type "invalidState"
    When the background call A has ended
