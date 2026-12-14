Feature: OFFB-8 A stopped off-boarding reports every check and changes nothing

  Background:
    Given I am "operator1"

  @AC_OFFB-8_AC1 @AC_OFFB-8_AC9 @AC_OFFB-8_AC3 @D152
  Scenario: failed contracts and a passed catalogue check
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And the Catalogue was called for P
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount
    And activeCount is present exactly for the checks with outcome FAILED
    And participant.status is "ACTIVE"
    And revokedCredentials is 0
    And disabledAccounts is 0
    And notification is "NOT_APPLICABLE"

  @AC_OFFB-8_AC2 @AC_OFFB-12_AC3 @D103
  Scenario: a stopped attempt has no effect
    Given P is an ACTIVE provider whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    And the Catalogue reports 1 active resource description for P
    When I off-board P
    Then result is "STOPPED"
    And no status change was sent for P
    And no call that changes anything was sent for P
    And the Identity Provider shows P with status ACTIVE
    And no EmailNotification for P is published within 6 seconds

  @AC_OFFB-8_AC4 @AC_OFFB-8_AC9 @D152
  Scenario: both checks fail and both are reported
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome FAILED with activeCount 3

  @AC_OFFB-8_AC5 @AC_OFFB-8_AC9
  Scenario: one check not possible stops, even when the other passes
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P answers 500
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount
    And activeCount is present exactly for the checks with outcome FAILED

  @AC_OFFB-8_AC6 @AC_OFFB-11_AC2
  Scenario: the stopped attempt can be read with the same outcomes
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    And I note the answer as "A1"
    When I read the Location of the answer
    Then the answer is 200
    And result is "STOPPED"
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the attempt read equals "A1" in every member except notification

  @AC_OFFB-8_AC7
  Scenario: once the contracts have ended every check runs again and the attempt completes
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And the Catalogue reports 2 active resource descriptions for P
    When I off-board P
    Then result is "STOPPED"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    And the Catalogue now reports 0 active resource descriptions for P
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And the Contract Manager of agent "a" of P was called
    And the Catalogue was called for P

  @AC_OFFB-8_AC8
  Scenario: a consumer with a failed contract check shows the other check as not applicable
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE and no activeCount
