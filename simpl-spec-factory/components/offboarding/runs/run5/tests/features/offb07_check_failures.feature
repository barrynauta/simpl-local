@OFFB-7
Feature: OFFB-7 A check that cannot be performed shows NOT_POSSIBLE and stops the attempt

  Background:
    Given I am "operator1"

  @AC_OFFB-7_AC1 @E107 @slow
  Scenario: a Contract Manager that never answers makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P does not answer within 10 seconds
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC2 @D133
  Scenario: a Catalogue that answers 503 on every try makes the check NOT_POSSIBLE
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 503 for P
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC3
  Scenario: one agent with an agreement and one unreachable agent: NOT_POSSIBLE without a count
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID
    And P has the agent "b" whose latest credential is VALID
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And agent "b" of P cannot be reached
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

  @AC_OFFB-7_AC5 @D126 @D147 @MSV-07
  Scenario: after 5 failed calls the breaker of the agent is open and the agent is not called
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 503
    When I off-board P 5 times
    Then the Contract Manager of agent "a" of P was called 15 times
    When I off-board P again
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called 15 times
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And the agent host of agent "a" of P is not used again in this run

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9 @D133
  Scenario: a 500 answer is not retried and makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 500
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And the Contract Manager of agent "a" of P was called 1 time

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9 @D133
  Scenario Outline: a 502, 503 or 504 on every try is retried twice, after 1 and 2 seconds
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers <code>
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And the Contract Manager of agent "a" of P was called 3 times
    And the retries of agent "a" of P came after waits of at least 1 and then 2 seconds

    Examples:
      | code |
      | 502  |
      | 503  |
      | 504  |

  @AC_OFFB-7_AC7 @AC_OFFB-7_AC9
  Scenario Outline: a 401, 403 or another 4xx is not retried and makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers <code>
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And the Contract Manager of agent "a" of P was called 1 time

    Examples:
      | code |
      | 401  |
      | 403  |
      | 400  |

  @AC_OFFB-7_AC7
  Scenario Outline: a 200 answer that does not match ActiveContractSummary makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 with <body>
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount

    Examples:
      | body                                  |
      | a body without the negotiations member |
      | a negative count                      |

  @AC_OFFB-7_AC8 @AC_OFFB-7_AC9 @E107
  Scenario: a timeout followed by an answer on the first retry passes the check
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P times out on the first call and then reports 0 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "PASSED" without activeCount
    And the Contract Manager of agent "a" of P was called 2 times

  @AC_OFFB-7_AC10 @Q103 @E107 @slow
  Scenario: two agents and the Catalogue that never answer are called in parallel and the answer comes within 60 seconds
    Given P is an ACTIVE provider whose checks pass
    And P has the agent "b" whose latest credential is VALID
    And the Contract Manager of agent "a" of P does not answer within 10 seconds
    And the Contract Manager of agent "b" of P does not answer within 10 seconds
    And the Catalogue does not answer for P
    When I off-board P and note the time
    Then the answer is 201
    And the answer arrives within 60 seconds of the call
    And the answer arrives within 32 seconds of the call
    And each of the two agents and the Catalogue received its first call within 2 seconds of my call
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC11
  Scenario: a Catalogue 409 invalidState is NOT_POSSIBLE, never PASSED
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 409 for P
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC13 @D135 @E112
  Scenario: an agent that presents the certificate of another participant is not trusted
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    And agent "a" of P presents the certificate of another participant
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

  @D135 @E112
  Scenario: an agent that presents another VALID agent credential of the same participant is trusted
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    And P has the agent "b" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    And the agents "a" and "b" of P are each recorded with the credential of the other
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "PASSED" without activeCount

  @D108
  Scenario: an agent without the active contract check makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P has no active contract check
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
