Feature: OFFB-8 Off-boarding stops and reports every failed check without changing anything

  Background:
    Given I am "operator1"

  @AC_OFFB-8_AC1 @D103
  Scenario: Active contracts and no resource descriptions: STOPPED with both outcomes, nothing changed
    Given participant P is an ACTIVE provider whose checks pass
    And the Contract Manager on "agent-a.example" reports 2 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive a 201 answer with an Offboarding body
    And the attempt result is STOPPED
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And participant.status is ACTIVE
    And the answer member "revokedCredentials" is 0
    And the answer member "disabledAccounts" is 0
    And the answer member "notification" is "NOT_APPLICABLE"

  @AC_OFFB-8_AC2 @D103 @E105
  Scenario: A STOPPED attempt changes nothing and writes no e-mail
    Given participant P is an ACTIVE provider whose checks pass
    And the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations
    And Onboarding has recorded the Tier 1 accounts "U1" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is STOPPED
    And the Identity Provider received no status change for P
    And no credential of P was changed
    And Users and Roles received no update
    And no EmailNotification for P is published

  @AC_OFFB-8_AC3 @D103
  Scenario: The Catalogue is still called when the contract check failed
    Given participant P is an ACTIVE provider whose checks pass
    And the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Catalogue was called for P
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED

  @AC_OFFB-8_AC4
  Scenario: 2 active contracts and 3 active resource descriptions: both FAILED with their counts
    Given participant P is an ACTIVE provider whose checks pass
    And the Contract Manager on "agent-a.example" reports 2 agreements and 0 negotiations
    And the Catalogue reports 3 active resource descriptions for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is STOPPED
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome FAILED with activeCount 3

  @AC_OFFB-8_AC5
  Scenario: Contract check NOT_POSSIBLE and resource description check PASSED: STOPPED, ACTIVE
    Given participant P is an ACTIVE provider whose checks pass
    And participant P has agent "agent-a.example" whose latest credential is SUSPENDED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is STOPPED
    And participant.status is ACTIVE
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED

  @AC_OFFB-8_AC6
  Scenario: The Location of a STOPPED attempt reads back STOPPED with the same outcomes
    Given participant P is an ACTIVE provider whose checks pass
    And the Catalogue reports 2 active resource descriptions for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I remember the last attempt as "A"
    And I read the Location header of the last answer and GET it
    Then I receive status 200
    And the attempt result is STOPPED
    And the answer equals attempt "A" in id, participant, result, checks and revokedCredentials

  @AC_OFFB-8_AC7 @D103
  Scenario: After the contracts ended and the descriptions were withdrawn, every check runs again and can complete
    Given participant P is an ACTIVE provider whose checks pass
    And the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations
    And the Catalogue reports 1 active resource descriptions for P
    And an attempt for P has ended with result STOPPED as "A1"
    And the Contract Manager on "agent-a.example" reports 0 agreements and 0 negotiations
    And the Catalogue reports 0 active resource descriptions for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And the check ACTIVE_CONTRACTS has outcome PASSED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the Contract Manager on "agent-a.example" was called 2 times
    And the Catalogue was called 2 times for P

  @AC_OFFB-8_AC8
  Scenario: A consumer with a failed contract check: FAILED and NOT_APPLICABLE, STOPPED
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the attempt result is STOPPED

  @AC_OFFB-8_AC9
  Scenario Outline: activeCount is present, at least 1, exactly when the outcome is FAILED
    Given participant P is an ACTIVE provider whose checks pass
    And the Contract Manager on "agent-a.example" reports <agreements> agreements and 0 negotiations
    And the Catalogue answers "<catalogue>" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And every check holds activeCount, at least 1, exactly when its outcome is FAILED
    When I invoke getOffboarding for the last attempt of P
    Then every check holds activeCount, at least 1, exactly when its outcome is FAILED

    Examples:
      | agreements | catalogue |
      | 1          | 409       |
      | 0          | 409       |
      | 3          | 503       |

  @AC_OFFB-8_AC9
  Scenario: A consumer: activeCount absent on the NOT_APPLICABLE check, present on the FAILED one
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports 2 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And every check holds activeCount, at least 1, exactly when its outcome is FAILED
