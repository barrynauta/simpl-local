Feature: Contract check, resource description check and STOPPED attempts (OFFB-5, OFFB-6, OFFB-8)

  @AC_OFFB-5_AC1 @D108
  Scenario: The contract check calls the agent's active contract summary and passes
    Given a consumer P that passes its check
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome PASSED
    And the contract manager of agent "a" of P was called
    And the call to agent "a" of P asks for the path "/contract/v1/activeContractSummary" and carries no Authorization header

  @AC_OFFB-5_AC2 @AC_OFFB-8_AC1
  Scenario: Agreements and negotiations are added up and the attempt is STOPPED
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 2 agreements and 1 negotiations
    When I off-board P
    Then the response status is 201
    And the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 3
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the attempt participant is P with status ACTIVE
    And the attempt member "revokedCredentials" is 0
    And the attempt member "disabledAccounts" is 0
    And the attempt member "notification" is "NOT_APPLICABLE"

  @AC_OFFB-5_AC3
  Scenario: A negotiation in progress counts as active
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 1 negotiations
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1

  @AC_OFFB-5_AC4
  Scenario: An agent whose latest credential is not VALID is not asked and the count would be incomplete
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And P has an agent "b" reporting 2 agreements and 0 negotiations
    And P has an agent "c" whose latest credential is SUSPENDED and whose contract manager has no answer
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the contract manager of agent "a" of P was called
    And the contract manager of agent "b" of P was called
    And the contract manager of agent "c" of P was not called

  @AC_OFFB-5_AC4
  Scenario: The count is the total over all agents that are asked
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And P has an agent "b" reporting 2 agreements and 0 negotiations
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2

  @AC_OFFB-5_AC5 @AC_OFFB-6_AC3 @AC_OFFB-6_AC5 @AC_OFFB-8_AC8
  Scenario: A consumer only gets the contract check and no resource description check
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 1 agreements and 0 negotiations
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the contract manager of agent "a" of P was called
    And the Catalogue was not called for P
    And the attempt has result STOPPED

  @AC_OFFB-5_AC6 @AC_OFFB-6_AC7 @A40
  Scenario Outline: A participant that never held a credential has nothing to check
    Given a participant P with roles "<roles>"
    And P has never held a credential
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And no contract manager of P was called
    And the Catalogue was not called for P
    And the credential lists of P were read for all four statuses with the same token
    And the attempt has result COMPLETED
    And the attempt member "revokedCredentials" is 0
    And the participant P has status OFFBOARDED in the Identity Provider

    Examples:
      | roles             |
      | CONSUMER          |
      | PROVIDER          |

  @AC_OFFB-5_AC7
  Scenario: No agent but an expired credential makes the contract check NOT_POSSIBLE
    Given a participant P with roles "CONSUMER"
    And P has never held a credential
    And P holds the credentials "EXPIRED"
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And no contract manager of P was called

  @AC_OFFB-5_AC9 @AC_OFFB-8_AC9
  Scenario: The attempt holds only the outcome and the count of a contract check
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 2 agreements and 3 negotiations
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 5
    And the attempt holds only check, outcome and activeCount per check

  @AC_OFFB-5_AC10 @O1
  Scenario: An agent whose credential is SUSPENDED is not asked and the check is NOT_POSSIBLE
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" whose latest credential is SUSPENDED and whose contract manager has no answer
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And no contract manager of P was called
    And the participant P has status ACTIVE in the Identity Provider

  @AC_OFFB-5_AC11
  Scenario Outline: When every recorded agent has a REVOKED or EXPIRED credential no agent is left to ask
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" whose latest credential is <status> and whose contract manager has no answer
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And no contract manager of P was called
    And the participant P has status ACTIVE in the Identity Provider

    Examples:
      | status  |
      | REVOKED |
      | EXPIRED |

  @AC_OFFB-5_AC12 @AC_OFFB-1_AC3 @D130
  Scenario: The contract check is made before the first suspension
    Given a consumer P that passes its check
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome PASSED
    And every contract manager call of P came before the first suspension of P

  @AC_OFFB-5_AC13 @A28 @Q103 @slow
  Scenario: At most 20 agents are asked and the rest makes the check NOT_POSSIBLE
    Given a participant P with roles "CONSUMER"
    And P has 21 agents that all report 0 agreements and 0 negotiations
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the contract manager of the first 20 agents of P were called and the others were not

  @AC_OFFB-5_AC8 @AC_OFFB-1_AC7
  Scenario: The operator's Tier 1 token is not sent to the participant agent
    Given a consumer P that passes its check
    When I off-board P
    Then the call to agent "a" of P asks for the path "/contract/v1/activeContractSummary" and carries no Authorization header

  @AC_OFFB-6_AC1 @AC_OFFB-6_AC6 @AC_OFFB-8_AC3
  Scenario: A provider with no active resource descriptions passes and the Catalogue gets the Identity Provider id
    Given a participant P that passes every check
    When I off-board P
    Then the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the Catalogue was called for P with the participant id in the path and a service token with scope "resourceDescription:read"

  @AC_OFFB-6_AC2 @AC_OFFB-8_AC3
  Scenario: Active resource descriptions make the attempt STOPPED
    Given a participant P that passes every check
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome FAILED with activeCount 3
    And the attempt check ACTIVE_CONTRACTS has outcome PASSED
    And the attempt has result STOPPED

  @AC_OFFB-6_AC4 @AC_OFFB-6_AC5
  Scenario: A participant that is both provider and consumer gets both checks
    Given a participant P that passes every check
    When I off-board P
    Then the attempt holds both checks

  @AC_OFFB-8_AC1
  Scenario: The contract check fails and the resource description check passes
    Given a participant P that passes every check
    And the contract manager of agent "a" of P reports 4 agreements and 0 negotiations
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 4
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the attempt has result STOPPED

  @AC_OFFB-8_AC2
  Scenario: A STOPPED attempt changes nothing at any neighbour and sends no e-mail
    Given a participant P that passes every check
    And P has the organization "Stopped Org"
    And the contract manager of agent "a" of P reports 1 agreements and 0 negotiations
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result STOPPED
    And the Identity Provider received no change for P
    And the participant P has status ACTIVE in the Identity Provider
    And Users and Roles received no call for P
    And no e-mail notice for the attempt is published within 6 seconds

  @AC_OFFB-8_AC4
  Scenario: Both checks fail with their own counts
    Given a participant P that passes every check
    And the contract manager of agent "a" of P reports 2 agreements and 0 negotiations
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome FAILED with activeCount 3
    And the attempt has result STOPPED

  @AC_OFFB-8_AC5 @AC_OFFB-7_AC11
  Scenario: A check that cannot be performed next to a passed one stops the attempt
    Given a participant P that passes every check
    And the Catalogue answers 409 invalidState for P
    When I off-board P
    Then the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the attempt check ACTIVE_CONTRACTS has outcome PASSED
    And the attempt has result STOPPED
    And the attempt participant is P with status ACTIVE

  @AC_OFFB-8_AC6
  Scenario: A STOPPED attempt can be read at its Location with the same outcomes
    Given a participant P that passes every check
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the attempt has result STOPPED
    And reading the attempt again at its Location answers 200 with the same body

  @AC_OFFB-8_AC7
  Scenario: After the participant ended its contracts a new attempt runs every check again and completes
    Given a participant P that passes every check
    And the contract manager of agent "a" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the attempt has result STOPPED
    When the contract manager of agent "a" of P reports 0 agreements and 0 negotiations
    And I off-board P again
    Then the attempt has result COMPLETED
    And the contract manager of agent "a" of P was called

  @AC_OFFB-6_AC5
  Scenario: A participant with the role CONSUMER only does not call the Catalogue even when it would fail
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And the Catalogue answers 503 for P
    When I off-board P
    Then the attempt has result COMPLETED
    And the Catalogue was not called for P
