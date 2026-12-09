@OFFB-6
Feature: OFFB-6 The active resource description check asks the Catalogue for providers

  Background:
    Given I am "operator1"

  @AC_OFFB-6_AC1
  Scenario: a provider with 0 active resource descriptions passes the check
    Given P is an ACTIVE provider whose checks pass
    And P has participantRoles "PROVIDER"
    When I off-board P
    Then the answer is 201
    And the Catalogue was called for P
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "PASSED" without activeCount

  @AC_OFFB-6_AC2
  Scenario: a provider with 3 active resource descriptions fails the check and the attempt stops
    Given P is an ACTIVE provider whose checks pass
    And P has participantRoles "PROVIDER"
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "FAILED" with activeCount 3
    And result is "STOPPED"

  @AC_OFFB-6_AC3
  Scenario: a consumer only is not checked at the Catalogue
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the Catalogue was not called for P
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "NOT_APPLICABLE" without activeCount

  @AC_OFFB-6_AC4 @D152
  Scenario: a provider and consumer gets both checks
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the answer is 201
    And checks holds one entry for each check
    And the Catalogue was called for P
    And the Contract Manager of agent "a" of P was called

  @AC_OFFB-6_AC5
  Scenario Outline: the identity attributes decide the roles; unknown or no attributes count as both
    Given P is an ACTIVE consumer whose checks pass
    And P has participantRoles "<roles>"
    When I off-board P
    Then the answer is 201
    And the Catalogue <called> for P
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "<outcome>" without activeCount

    Examples:
      | roles              | called         | outcome        |
      | PROVIDER, CONSUMER | was called     | PASSED         |
      | CONSUMER           | was not called | NOT_APPLICABLE |

  @AC_OFFB-6_AC6 @D106
  Scenario: the Catalogue path carries the Identity Provider id of P and a service token
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then the answer is 201
    And the Catalogue call for P carries the Identity Provider id of P in its path
    And the Catalogue call for P carries a service token with scope "resourceDescription:read"

  @AC_OFFB-6_AC7
  Scenario: a provider without agent and credential: the Catalogue is not called and both checks are NOT_APPLICABLE
    Given participant P is ACTIVE
    And P has participantRoles "PROVIDER"
    And P has no agent and no credential
    When I off-board P
    Then the answer is 201
    And the Catalogue was not called for P
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "NOT_APPLICABLE" without activeCount
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_APPLICABLE" without activeCount
