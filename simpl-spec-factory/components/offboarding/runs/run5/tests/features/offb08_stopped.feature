@OFFB-8
Feature: OFFB-8 A failed or impossible check stops the attempt without any change

  Background:
    Given I am "operator1"

  @AC_OFFB-8_AC1 @AC_OFFB-8_AC2 @AC_OFFB-8_AC3 @AC_OFFB-12_AC3 @D152
  Scenario: active contracts stop the attempt, nothing is changed and no e-mail is written
    Given P is an ACTIVE provider whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 2
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "PASSED" without activeCount
    And the Catalogue was called for P
    And participant.status is "ACTIVE"
    And the counts are revokedCredentials 0, failedRevocations 0, disabledAccounts 0 and failedAccounts 0
    And notification is "NOT_APPLICABLE"
    And no status change was sent for P
    And no credential of P was touched
    And no Users and Roles call was made for P
    And no EmailNotification for P is published within 5 seconds
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-8_AC4 @D152
  Scenario: both checks fail and both counts are shown
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 2
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "FAILED" with activeCount 3

  @AC_OFFB-8_AC5
  Scenario: NOT_POSSIBLE next to PASSED stops the attempt
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P has no active contract check
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "PASSED" without activeCount

  @AC_OFFB-8_AC6 @AC_OFFB-11_AC2 @D137
  Scenario: the stopped attempt reads back with the same outcomes
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the answer is 201
    And the Location header is the path of the attempt
    When I read the attempt from the Location header
    Then the answer is 200
    And result is "STOPPED"
    And the attempt read has the same id, participant, result, checks and revokedCredentials
    And every check has activeCount exactly when its outcome is FAILED

  @AC_OFFB-8_AC7
  Scenario: after a stop and the end of the contracts, a new attempt runs every check again and completes
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And the Catalogue reports 2 active resource descriptions for P
    And P has an earlier attempt that ended STOPPED
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    And the Catalogue now reports 0 active resource descriptions for P
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And the Catalogue was called for P
    And the Contract Manager of agent "a" of P was called
    And checks holds one entry for each check
    And the check "ACTIVE_CONTRACTS" has outcome "PASSED" without activeCount

  @AC_OFFB-8_AC8
  Scenario: a consumer only with a failed contract check
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 1 negotiation
    When I off-board P
    Then the answer is 201
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 1
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "NOT_APPLICABLE" without activeCount
    And result is "STOPPED"

  @AC_OFFB-8_AC9
  Scenario Outline: activeCount is present exactly for FAILED checks
    Given P is an ACTIVE provider whose checks pass
    And <setup>
    When I off-board P
    Then the answer is 201
    And every check has activeCount exactly when its outcome is FAILED
    When I read the last attempt of P
    Then every check has activeCount exactly when its outcome is FAILED

    Examples:
      | setup                                                                         |
      | the Catalogue reports 4 active resource descriptions for P                    |
      | the Contract Manager of agent "a" of P has no active contract check           |
      | the Catalogue reports 0 active resource descriptions for P                    |
