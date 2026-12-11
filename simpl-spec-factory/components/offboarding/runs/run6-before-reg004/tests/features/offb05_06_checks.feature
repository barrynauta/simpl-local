Feature: OFFB-5 and OFFB-6 The contract check and the resource description check

  Background:
    Given I am "operator1"

  @AC_OFFB-5_AC1 @OFFB-5
  Scenario: one agent with nothing active: the contract check passes
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called 1 time
    And check "ACTIVE_CONTRACTS" is "PASSED"

  @AC_OFFB-5_AC2 @OFFB-5
  Scenario: agreements and a negotiation are counted together
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 1 negotiation
    When I off-board P
    Then the answer is 201
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 3
    And result is "STOPPED"

  @AC_OFFB-5_AC3 @OFFB-5
  Scenario: a negotiation in progress counts as active
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 1 negotiation
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1

  @AC_OFFB-5_AC4 @OFFB-5 @D135
  Scenario Outline: an agent that is not asked makes the check NOT_POSSIBLE, and the total is the sum when all are asked
    Given P is an ACTIVE consumer whose checks pass
    And P has an agent "b" whose Contract Manager reports 2 agreements and 0 negotiations
    And P has an agent "c" whose latest credential is <status>
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called 1 time
    And the Contract Manager of agent "b" of P was called 1 time
    And the Contract Manager of agent "c" of P was called 0 times
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"

    Examples:
      | status    |
      | SUSPENDED |
      | REVOKED   |
      | EXPIRED   |

  @AC_OFFB-5_AC4 @OFFB-5
  Scenario: with every agent asked the count is the total over all agents
    Given P is an ACTIVE consumer whose checks pass
    And P has an agent "b" whose Contract Manager reports 2 agreements and 0 negotiations
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 2

  @AC_OFFB-5_AC5 @OFFB-5 @D152
  Scenario: a consumer gets the contract check on every agent like a provider
    Given P is an ACTIVE consumer whose checks pass
    And P has an agent "b" whose Contract Manager reports 0 agreements and 0 negotiations
    When I off-board P
    Then the Contract Manager of agent "a" of P was called 1 time
    And the Contract Manager of agent "b" of P was called 1 time
    And check "ACTIVE_CONTRACTS" is "PASSED"

  @AC_OFFB-5_AC6 @OFFB-5 @A18 @A40 @D150
  Scenario: no agent and no credential in any status: NOT_APPLICABLE, with every status list read with one token
    Given participant P is ACTIVE
    And P has no agent and no credential
    When I off-board P
    Then the answer is 201
    And no Contract Manager was called for P
    And the credentials of P were listed for each of the statuses VALID, SUSPENDED, REVOKED and EXPIRED with the same token
    And check "ACTIVE_CONTRACTS" is "NOT_APPLICABLE"

  @AC_OFFB-5_AC7 @OFFB-5
  Scenario: no agent but a credential in some status: NOT_POSSIBLE and STOPPED
    Given participant P is ACTIVE
    And P has no agent but holds an EXPIRED credential
    When I off-board P
    Then check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"

  @AC_OFFB-5_AC8 @OFFB-5 @OWA-API10
  Scenario: the agent is called with the governance authority's own credential and without the operator's token
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called with GET and no Authorization header
    And check "ACTIVE_CONTRACTS" is "PASSED"

  @AC_OFFB-5_AC9 @OFFB-5
  Scenario: the attempt holds only the outcome and the count of the contract check
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 1 negotiation
    When I off-board P
    Then the attempt holds only the outcome and the count of ACTIVE_CONTRACTS

  @AC_OFFB-5_AC10 @OFFB-5 @negative
  Scenario: an agent whose latest credential is SUSPENDED is not asked
    Given participant P is ACTIVE
    And P has no agent and no credential
    And P has an agent "a" whose latest credential is SUSPENDED
    When I off-board P
    Then no Contract Manager was called for P
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-5_AC11 @OFFB-5 @negative
  Scenario Outline: agents whose latest credential is REVOKED or EXPIRED are not asked, and the check is not PASSED
    Given participant P is ACTIVE
    And P has no agent and no credential
    And P has an agent "a" whose latest credential is <status>
    When I off-board P
    Then no Contract Manager was called for P
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"
    And the Identity Provider shows P with status "ACTIVE"

    Examples:
      | status  |
      | REVOKED |
      | EXPIRED |

  @AC_OFFB-5_AC12 @OFFB-5 @D130
  Scenario: the checks run before anything is suspended
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the Contract Manager of P was called before the first PATCH for P
    And check "ACTIVE_CONTRACTS" is "PASSED"

  @AC_OFFB-5_AC13 @OFFB-5 @negative @D145 @A28
  Scenario: with 21 agents only the first 20 in the order of the agent list are asked
    Given participant P is ACTIVE
    And P has 21 agents whose latest credential is VALID and whose Contract Managers report 0 agreements and 0 negotiations
    When I off-board P
    Then the Contract Managers of the first 20 agents of P were called and the 21st was not
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And result is "STOPPED"

  @AC_OFFB-6_AC1 @OFFB-6 @D152
  Scenario: a provider with no active resource description passes the check
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the Catalogue was called for P
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"

  @AC_OFFB-6_AC2 @OFFB-6
  Scenario: active resource descriptions fail the check with their count
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue reports active 3 for P
    When I off-board P
    Then check "ACTIVE_RESOURCE_DESCRIPTIONS" is "FAILED" with activeCount 3
    And result is "STOPPED"

  @AC_OFFB-6_AC3 @OFFB-6
  Scenario: a consumer only: the Catalogue is not called and the check is NOT_APPLICABLE
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the Catalogue was not called for P
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"

  @AC_OFFB-6_AC4 @OFFB-6
  Scenario: provider and consumer: both checks run and are listed
    Given P is an ACTIVE provider and consumer whose checks pass
    When I off-board P
    Then checks hold one entry for each of ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS
    And the Catalogue was called for P

  @AC_OFFB-6_AC5 @OFFB-6 @AD-22
  Scenario: the roles of the participant read decide: both roles run both checks, a consumer role only skips the Catalogue
    Given participant P is ACTIVE with participantRoles PROVIDER and CONSUMER
    And the Catalogue reports active 0 for P
    When I off-board P
    Then the Catalogue was called for P
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"

  @AC_OFFB-6_AC6 @OFFB-6 @OWA-API10
  Scenario: the Catalogue is called with the Identity Provider id and a service token
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the Catalogue path carries the Identity Provider id of P
    And the Catalogue call for P carries a service token with the scope "resourceDescription:read"

  @AC_OFFB-6_AC7 @OFFB-6 @A18
  Scenario: a provider that never held a credential: the Catalogue is not called and the check is NOT_APPLICABLE
    Given participant P is ACTIVE with participantRoles PROVIDER
    And P has no agent and no credential
    When I off-board P
    Then the Catalogue was not called for P
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
    And check "ACTIVE_CONTRACTS" is "NOT_APPLICABLE"
