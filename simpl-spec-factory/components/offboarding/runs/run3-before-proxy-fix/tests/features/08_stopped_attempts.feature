Feature: Off-boarding stops and reports every failed check without changing anything (OFFB-8)

  @AC_OFFB-8_AC1 @AC_OFFB-8_AC9
  Scenario: A provider with active contracts is STOPPED and the other check is still reported
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    And agent "A1" reports 2 agreements and 0 negotiations
    And the Catalogue reports 0 active resource descriptions for "P"
    When I off-board "P"
    Then the answer status is 201
    And the attempt shows result "STOPPED" and participant status "ACTIVE"
    And the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_CONTRACTS" has activeCount 2
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" has no activeCount
    And the attempt counts are 0 revoked, 0 failed revocations, 0 disabled accounts and 0 failed accounts
    And the attempt notification is "NOT_APPLICABLE"

  @AC_OFFB-8_AC2 @D121 @D103
  Scenario: A STOPPED attempt changes nothing at any neighbour and sends no e-mail
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Onboarding has recorded 1 Tier 1 accounts for "P"
    And agent "A1" reports 1 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt has result "STOPPED"
    And no write call reached any neighbour for "P"
    And Users and Roles received no call for the accounts of "P"
    And the Identity Provider shows "P" with status "ACTIVE"
    And credential 1 of "P" was not changed
    And no e-mail notice for "P" is published

  @AC_OFFB-8_AC3
  Scenario: The Catalogue is still called when the contract check failed
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER"
    And agent "A1" reports 1 agreements and 0 negotiations
    When I off-board "P"
    Then the Catalogue was called 1 times for "P"
    And the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"

  @AC_OFFB-8_AC4 @AC_OFFB-8_AC9
  Scenario: Both checks failed with their counts at the same time
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    And agent "A1" reports 2 agreements and 0 negotiations
    And the Catalogue reports 3 active resource descriptions for "P"
    When I off-board "P"
    Then the attempt has result "STOPPED"
    And the attempt check "ACTIVE_CONTRACTS" has activeCount 2
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" has activeCount 3

  @AC_OFFB-8_AC5 @AC_OFFB-8_AC9
  Scenario: A check that is not possible next to a passed one stops the attempt
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    And agent "A1" answers with status 500
    And the Catalogue reports 0 active resource descriptions for "P"
    When I off-board "P"
    Then the attempt shows result "STOPPED" and participant status "ACTIVE"
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"

  @AC_OFFB-8_AC6
  Scenario: A STOPPED attempt is read back with the same outcomes
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" reports 2 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt has result "STOPPED"
    When I read the attempt at the Location header
    Then the answer is the same attempt as the one answered before

  @AC_OFFB-8_AC7
  Scenario: After the contracts have ended a new attempt runs every check again and completes
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    And agent "A1" reports 1 agreements and 0 negotiations
    And the Catalogue reports 2 active resource descriptions for "P"
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the contract check of "P" can now be performed with 0 agreements and 0 negotiations
    And the Catalogue reports 0 active resource descriptions for "P"
    When I off-board "P" again
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt check "ACTIVE_CONTRACTS" is "PASSED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"

  @AC_OFFB-8_AC8
  Scenario: A consumer with a failed contract check shows the resource check as not applicable
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" reports 1 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt has result "STOPPED"
    And the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
