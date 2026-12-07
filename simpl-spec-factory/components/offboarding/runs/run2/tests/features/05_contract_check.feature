Feature: The contract check over every agent of the participant (OFFB-5)

  @AC_OFFB-5_AC1 @D108
  Scenario: One agent without active contracts gives PASSED
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the check ACTIVE_CONTRACTS has outcome PASSED
    And agent 1 was called once with GET /contract/v1/activeContractSummary

  @AC_OFFB-5_AC2 @D109
  Scenario: Agreements and negotiations are added up
    Given a consumer participant P that can be off-boarded
    And agent 1 reports 2 agreements and 1 negotiation
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 3

  @AC_OFFB-5_AC3 @D109
  Scenario: A negotiation in progress counts as active
    Given a consumer participant P that can be off-boarded
    And agent 1 reports 0 agreements and 1 negotiation
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 1

  @AC_OFFB-5_AC4 @D108
  Scenario Outline: An agent whose latest credential is not VALID is not asked and the check is NOT_POSSIBLE
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P has an agent whose latest credential is VALID
    And P has an agent whose latest credential is <status>
    And agent 1 reports 0 agreements and 0 negotiations
    And agent 2 reports 2 agreements and 0 negotiations
    And agent 3 reports 0 agreements and 0 negotiations
    And P holds 1 VALID credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And agents 1, 2 were called and agent 3 was not
    And the recorded attempt has participant status ACTIVE
    And no revocation was sent

    Examples:
      | status    |
      | SUSPENDED |
      | REVOKED   |
      | EXPIRED   |

  @AC_OFFB-5_AC4
  Scenario: Without the third agent the count is the total over the agents
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P has an agent whose latest credential is VALID
    And agent 1 reports 0 agreements and 0 negotiations
    And agent 2 reports 2 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 2

  @AC_OFFB-5_AC5
  Scenario: A consumer is checked on every agent as a provider is
    Given a consumer participant P that can be off-boarded
    And agent 1 reports 1 agreements and 0 negotiations
    When operator1 off-boards P
    Then the check ACTIVE_CONTRACTS FAILED with activeCount 1
    And agent 1 was called

  @AC_OFFB-5_AC6 @AC_OFFB-5_AC6 @D108
  Scenario: A participant without any agent or credential in any status has the check NOT_APPLICABLE
    Given participant P is ACTIVE with roles CONSUMER
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE
    And the credential lists were read for every status with the same token
    And no agent of P was called

  @AC_OFFB-5_AC7
  Scenario: No agent but one EXPIRED credential gives NOT_POSSIBLE
    Given participant P is ACTIVE with roles CONSUMER
    And P holds 1 EXPIRED credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

  @AC_OFFB-5_AC8 @OWA-API10
  Scenario: The agent call carries no Authorization header
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the agent calls carry no Authorization header

  @AC_OFFB-5_AC9
  Scenario: The attempt holds only the outcome and the count of the check
    Given a consumer participant P that can be off-boarded
    And agent 1 reports 2 agreements and 3 negotiations
    When operator1 off-boards P
    Then the check ACTIVE_CONTRACTS FAILED with activeCount 5
    And every check holds only the members check, outcome and activeCount

  @AC_OFFB-5_AC10 @D108
  Scenario: A suspended agent is not asked and only the forced off-boarding remains
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is SUSPENDED
    And P holds 1 SUSPENDED credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And no agent of P was called
    And the recorded attempt has participant status ACTIVE

  @AC_OFFB-5_AC11
  Scenario Outline: Agents with only REVOKED or EXPIRED credentials leave no agent to ask
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is <status>
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And no agent of P was called

    Examples:
      | status  |
      | REVOKED |
      | EXPIRED |

  @AC_OFFB-5_AC12 @D103
  Scenario: The contract check comes before the first suspension
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the check ACTIVE_CONTRACTS has outcome PASSED
    And agent 1 was called before the first suspension

  @AC_OFFB-5_AC13 @Q103
  Scenario: Only the first 20 agents are asked
    Given participant P is ACTIVE with roles CONSUMER
    And P has 21 agents whose latest credential is VALID
    And every agent of P answers 0 agreements and 0 negotiations
    And P holds 1 VALID credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the first 20 agents were called and the others were not
