Feature: OFFB-5 Every agent of the participant is checked for active contracts

  Background:
    Given I am "operator1"

  @AC_OFFB-5_AC1 @E112 @SEC-10
  Scenario: one agent that reports nothing passes the check
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount

  @AC_OFFB-5_AC2 @AC_OFFB-5_AC9 @AC_OFFB-5_AC3 @D109
  Scenario Outline: <agreements> agreements and <negotiations> negotiations fail the check with <count>
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports <agreements> agreements and <negotiations> negotiations
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount <count>
    And result is "STOPPED"

    Examples:
      | agreements | negotiations | count |
      | 2          | 1            | 3     |
      | 0          | 1            | 1     |

  @AC_OFFB-5_AC4 @AC_OFFB-5_AC11
  Scenario Outline: a recorded agent whose latest credential is <status> is not asked and makes the check NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | VALID             |
      | b     | VALID             |
      | c     | <status>          |
    And the Contract Manager of agent "b" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called
    And the Contract Manager of agent "b" of P was called
    And the Contract Manager of agent "c" of P was not called
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"

    Examples:
      | status    |
      | SUSPENDED |
      | REVOKED   |
      | EXPIRED   |

  @AC_OFFB-5_AC4
  Scenario: without the third agent the counts of all agents are added up
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | VALID             |
      | b     | VALID             |
    And the Contract Manager of agent "b" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2

  @AC_OFFB-5_AC5
  Scenario: a consumer only has every agent checked
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | VALID             |
      | b     | VALID             |
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called
    And the Contract Manager of agent "b" of P was called
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount

  @AC_OFFB-5_AC6 @D150 @D152
  Scenario: no agent and no credential in any status: NOT_APPLICABLE
    Given P is an ACTIVE participant without any agent or credential
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the credential list of P was read for every status with one exchanged operator token
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE and no activeCount

  @AC_OFFB-5_AC7 @D152
  Scenario Outline: no agent but one <status> credential: NOT_POSSIBLE
    Given P is an ACTIVE consumer without any agent
    And P holds one <status> credential and no agent
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"

    Examples:
      | status  |
      | EXPIRED |
      | REVOKED |
      | VALID   |

  @AC_OFFB-5_AC8 @SEC-10 @OWASP-02
  Scenario: the agent is called over mTLS without the operator's token
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount
    And the call to the Contract Manager of P carries no Authorization header and no participant id

  @AC_OFFB-5_AC10
  Scenario: the only agent was suspended before: not asked, NOT_POSSIBLE, P stays ACTIVE
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | SUSPENDED         |
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-5_AC11
  Scenario: every agent revoked or expired: NOT_POSSIBLE, never PASSED
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | REVOKED           |
      | b     | EXPIRED           |
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-5_AC12
  Scenario: the contract check comes before the suspension
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount
    And the Contract Manager of P was called before the first suspension

  @AC_OFFB-5_AC13 @D145 @Q103 @NFR-04 @slow
  Scenario: with 21 agents only the first 20 are asked and the check is NOT_POSSIBLE
    Given P is an ACTIVE consumer whose checks pass
    And P has 21 agents with a VALID credential that all report nothing
    When I off-board P
    Then the answer is 201
    And the agents that were called are exactly the first 20 of P
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
