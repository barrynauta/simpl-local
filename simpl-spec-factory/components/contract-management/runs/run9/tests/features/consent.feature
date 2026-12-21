Feature: Contract consent assertion (SIMPL-31047)

  @AC_SIMPL-31047_AC1 @AC_SIMPL-31047_AC2 @D23 @D21 @E6
  Scenario: The details show the assertion and offer the update
    Given a Provider-side usage contract "active"
    And a contract consent assertion "ACTIVE" is linked to the usage contract
    Then the details show the consent assertion with status "ACTIVE" and its manage URL
    And writer sees the available actions include "UPDATE_CONSENT"
    And reader sees no available actions

  @AC_SIMPL-31047_AC3 @D23
  Scenario: A change in the consent manager shows on the next read
    Given a Provider-side usage contract "active"
    And a contract consent assertion "ACTIVE" is linked to the usage contract
    Then the details show the consent assertion with status "ACTIVE" and its manage URL
    When the contract consent assertion changes to "WITHDRAWN"
    Then the details show the consent assertion with status "WITHDRAWN" and its manage URL

  @AC_SIMPL-31047_AC4 @D23 @negative
  Scenario: No assertion, no update action
    Given a Provider-side usage contract "active"
    Then the usage contract has no consentAssertion
    And writer sees the available actions do not include "UPDATE_CONSENT"

  @D23 @D21 @negative
  Scenario: The Consumer side never shows the consent assertion
    Given a Consumer-side usage contract "active"
    And a contract consent assertion "ACTIVE" is linked to the usage contract
    Then the usage contract has no consentAssertion
    And writer sees the available actions do not include "UPDATE_CONSENT"

  @AC_SIMPL-31047_AC1 @D23 @D32 @serial @negative
  Scenario: Consent Management is down
    Given a Provider-side usage contract "active"
    And a contract consent assertion "ACTIVE" is linked to the usage contract
    And the consent stub answers in mode UNAVAILABLE
    Then the usage contract has no consentAssertion
    And writer sees the available actions do not include "UPDATE_CONSENT"
