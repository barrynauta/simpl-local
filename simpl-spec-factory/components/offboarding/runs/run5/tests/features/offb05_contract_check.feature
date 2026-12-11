@OFFB-5
Feature: OFFB-5 The active contract check asks the Contract Manager of every agent of the participant

  Background:
    Given I am "operator1"

  @AC_OFFB-5_AC1 @E112 @D119
  Scenario: zero agreements and negotiations pass the contract check
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called
    And the check "ACTIVE_CONTRACTS" has outcome "PASSED" without activeCount

  @AC_OFFB-5_AC2
  Scenario: active agreements and negotiations fail the check with their sum and stop the attempt
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID
    And the Contract Manager of agent "a" of P reports 2 agreements and 1 negotiation
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 3
    And result is "STOPPED"

  @AC_OFFB-5_AC3 @D109
  Scenario: a negotiation in progress counts as active
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID
    And the Contract Manager of agent "a" of P reports 0 agreements and 1 negotiation
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 1

  @AC_OFFB-5_AC4 @D152
  Scenario Outline: an agent whose latest credential is not VALID is not asked, so the check is NOT_POSSIBLE
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    And P has the agent "b" whose latest credential is VALID
    And P has the agent "c" whose latest credential is <status>
    And the Contract Manager of agent "b" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called
    And the Contract Manager of agent "b" of P was called
    And the Contract Manager of agent "c" of P was not called
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

    Examples:
      | status    |
      | SUSPENDED |
      | REVOKED   |
      | EXPIRED   |

  @AC_OFFB-5_AC4
  Scenario: without the unasked agent the counts of all agents add up
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    And P has the agent "b" whose latest credential is VALID
    And the Contract Manager of agent "b" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 2

  @AC_OFFB-5_AC5
  Scenario: a consumer only gets the contract check on every agent
    Given participant P is ACTIVE
    And P has participantRoles "CONSUMER"
    And P has the agent "a" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    And P has the agent "b" whose latest credential is VALID and whose Contract Manager reports 0 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called
    And the Contract Manager of agent "b" of P was called

  @AC_OFFB-5_AC6 @D150
  Scenario: no agent and no credential in any status: NOT_APPLICABLE, read with one exchanged token
    Given participant P is ACTIVE
    And P has no agent and no credential
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the credential list of P was read for each status VALID, SUSPENDED, REVOKED and EXPIRED with the same exchanged token
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_APPLICABLE" without activeCount

  @AC_OFFB-5_AC7
  Scenario: no agent but a credential in some status: NOT_POSSIBLE and STOPPED
    Given participant P is ACTIVE
    And P has no agent and holds one EXPIRED credential
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"

  @AC_OFFB-5_AC8 @D135 @E112
  Scenario: the agent call carries no operator token
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the calls to the Contract Managers of P carry no Authorization header
    And the check "ACTIVE_CONTRACTS" has outcome "PASSED" without activeCount

  @AC_OFFB-5_AC9
  Scenario: the attempt holds only the outcome and the count of the contract check
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is VALID
    And the Contract Manager of agent "a" of P reports 2 agreements and 1 negotiation
    When I off-board P
    Then the answer is 201
    And every check holds only check, outcome and activeCount
    When I read the last attempt of P
    Then the answer is 200
    And every check holds only check, outcome and activeCount

  @AC_OFFB-5_AC10
  Scenario: the only agent is SUSPENDED: no call, NOT_POSSIBLE, STOPPED, P stays ACTIVE
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is SUSPENDED
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-5_AC11
  Scenario Outline: every agent REVOKED or EXPIRED: NOT_POSSIBLE, never PASSED
    Given participant P is ACTIVE
    And P has the agent "a" whose latest credential is <s1>
    And P has the agent "b" whose latest credential is <s2>
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

    Examples:
      | s1      | s2      |
      | REVOKED | EXPIRED |
      | REVOKED | REVOKED |

  @AC_OFFB-5_AC12
  Scenario: the contract check comes before the suspension
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called before any PATCH SUSPENDED
    And the check "ACTIVE_CONTRACTS" has outcome "PASSED" without activeCount

  @AC_OFFB-5_AC13 @D145 @Q103
  Scenario: 21 agents: the first 20 in list order are asked, the 21st is not, and the check is NOT_POSSIBLE
    Given participant P is ACTIVE
    And P has 21 agents whose latest credential is VALID and whose Contract Managers report 0 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the Contract Managers of agents a1 to a20 of P were called and agent a21 was not
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And result is "STOPPED"
