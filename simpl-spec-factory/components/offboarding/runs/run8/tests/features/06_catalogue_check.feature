Feature: OFFB-6 A provider is checked for active resource descriptions

  Background:
    Given I am "operator1"

  @AC_OFFB-6_AC1 @AC_OFFB-6_AC6 @D106 @OFFB-6
  Scenario: a provider with no active resource description passes
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the Catalogue was asked for P by its participant id
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED" without activeCount
    And the Catalogue call for P carries a service token with scope "resourceDescription:read"

  @AC_OFFB-6_AC2 @OFFB-6
  Scenario: a provider with three active resource descriptions is stopped
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then check "ACTIVE_RESOURCE_DESCRIPTIONS" is "FAILED" with activeCount 3
    And result is "STOPPED"

  @AC_OFFB-6_AC3 @AC_OFFB-6_AC5 @D152 @OFFB-6
  Scenario: a consumer only is not asked about resource descriptions
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the Catalogue was not called for P
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE" without activeCount

  @AC_OFFB-6_AC4 @AC_OFFB-6_AC5 @OFFB-6
  Scenario: a participant with both roles gets both checks
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the answer is 201
    And the Catalogue was asked for P by its participant id
    And the Contract Manager of agent "a" of P was called 1 times
    And the checks are exactly "ACTIVE_CONTRACTS, ACTIVE_RESOURCE_DESCRIPTIONS"

  @AC_OFFB-6_AC7 @D152 @OFFB-6
  Scenario: a provider that never held a credential: both checks NOT_APPLICABLE
    Given P is an ACTIVE provider with no agent and no credential
    When I off-board P
    Then the Catalogue was not called for P
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE" without activeCount
    And check "ACTIVE_CONTRACTS" is "NOT_APPLICABLE" without activeCount
