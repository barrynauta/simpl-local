Feature: OFFB-5 Offboarding service checks every agent of the participant for active contracts
  Agents are the WireMock 'agents' host names of E103; the contract check path is /contract/v1/activeContractSummary
  (E103, D108). Each real agent presents the server certificate whose credentialId (D104) the stack serves as a
  fixture; the participant's agents carry that credentialId, so the binding check of AD-25 passes.

  Background:
    Given I am "operator1"

  @AC_OFFB-5_AC1 @E103 @D104 @SEC-10
  Scenario: One agent reporting 0 and 0 gives ACTIVE_CONTRACTS PASSED
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Contract Manager on "agent-a.example" was called 1 times
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount

  @AC_OFFB-5_AC2 @E103
  Scenario: 2 agreements and 1 negotiation give FAILED with activeCount 3
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports 2 agreements and 1 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 3
    And the attempt result is STOPPED

  @AC_OFFB-5_AC3 @E103
  Scenario: A negotiation in progress counts as active
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports 0 agreements and 1 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1

  @AC_OFFB-5_AC4 @E103
  Scenario Outline: An agent that is not asked makes the check NOT_POSSIBLE, even when another agent reports contracts
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has agent "agent-b.example" whose latest credential is VALID
    And participant P has agent "agent-c.example" whose latest credential is <status>
    And the Contract Manager on "agent-b.example" reports 2 agreements and 0 negotiations
    And the Contract Manager on "agent-c.example" reports 0 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Contract Manager on "agent-a.example" was called
    And the Contract Manager on "agent-b.example" was called
    And the Contract Manager on "agent-c.example" was not called
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And the attempt result is STOPPED

    Examples:
      | status    |
      | SUSPENDED |
      | REVOKED   |
      | EXPIRED   |

  @AC_OFFB-5_AC4 @E103
  Scenario: Without the agent that is not asked, the total over all agents is FAILED with activeCount 2
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has agent "agent-b.example" whose latest credential is VALID
    And the Contract Manager on "agent-b.example" reports 2 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    And the attempt result is STOPPED

  @AC_OFFB-5_AC5 @E103
  Scenario: The contract check runs for a consumer as for a provider
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Contract Manager on "agent-a.example" was called
    And the check ACTIVE_CONTRACTS has outcome PASSED

  @AC_OFFB-5_AC6 @E103
  Scenario: A participant without agents and without credentials: no Contract Manager is called, NOT_APPLICABLE
    Given participant P exists with status ACTIVE
    And participant P holds no credential in any status
    When I invoke offboardParticipant for P
    Then I receive status 201
    And no Contract Manager was called
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE

  @AC_OFFB-5_AC7 @E103
  Scenario: No agent but a credential in some status: NOT_POSSIBLE and STOPPED
    Given participant P exists with status ACTIVE
    And participant P has no agent
    And participant P holds credentials
      | status  | count |
      | EXPIRED | 1     |
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED

  @AC_OFFB-5_AC8 @E103 @E110 @SEC-10 @OWA-API8
  Scenario: The agent call uses mTLS with the governance authority's credential and carries no Tier 1 token
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Contract Manager on "agent-a.example" was called
    And the calls to "agent-a.example" carry no Authorization header
    And the check ACTIVE_CONTRACTS has outcome PASSED

  @AC_OFFB-5_AC9 @OWA-API3
  Scenario: The attempt holds only the outcome and activeCount, no contract details
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports 2 agreements and 1 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the answer holds no agreement or negotiation ids, contents or counterparties
    When I invoke getOffboarding for the last attempt of P
    Then I receive status 200
    And the answer holds no agreement or negotiation ids, contents or counterparties

  @AC_OFFB-5_AC10 @E103
  Scenario: The only agent's latest credential is SUSPENDED: not asked, NOT_POSSIBLE, P stays ACTIVE
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has agent "agent-a.example" whose latest credential is SUSPENDED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And no Contract Manager was called
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And the attempt result is STOPPED
    And participant.status is ACTIVE
    And the Identity Provider received no status change for P

  @AC_OFFB-5_AC11 @E103
  Scenario Outline: Every agent REVOKED or EXPIRED: no Contract Manager called, NOT_POSSIBLE
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has agent "agent-a.example" whose latest credential is <status>
    When I invoke offboardParticipant for P
    Then I receive status 201
    And no Contract Manager was called
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED
    And participant.status is ACTIVE

    Examples:
      | status  |
      | REVOKED |
      | EXPIRED |

  @AC_OFFB-5_AC12 @E103 @D103
  Scenario: The checks run before the off-boarding suspends anything
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Contract Manager on "agent-a.example" was called before the first suspension of a credential of P
    And the check ACTIVE_CONTRACTS has outcome PASSED
