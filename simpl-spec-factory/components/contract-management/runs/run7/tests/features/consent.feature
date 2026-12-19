Feature: Contract consent assertion on the details of a usage contract

  @AC_SIMPL-31047_AC1 @AC_SIMPL-31047_AC2 @D23
  Scenario: The status is shown and the user gets the address of the consent manager
    Given a Provider usage contract that is "active"
    And a contract consent assertion with status "ACTIVE" for this usage contract
    Then the details show the consent assertion with status "ACTIVE"
    And the writer is offered "UPDATE_CONSENT"
    And the available actions for the reader are "none"

  @AC_SIMPL-31047_AC3 @D23
  Scenario: A change in the consent manager shows on the next read
    Given a Provider usage contract that is "active"
    And a contract consent assertion with status "ACTIVE" for this usage contract
    Then the details show the consent assertion with status "ACTIVE"
    When the contract consent assertion is changed to "WITHDRAWN" in Consent Management
    Then the details show the consent assertion with status "WITHDRAWN"

  @AC_SIMPL-31047_AC4 @D23 @negative
  Scenario: Without a consent assertion there is nothing to update
    Given a Provider usage contract that is "active"
    Then the details show no consent assertion

  @D23 @D32 @serial @negative
  Scenario: The details are served when Consent Management is down
    Given a Provider usage contract that is "active"
    And a contract consent assertion with status "ACTIVE" for this usage contract
    And the neighbour "consent" is in mode "UNAVAILABLE"
    Then the details show no consent assertion

  @D23 @D21 @negative
  Scenario: A Consumer-side usage contract shows no consent assertion
    Given a Consumer usage contract that is "active"
    And a contract consent assertion with status "ACTIVE" for this usage contract
    Then the details show no consent assertion
