Feature: Off-boarding stops and reports every failed check (OFFB-8)

  @AC_OFFB-8_AC1 @AC_OFFB-8_AC2 @AC_OFFB-8_AC3
  Scenario: Active contracts stop a provider, the Catalogue is still asked, and nothing changes
    Given a provider and consumer participant P that can be off-boarded
    And Onboarding has recorded 1 Tier 1 user ids
    And agent 1 reports 2 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the recorded attempt has participant status ACTIVE
    And the attempt has field revokedCredentials equal to 0
    And the attempt has field disabledAccounts equal to 0
    And the attempt has field notification equal to "NOT_APPLICABLE"
    And the Catalogue was called
    And the Identity Provider stub received no status change for P
    And the Identity Provider stub received no credential change
    And no call went to Onboarding
    And no call went to Users and Roles at all
    And the Identity Provider stub shows P as ACTIVE
    And no EmailNotification for P is published

  @AC_OFFB-8_AC4
  Scenario: Both checks failed are shown with both counts
    Given a provider and consumer participant P that can be off-boarded
    And agent 1 reports 2 agreements and 0 negotiations
    And the Catalogue reports 3 active resource descriptions
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS FAILED with activeCount 3

  @AC_OFFB-8_AC5
  Scenario: A check that could not be performed next to a passed check stops the attempt
    Given a provider and consumer participant P that can be off-boarded
    And agent 1 has no answer set
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED
    And the recorded attempt has participant status ACTIVE

  @AC_OFFB-8_AC6 @AC_OFFB-11_AC2
  Scenario: A STOPPED attempt can be read through its Location header
    Given a provider and consumer participant P that can be off-boarded
    And agent 1 reports 1 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    When operator1 reads the attempt through the Location header
    Then reading the Location header answers 200 with the same id, participant, result, checks and revokedCredentials

  @AC_OFFB-8_AC7
  Scenario: After the contracts ended the same participant is off-boarded
    Given a provider and consumer participant P that can be off-boarded
    And agent 1 reports 1 agreements and 0 negotiations
    And the Catalogue reports 2 active resource descriptions
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    Given agent 1 reports 0 agreements and 0 negotiations
    And the Catalogue reports 0 active resource descriptions
    And the stubs of P are set again
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt lists exactly the checks ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS

  @AC_OFFB-8_AC8
  Scenario: A consumer with active contracts has the resource check NOT_APPLICABLE
    Given a consumer participant P that can be off-boarded
    And agent 1 reports 1 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 1
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE

  @AC_OFFB-8_AC9 @AC_OFFB-11_AC2
  Scenario: activeCount is present exactly when a check FAILED
    Given a provider and consumer participant P that can be off-boarded
    And agent 1 reports 4 agreements and 1 negotiation
    And the Catalogue answers 503
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And every check has activeCount exactly when it FAILED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 5
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
