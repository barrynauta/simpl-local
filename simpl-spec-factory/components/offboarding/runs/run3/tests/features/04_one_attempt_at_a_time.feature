Feature: Only one off-boarding attempt per participant runs at a time (OFFB-4)

  @AC_OFFB-4_AC1 @AC_OFFB-4_AC5 @negative @D103
  Scenario: A second call for a running attempt gets 409 resourceInUse, another participant is not blocked
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers 6000 milliseconds late with 0 agreements and 0 negotiations
    And participant "Q" is ACTIVE and ready to be off-boarded
    When I start the off-boarding of "P" in the background
    And I wait 2 seconds
    And I am "operator2"
    And I off-board "P"
    Then the answer is a problem 409 of type "resourceInUse"
    And no write call reached any neighbour for "P"
    When I off-board "Q"
    Then the attempt has result "COMPLETED"
    When the background call has ended
    Then the background answer is an attempt with result "COMPLETED"

  @AC_OFFB-4_AC2 @D103
  Scenario: Two calls at the same moment give one 201 and one 409 resourceInUse
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers 3000 milliseconds late with 0 agreements and 0 negotiations
    When two operators off-board "P" at the same moment
    Then exactly one of the two answers is 201 and the other is a problem 409 of type "resourceInUse"
    And the Identity Provider received the status "OFFBOARDED" for "P" 1 times

  @AC_OFFB-4_AC2 @Q105 @E107
  Scenario: Two calls at the same moment on two instances give one 201 and one 409 resourceInUse
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers 3000 milliseconds late with 0 agreements and 0 negotiations
    When two operators off-board "P" at the same moment on the two instances
    Then exactly one of the two answers is 201 and the other is a problem 409 of type "resourceInUse"
    When I read the recorded attempt of "P" at the other instance
    Then the answer status is 200
    And the stored attempt has result "COMPLETED"

  @AC_OFFB-4_AC3 @D103
  Scenario: After a STOPPED attempt a new attempt runs
    Given participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the attempt has result "STOPPED"
    When I off-board "P" again
    Then the answer status is 201
    And the attempt has result "STOPPED"

  @AC_OFFB-4_AC3 @D103
  Scenario: After an INTERRUPTED attempt a new attempt runs
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 to every revocation of "P"
    When I off-board "P"
    Then the attempt has result "INTERRUPTED"
    Given the Identity Provider no longer fails the credential calls of "P"
    When I off-board "P" again
    Then the attempt has result "COMPLETED"

  @AC_OFFB-4_AC4 @D103
  Scenario: After an error answer the lock is not held
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 to the read of "P"
    When I off-board "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    Given the Identity Provider answers the status calls of "P" normally again
    When I off-board "P" again
    Then the attempt has result "COMPLETED"

  @AC_OFFB-4_AC6 @AC_OFFB-4_AC4 @slow @fault @D103 @E108
  Scenario: A lock left by a crashed instance holds for less than 120 seconds and is released after
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" does not answer within the call time limit
    When I start the off-boarding of "P" in the background
    And the backend is killed 3 seconds after the call started
    And the backend is started again
    Then the killed call is younger than 100 seconds
    When I off-board "P"
    Then the answer is a problem 409 of type "resourceInUse"
    Given the contract check of "P" can now be performed with 0 agreements and 0 negotiations
    When I wait until 125 seconds after the killed call started
    And I off-board "P" again
    Then the answer status is 201
    And the attempt has result "COMPLETED"

  @AC_OFFB-4_AC7 @slow @D103
  Scenario: A revocation that is never answered ends the call INTERRUPTED within 60 seconds and releases the lock
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider does not answer the revocation of credential 1 of "P" within the call time limit
    When I off-board "P"
    Then the answer came within 62 seconds of the call
    And the attempt shows result "INTERRUPTED" and participant status "OFFBOARDING"
    And the Identity Provider received the status "OFFBOARDED" for "P" 0 times
    Given the Identity Provider no longer fails the credential calls of "P"
    When I off-board "P" again
    Then the attempt has result "COMPLETED"

  @AC_OFFB-4_AC10 @negative @D103
  Scenario: A participant that is OFFBOARDED gives invalidState even while a lock is held
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers 8000 milliseconds late with 0 agreements and 0 negotiations
    When I start the off-boarding of "P" in the background
    And I wait 2 seconds
    And the Identity Provider now shows "P" with status "OFFBOARDED"
    And I am "operator2"
    And I off-board "P"
    Then the answer is a problem 409 of type "invalidState"
    When the background call has ended
