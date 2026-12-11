Feature: OFFB-7 and OFFB-8 A check that cannot be performed, and a stopped off-boarding that changes nothing

  Background:
    Given I am "operator1"

  @AC_OFFB-7_AC1 @OFFB-7 @negative @D133 @slow
  Scenario: a Contract Manager that never answers makes the contract check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P does not answer
    When I off-board P
    Then the answer is 201
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-7_AC2 @OFFB-7 @negative @D133 @slow
  Scenario: a Catalogue that answers 503 every time makes the resource description check NOT_POSSIBLE
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 503 on every call for P
    When I off-board P
    Then check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE"
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And the Catalogue was called at most 3 times for P

  @AC_OFFB-7_AC3 @OFFB-7 @negative
  Scenario: one agent counts 1 and the other cannot be reached: NOT_POSSIBLE without a count
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And P has an agent "b" that cannot be reached
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And activeCount is present and at least 1 exactly when the outcome is FAILED
    And result is "STOPPED"

  @AC_OFFB-7_AC5 @OFFB-7 @negative @ARCH-34 @D126 @D147
  Scenario: an agent with an open circuit breaker is not called
    Given P is an ACTIVE consumer whose checks pass
    And the circuit breaker of the agent "a" of P is open
    When I off-board P
    Then the Contract Manager of agent "a" of P was called 0 times
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"

  @AC_OFFB-7_AC6 @OFFB-7 @negative @D133
  Scenario: a Contract Manager that answers 500 is called once and the check is NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 500
    When I off-board P
    Then the Contract Manager of agent "a" of P was called 1 time
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"

  @AC_OFFB-7_AC6 @OFFB-7 @negative @D133 @slow
  Scenario: a Contract Manager that answers 504 every time ends NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 504
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"

  @AC_OFFB-7_AC7 @OFFB-7 @negative
  Scenario Outline: an answer that is not a valid summary makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers <answer>
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"

    Examples:
      | answer                                |
      | 401                                   |
      | 403                                   |
      | 200 with a body without negotiations  |
      | 200 with a negative count             |

  @AC_OFFB-7_AC8 @OFFB-7 @D133 @slow
  Scenario: a timeout and then a good answer on the first retry gives PASSED
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P times out on the first call and reports 0 agreements and 0 negotiations on the first retry
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "PASSED"

  @AC_OFFB-7_AC9 @OFFB-7 @D133 @slow
  Scenario: an agent that answers 503 is called three times with waits of 1 and 2 seconds
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 503
    When I off-board P
    Then the Contract Manager of agent "a" of P was called 3 times
    And the three calls came after waits of at least 1 and 2 seconds

  @AC_OFFB-7_AC9 @OFFB-7 @negative @D133
  Scenario Outline: an agent that answers 500 or a 4xx is called once
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers <code>
    When I off-board P
    Then the Contract Manager of agent "a" of P was called 1 time

    Examples:
      | code |
      | 500  |
      | 401  |
      | 403  |
      | 404  |

  @AC_OFFB-7_AC10 @OFFB-7 @Q101 @slow
  Scenario: nothing answers: the checks end after 30 seconds and the answer comes within 60 seconds
    Given P is an ACTIVE provider whose checks pass
    And P has an agent "b" whose Contract Manager reports 0 agreements and 0 negotiations
    And the Contract Manager of agent "a" of P does not answer
    And the Contract Manager of agent "b" of P does not answer
    And the Catalogue does not answer for P
    When I off-board P
    Then the answer was given within 60 seconds
    And each agent and the Catalogue received the first call within 2 seconds of my call
    And the checks ended about 30 seconds after my call
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE"
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC11 @OFFB-7 @negative
  Scenario: the Catalogue cannot translate the participant id: NOT_POSSIBLE, never PASSED
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 409 on every call for P
    When I off-board P
    Then check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE"
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC13 @OFFB-7 @negative @AD-25
  Scenario: an agent that presents the certificate of another participant is not trusted
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    And the agent "a" of P presents a certificate that is not one of the credentials of Q
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"

  @AC_OFFB-8_AC1 @OFFB-8
  Scenario: a failed contract check and a passed resource description check are both shown
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And the Catalogue reports active 0 for P
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"
    And participant.status is "ACTIVE"
    And revokedCredentials is 0
    And disabledAccounts is 0
    And notification is "NOT_APPLICABLE"

  @AC_OFFB-8_AC2 @OFFB-8 @negative
  Scenario: a stopped attempt changes nothing anywhere
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    And no PUT status was sent for P
    And no PATCH was sent for P
    And no Users and Roles call was made for P
    And no EmailNotification for P is published within 15 seconds
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-8_AC3 @OFFB-8 @D152
  Scenario: the Catalogue is still called after a failed contract check
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then the Catalogue was called for P
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1

  @AC_OFFB-8_AC4 @OFFB-8
  Scenario: both checks fail with their own counts
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    And the Catalogue reports active 3 for P
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 2
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "FAILED" with activeCount 3

  @AC_OFFB-8_AC5 @OFFB-8 @negative
  Scenario: a contract check that is NOT_POSSIBLE stops the attempt
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P answers 500
    And the Catalogue reports active 0 for P
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"

  @AC_OFFB-8_AC6 @OFFB-8
  Scenario: the stopped attempt can be read again with the same outcomes
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    And I note the answer as "first"
    And I read the Location of the last answer
    Then the answer is 200
    And result is "STOPPED"
    And the attempt read equals "first" in every member except notification

  @AC_OFFB-8_AC7 @OFFB-8
  Scenario: after the contracts end a repeated attempt can complete
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When I off-board P again
    Then the Contract Manager of agent "a" of P was called at least once
    And the Catalogue was called for P
    And result is "COMPLETED"

  @AC_OFFB-8_AC8 @OFFB-8
  Scenario: a consumer with a failed contract check: the resource description check is NOT_APPLICABLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
    And result is "STOPPED"

  @AC_OFFB-8_AC9 @OFFB-8
  Scenario: activeCount is present exactly when the outcome is FAILED
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then activeCount is present and at least 1 exactly when the outcome is FAILED
