Feature: A provider is checked for active resource descriptions (OFFB-6)

  @AC_OFFB-6_AC1 @AC_OFFB-6_AC6 @D106
  Scenario: A provider with none passes and the Catalogue is asked by participant id
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER"
    And the Catalogue reports 0 active resource descriptions for "P"
    When I off-board "P"
    Then the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" has no activeCount
    And the Catalogue was called 1 times for "P"
    And the Catalogue was called with the participant id and a service token with the scope "resourceDescription:read" for "P"

  @AC_OFFB-6_AC2
  Scenario: Active resource descriptions fail the check
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER"
    And the Catalogue reports 3 active resource descriptions for "P"
    When I off-board "P"
    Then the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "FAILED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" has activeCount 3
    And the attempt has result "STOPPED"

  @AC_OFFB-6_AC3
  Scenario: A consumer only is not checked at the Catalogue
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Catalogue reports 4 active resource descriptions for "P"
    When I off-board "P"
    Then the Catalogue was called 0 times for "P"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
    And the attempt has result "COMPLETED"

  @AC_OFFB-6_AC4
  Scenario: A provider and consumer gets both checks, one entry each
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "PASSED"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"
    And the Catalogue was called 1 times for "P"
    And the attempt has the member "checks"

  @AC_OFFB-6_AC7
  Scenario: A provider with no agent and no credential does not call the Catalogue
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "PROVIDER"
    When I off-board "P"
    Then the Catalogue was called 0 times for "P"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_APPLICABLE"
