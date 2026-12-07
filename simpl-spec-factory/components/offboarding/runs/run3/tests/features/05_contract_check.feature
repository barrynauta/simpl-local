Feature: Every agent of the participant is checked for active contracts (OFFB-5)

  @AC_OFFB-5_AC1 @AC_OFFB-5_AC9 @D103
  Scenario: One agent with no agreements and no negotiations passes
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And agent "A1" reports 0 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "PASSED"
    And the attempt check "ACTIVE_CONTRACTS" has no activeCount
    And every check of the attempt holds only outcome and activeCount
    And agent "A1" was called 1 times

  @AC_OFFB-5_AC2 @AC_OFFB-8_AC9
  Scenario: Agreements and negotiations are added up
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" reports 2 agreements and 1 negotiations
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_CONTRACTS" has activeCount 3
    And the attempt has result "STOPPED"

  @AC_OFFB-5_AC3
  Scenario: A negotiation in progress counts as active
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" reports 0 agreements and 1 negotiations
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_CONTRACTS" has activeCount 1

  @AC_OFFB-5_AC4
  Scenario: An agent that is not asked makes the check NOT_POSSIBLE without a count
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And participant "P" has an agent "A2" with latest credential "VALID"
    And participant "P" has an agent "A3" with latest credential "SUSPENDED"
    And agent "A1" reports 0 agreements and 0 negotiations
    And agent "A2" reports 2 agreements and 0 negotiations
    And agent "A3" reports 5 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt check "ACTIVE_CONTRACTS" has no activeCount
    And the attempt has result "STOPPED"
    And agent "A1" was called 1 times
    And agent "A2" was called 1 times
    And agent "A3" was called 0 times

  @AC_OFFB-5_AC4
  Scenario: Without the unasked agent the count is the total over all agents
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And participant "P" has an agent "A2" with latest credential "VALID"
    And agent "A1" reports 0 agreements and 0 negotiations
    And agent "A2" reports 2 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_CONTRACTS" has activeCount 2

  @AC_OFFB-5_AC5
  Scenario: A consumer is checked on every agent like a provider
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then agent "A1" was called 1 times
    And the attempt check "ACTIVE_CONTRACTS" is "PASSED"

  @AC_OFFB-5_AC7 @negative
  Scenario: No agent but a credential in some status is NOT_POSSIBLE
    Given participant "P" exists with status "ACTIVE"
    And participant "P" holds credentials "EXPIRED"
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt has result "STOPPED"
    And the Identity Provider shows "P" with status "ACTIVE"

  @AC_OFFB-5_AC10 @negative @O1
  Scenario: An agent whose latest credential is SUSPENDED is not asked
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "SUSPENDED"
    And agent "A1" reports 0 agreements and 0 negotiations
    And participant "P" holds credentials "SUSPENDED"
    When I off-board "P"
    Then agent "A1" was called 0 times
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt check "ACTIVE_CONTRACTS" has no activeCount
    And the attempt shows result "STOPPED" and participant status "ACTIVE"

  @AC_OFFB-5_AC11 @negative
  Scenario Outline: Agents whose latest credential is REVOKED or EXPIRED leave nobody to ask
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "<status>"
    And agent "A1" reports 0 agreements and 0 negotiations
    And participant "P" holds credentials "<status>"
    When I off-board "P"
    Then agent "A1" was called 0 times
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt shows result "STOPPED" and participant status "ACTIVE"

    Examples:
      | status  |
      | REVOKED |
      | EXPIRED |

  @AC_OFFB-5_AC12 @AD-23
  Scenario: The contract check is made before the first suspension
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "PASSED"
    And agent "A1" was called before the first suspension of "P"

  @AC_OFFB-5_AC13 @A28 @Q103 @E112
  Scenario: With 21 agents the first 20 are asked and the check is NOT_POSSIBLE
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has 21 agents "B" with latest credential "VALID"
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt has result "STOPPED"
    And the first 20 agents "B" were called and the others were not
