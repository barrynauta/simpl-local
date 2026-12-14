Feature: OFFB-5 Every agent of the participant is checked for active contracts

  Background:
    Given I am "operator1"

  @AC_OFFB-5_AC1 @OFFB-5
  Scenario: one agent with nothing active passes
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called 1 times
    And check "ACTIVE_CONTRACTS" is "PASSED" without activeCount

  @AC_OFFB-5_AC2 @AC_OFFB-5_AC3 @D109 @OFFB-5
  Scenario Outline: active agreements and negotiations are counted
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports <agreements> agreements and <negotiations> negotiations
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "FAILED" with activeCount <count>
    And result is "STOPPED"

    Examples:
      | agreements | negotiations | count |
      | 2          | 1            | 3     |
      | 0          | 1            | 1     |

  @AC_OFFB-5_AC4 @negative @OFFB-5
  Scenario Outline: a recorded agent that is not asked makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And P has a second agent "b" whose Contract Manager reports 2 agreements and 0 negotiations
    And P has a further agent "c" whose latest credential is "<status>"
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And the Contract Manager of agent "a" of P was called 1 times
    And the Contract Manager of agent "b" of P was called 1 times
    And the Contract Manager of agent "c" of P was not called

    Examples:
      | status    |
      | SUSPENDED |
      | REVOKED   |
      | EXPIRED   |

  @AC_OFFB-5_AC4 @OFFB-5
  Scenario: without the unasked agent the counts of all agents are added
    Given P is an ACTIVE consumer whose checks pass
    And P has a second agent "b" whose Contract Manager reports 2 agreements and 0 negotiations
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 2

  @AC_OFFB-5_AC5 @OFFB-5
  Scenario: a consumer only still gets the contract check on every agent
    Given P is an ACTIVE consumer whose checks pass
    And P has a second agent "b" whose Contract Manager reports 0 agreements and 0 negotiations
    When I off-board P
    Then the Contract Manager of agent "a" of P was called 1 times
    And the Contract Manager of agent "b" of P was called 1 times
    And check "ACTIVE_CONTRACTS" is "PASSED" without activeCount

  @AC_OFFB-5_AC6 @D150 @D152 @OFFB-5
  Scenario: no agent and no credential in any status: NOT_APPLICABLE after reading every status
    Given P is an ACTIVE consumer with no agent and no credential
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_APPLICABLE" without activeCount
    And no Contract Manager was called for P
    And the credential lists of P were read for "VALID, SUSPENDED, REVOKED, EXPIRED" with the same exchanged token

  @AC_OFFB-5_AC7 @negative @OFFB-5
  Scenario Outline: a credential but no recorded agent: NOT_POSSIBLE
    Given P is an ACTIVE consumer with no agent and one credential with status "<status>"
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

    Examples:
      | status  |
      | EXPIRED |
      | REVOKED |
      | VALID   |

  @AC_OFFB-5_AC8 @SEC-06 @OFFB-5
  Scenario: the agent gets no Tier 1 token
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the calls to the agents of P carry no Authorization header

  @AC_OFFB-5_AC9 @OFFB-5
  Scenario: the record keeps only the outcome and the count
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 4 agreements and 2 negotiations
    When I off-board P
    Then the answer is 201
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 6
    And the checks hold only the members check, outcome and activeCount

  @AC_OFFB-5_AC10 @negative @OFFB-5
  Scenario: an agent suspended before the off-boarding stops it
    Given P is an ACTIVE consumer whose checks pass
    And agent "a" of P has latest credential "SUSPENDED"
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And no Contract Manager was called for P

  @AC_OFFB-5_AC11 @negative @OFFB-5
  Scenario: every agent revoked or expired: no one to ask
    Given P is an ACTIVE consumer whose checks pass
    And agent "a" of P has latest credential "REVOKED"
    And P has a further agent "b" whose latest credential is "EXPIRED"
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And no Contract Manager was called for P

  @AC_OFFB-5_AC12 @OFFB-5
  Scenario: the agent is asked before any suspension
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "PASSED" without activeCount
    And every agent call for P came before the first PATCH for P

  @AC_OFFB-5_AC13 @D145 @NFR-04 @negative @slow @OFFB-5
  Scenario: with 21 agents only the first 20 are asked
    Given P is an ACTIVE consumer whose checks pass
    And P has 21 agents in all, each reporting 0 agreements and 0 negotiations
    When I off-board P
    Then the first 20 agents of P were called and the last agent was not
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

  @D135 @OFFB-5
  Scenario: the agent certificate may match any VALID agent credential of the participant
    Given P is an ACTIVE consumer whose checks pass
    And P has a second agent "b" whose Contract Manager reports 0 agreements and 0 negotiations
    And the agent entries "a" and "b" of P carry each other's credentialId
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "PASSED" without activeCount
