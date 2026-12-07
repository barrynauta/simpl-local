Feature: OFFB-6 Offboarding service checks a provider for active resource descriptions
  The Catalogue is a stub (E102, D106): it answers the count the test sets, by Identity Provider participant id.

  Background:
    Given I am "operator1"

  @AC_OFFB-6_AC1 @E102 @D106
  Scenario: A provider with 0 active resource descriptions passes the check
    Given participant P is an ACTIVE provider whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue was called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount

  @AC_OFFB-6_AC2 @E102
  Scenario: A provider with 3 active resource descriptions fails the check
    Given participant P is an ACTIVE provider whose checks pass
    And the Catalogue reports 3 active resource descriptions for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome FAILED with activeCount 3
    And the attempt result is STOPPED

  @AC_OFFB-6_AC3 @E102
  Scenario: A consumer only: the Catalogue is not called and the check is NOT_APPLICABLE
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue was not called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE

  @AC_OFFB-6_AC4 @E102 @E103
  Scenario: A provider and consumer: both checks run
    Given participant P is an ACTIVE provider and consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue was called for P
    And the Contract Manager on "agent-a.example" was called
    And checks holds exactly one entry for each check

  @AC_OFFB-6_AC5 @E102
  Scenario: participantRoles PROVIDER and CONSUMER (unmapped or no attribute): the Catalogue is called
    Given participant P is an ACTIVE provider and consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue was called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the check ACTIVE_CONTRACTS has outcome PASSED

  @AC_OFFB-6_AC5 @E102
  Scenario: participantRoles CONSUMER (DATA_CONSUMER only): the Catalogue is not called
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has participantRoles "CONSUMER"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue was not called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE

  @AC_OFFB-6_AC6 @E102 @E101 @D106
  Scenario: The Catalogue call carries the Identity Provider id of P and a service token with resourceDescription:read
    Given participant P is an ACTIVE provider whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue call for P carries the Identity Provider id of P in its path
    And the Catalogue calls for P carry a service token with scope "resourceDescription:read"

  @AC_OFFB-6_AC7 @E102
  Scenario: A provider that never held a credential: the Catalogue is not called, both checks NOT_APPLICABLE
    Given participant P exists with status ACTIVE
    And participant P has participantRoles "PROVIDER"
    And participant P holds no credential in any status
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue was not called for P
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the check ACTIVE_CONTRACTS has outcome NOT_APPLICABLE
