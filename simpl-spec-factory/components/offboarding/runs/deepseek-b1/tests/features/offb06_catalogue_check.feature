Feature: OFFB-6 A provider is checked for active resource descriptions

  Background:
    Given I am "operator1"

  @AC_OFFB-6_AC1 @D106
  Scenario: a provider with no active resource description passes
    Given P is an ACTIVE provider whose checks pass
    And P has participantRoles "PROVIDER"
    When I off-board P
    Then the answer is 201
    And the Catalogue was called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount

  @AC_OFFB-6_AC2
  Scenario: three active resource descriptions fail the check
    Given P is an ACTIVE provider whose checks pass
    And P has participantRoles "PROVIDER"
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome FAILED with activeCount 3
    And result is "STOPPED"

  @AC_OFFB-6_AC3 @AC_OFFB-6_AC5 @D152
  Scenario: a consumer only is not looked up in the Catalogue
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Catalogue was not called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE and no activeCount

  @AC_OFFB-6_AC4 @AC_OFFB-6_AC5 @D152
  Scenario: a participant with both roles gets both checks
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was called
    And the Catalogue was called for P
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount

  @AC_OFFB-6_AC6 @E101
  Scenario: the Catalogue is asked by participant id with a service token
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the Catalogue call for P carries a service token with scope "resourceDescription:read"

  @AC_OFFB-6_AC7
  Scenario: a provider that never held a credential is not looked up
    Given P is an ACTIVE provider without any agent or credential
    When I off-board P
    Then the answer is 201
    And the Catalogue was not called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE and no activeCount
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE and no activeCount
