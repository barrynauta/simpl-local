Feature: The resource description check for providers (OFFB-6)

  @AC_OFFB-6_AC1 @AC_OFFB-6_AC6 @D106
  Scenario: A provider with no active resource descriptions passes, asked by the Identity Provider id
    Given participant P is ACTIVE with roles PROVIDER
    And P has an agent whose latest credential is VALID
    And P holds 1 VALID credentials
    And the Catalogue reports 0 active resource descriptions
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the Catalogue stub was called with the participant id of P
    And the Catalogue was called with a service token with scope resourceDescription:read

  @AC_OFFB-6_AC2
  Scenario: Active resource descriptions stop the off-boarding
    Given participant P is ACTIVE with roles PROVIDER
    And P has an agent whose latest credential is VALID
    And P holds 1 VALID credentials
    And the Catalogue reports 3 active resource descriptions
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS FAILED with activeCount 3
    And the recorded attempt has participant status ACTIVE

  @AC_OFFB-6_AC3
  Scenario: A consumer is not checked in the Catalogue
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the Catalogue was not called

  @AC_OFFB-6_AC4 @AC_OFFB-6_AC5
  Scenario: A participant with both roles gets both checks
    Given a provider and consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the attempt lists exactly the checks ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS
    And the check ACTIVE_CONTRACTS has outcome PASSED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And agent 1 was called
    And the Catalogue was called

  @AC_OFFB-6_AC7 @D106
  Scenario: A provider that never held a credential is not looked up in the Catalogue
    Given participant P is ACTIVE with roles PROVIDER
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE
    And the Catalogue was not called
