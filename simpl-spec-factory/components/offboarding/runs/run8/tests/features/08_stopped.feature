Feature: OFFB-8 Every failed check is reported and nothing changes

  Background:
    Given I am "operator1"

  @AC_OFFB-8_AC1 @AC_OFFB-8_AC3 @D152 @OFFB-8
  Scenario: the Catalogue is asked although the contract check fails
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 2
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED" without activeCount
    And the Catalogue was asked for P by its participant id
    And participant.status is "ACTIVE"
    And revokedCredentials is 0
    And disabledAccounts is 0
    And notification is "NOT_APPLICABLE"

  @AC_OFFB-8_AC2 @D103 @OFFB-8
  Scenario: a stopped attempt has no effect anywhere
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    And no write call was made for P
    And no EmailNotification for P is published within 5 seconds

  @AC_OFFB-8_AC4 @OFFB-8
  Scenario: both checks fail and both counts are shown
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 0 negotiations
    And the Catalogue reports 3 active resource descriptions for P
    When I off-board P
    Then result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 2
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "FAILED" with activeCount 3

  @AC_OFFB-8_AC5 @AC_OFFB-8_AC9 @negative @OFFB-8
  Scenario: one check NOT_POSSIBLE, the other PASSED: STOPPED
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P answers 500
    When I off-board P
    Then the answer is 201
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED" without activeCount

  @AC_OFFB-8_AC6 @OFFB-8
  Scenario: a stopped attempt can be read at its Location
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then a GET on the Location answers 200 with the same id, participant, result, checks and revokedCredentials

  @AC_OFFB-8_AC7 @OFFB-8
  Scenario: after the participant cleaned up, every check runs again and it completes
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And the Catalogue reports 1 active resource descriptions for P
    When I off-board P
    Then result is "STOPPED"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    And the Catalogue reports 0 active resource descriptions for P
    When I look only at the calls from now on
    And I off-board P
    Then result is "COMPLETED"
    And the Contract Manager of agent "a" of P was called 1 times
    And the Catalogue was asked for P by its participant id

  @AC_OFFB-8_AC8 @AC_OFFB-8_AC9 @OFFB-8
  Scenario: a consumer with a failed contract check
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE" without activeCount
