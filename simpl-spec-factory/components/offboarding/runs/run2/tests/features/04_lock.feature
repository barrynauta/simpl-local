Feature: One off-boarding attempt per participant at a time (OFFB-4)

  @AC_OFFB-4_AC1 @negative @slow
  Scenario: A second attempt while the first is running gets 409 resourceInUse
    Given a consumer participant P that can be off-boarded
    And agent 1 answers after 5 seconds with 0 agreements and 0 negotiations
    When operator1 starts the off-boarding of P in the background
    And 1 seconds pass
    And operator2 off-boards P
    Then the answer is a problem of type resourceInUse with status 409
    When the background off-boarding has ended
    Then the background answer is 201 with result COMPLETED
    And the status changes of P were, in order: OFFBOARDING, OFFBOARDED

  @AC_OFFB-4_AC2 @negative @slow
  Scenario: Two simultaneous calls on two instances give one 201 and one 409
    Given a consumer participant P that can be off-boarded
    And agent 1 answers after 4 seconds with 0 agreements and 0 negotiations
    When operator1 and operator2 off-board P at the same moment on two instances
    Then exactly one of the two answers is 201 and the other is a 409 problem of type resourceInUse
    And the Offboarding attempt of the winner is the only one that ran the checks
    And the status changes of P were, in order: OFFBOARDING, OFFBOARDED

  @AC_OFFB-4_AC3
  Scenario: After a STOPPED attempt a new attempt runs
    Given a consumer participant P that can be off-boarded
    And agent 1 reports 1 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    Given the agent of P now reports 0 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED

  @AC_OFFB-4_AC3 @AC_OFFB-9_AC1
  Scenario: After an INTERRUPTED attempt a new attempt runs
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 to the revocation of credential 1
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED

  @AC_OFFB-4_AC4
  Scenario: After an attempt that ended with an error answer a new attempt is not refused
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back shows ACTIVE
    When operator1 off-boards P
    Then the answer is a problem of type dependencyUnavailable with status 503
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED

  @AC_OFFB-4_AC5 @slow
  Scenario: An attempt for another participant is not refused while one is running
    Given a consumer participant P that can be off-boarded
    And agent 1 answers after 5 seconds with 0 agreements and 0 negotiations
    And a second participant Q that can be off-boarded
    When operator1 starts the off-boarding of P in the background
    And 1 seconds pass
    And operator2 off-boards Q
    Then the answer status is 201
    When the background off-boarding has ended
    Then the background answer is 201 with result COMPLETED

  @AC_OFFB-4_AC6 @AC_OFFB-4_AC4 @slow @fault
  Scenario: After a crash the lock holds for 120 seconds and then lapses
    Given a consumer participant P that can be off-boarded
    And agent 1 answers after 25 seconds with 0 agreements and 0 negotiations
    When operator1 off-boards P and the backend is killed 3 seconds later and started again
    And operator2 off-boards P
    Then the answer is a problem of type resourceInUse with status 409
    When 135 seconds have passed since the backend was killed
    Given the agent of P now reports 0 agreements and 0 negotiations
    And the neighbours are set again as they stand now
    When operator2 off-boards P
    Then the answer is a recorded attempt with result COMPLETED

  @AC_OFFB-4_AC7 @slow
  Scenario: A revocation that never answers ends the attempt INTERRUPTED within 60 seconds and frees the lock
    Given a consumer participant P that can be off-boarded
    And the Identity Provider does not answer the revocation of credential 1
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the call took at most 60 seconds
    And the recorded attempt has participant status OFFBOARDING
    And the status changes of P were, in order: OFFBOARDING
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P
    Then the answer status is 201

  @AC_OFFB-4_AC10 @negative @slow
  Scenario: OFFBOARDED gives invalidState even while a lock is held
    Given a consumer participant P that can be off-boarded
    And agent 1 answers after 6 seconds with 0 agreements and 0 negotiations
    When operator1 starts the off-boarding of P in the background
    And 1 seconds pass
    And the Identity Provider now shows P as OFFBOARDED
    And operator2 off-boards P
    Then the answer is a problem of type invalidState with status 409
    When the background off-boarding has ended
