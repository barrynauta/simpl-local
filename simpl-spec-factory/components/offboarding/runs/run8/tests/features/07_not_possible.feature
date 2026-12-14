Feature: OFFB-7 A check that cannot be performed stops the off-boarding

  Background:
    Given I am "operator1"

  @AC_OFFB-7_AC1 @AC_OFFB-7_AC9 @D126 @slow @negative @OFFB-7
  Scenario: an agent that times out three times: NOT_POSSIBLE after two retries
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P does not answer in time
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And the Contract Manager of agent "a" of P was called 3 times

  @AC_OFFB-7_AC2 @slow @negative @OFFB-7
  Scenario: a Catalogue that keeps answering 503: NOT_POSSIBLE
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 503 for P
    When I off-board P
    Then check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And the Catalogue was called 3 times for P

  @AC_OFFB-7_AC3 @negative @slow @OFFB-7
  Scenario: one agent with contracts and one that cannot be reached: no count
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And P has an unreachable agent "b"
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

  @AC_OFFB-7_AC5 @D147 @D126 @slow @negative @OFFB-7
  Scenario: after five failed calls in a row the breaker is open and the agent is not called
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 500
    When I off-board P 5 times
    Then the Contract Manager of agent "a" of P was called 5 times
    When I look only at the calls from now on
    And I off-board P
    Then the Contract Manager of agent "a" of P was not called
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And the host of agent "a" of P is not used again

  @AC_OFFB-7_AC5 @D126 @D147 @slow @negative @OFFB-7
  Scenario: 404 answers do not count for the breaker
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 404
    When I off-board P 6 times
    Then the Contract Manager of agent "a" of P was called 6 times
    And the host of agent "a" of P is not used again

  @AC_OFFB-7_AC5 @D126 @D147 @slow @negative @OFFB-7
  Scenario: a successful call resets the breaker count
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 500
    When I off-board P 4 times
    Given the Contract Manager of agent "a" of P now reports 1 agreement and 0 negotiations
    When I off-board P
    Given the Contract Manager of agent "a" of P answers 500
    When I off-board P 4 times
    And I off-board P
    Then the Contract Manager of agent "a" of P was called 10 times
    And the host of agent "a" of P is not used again

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9 @D108 @negative @OFFB-7
  Scenario Outline: an answer that is not retried makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers <status>
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And the Contract Manager of agent "a" of P was called 1 times

    Examples:
      | status |
      | 500    |
      | 401    |
      | 403    |
      | 404    |

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9 @slow @negative @OFFB-7
  Scenario Outline: 502, 503 and 504 are retried twice, after 1 and 2 seconds
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers <status>
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And the Contract Manager of agent "a" of P was called 3 times
    And the retries to agent "a" of P waited about 1 and 2 seconds

    Examples:
      | status |
      | 502    |
      | 503    |
      | 504    |

  @AC_OFFB-7_AC7 @negative @OFFB-7
  Scenario Outline: a 200 whose body breaks the schema is NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 with the body <body>
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

    Examples:
      | body                                                                       |
      | {"agreements": 0, "countedAt": "2026-01-15T09:00:00Z"}                     |
      | {"agreements": -1, "negotiations": 0, "countedAt": "2026-01-15T09:00:00Z"} |
      | not json                                                                   |

  @AC_OFFB-7_AC8 @slow @OFFB-7
  Scenario: a timeout followed by a good answer passes
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P times out once and then reports 0 agreements and 0 negotiations
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "PASSED" without activeCount

  @AC_OFFB-7_AC10 @Q103 @slow @negative @OFFB-7
  Scenario: nobody answers: checks end after 30 seconds, all called in parallel
    Given P is an ACTIVE provider whose checks pass
    And P has a second agent "b" whose Contract Manager reports 0 agreements and 0 negotiations
    And the Contract Manager of agent "a" of P does not answer in time
    And the Contract Manager of agent "b" of P does not answer in time
    And the Catalogue does not answer in time for P
    When I off-board P
    Then the answer came between 28 and 60 seconds
    And the agents "a, b" and the Catalogue of P got their first call within 2 seconds of my call
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC11 @D106 @negative @OFFB-7
  Scenario: the Catalogue cannot map the participant (409): NOT_POSSIBLE
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 409 for P
    When I off-board P
    Then check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC13 @D119 @D135 @negative @OFFB-7
  Scenario Outline: a certificate that matches only a revoked or earlier suspended credential is not believed
    Given P is an ACTIVE consumer whose checks pass
    And agent "a" of P serves the certificate of a "<status>" credential and is recorded with a newer VALID one
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

    Examples:
      | status    |
      | REVOKED   |
      | SUSPENDED |

  @AC_OFFB-7_AC13 @D119 @D135 @negative @OFFB-7
  Scenario: an agent that presents a certificate that is not one of P's is not believed
    Given P is an ACTIVE consumer whose checks pass
    And agent "a" of P is recorded with the credentialId of another host
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
