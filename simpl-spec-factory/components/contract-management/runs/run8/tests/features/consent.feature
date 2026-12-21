Feature: Contract consent assertion status (SIMPL-31047)

  @AC_SIMPL-31047_AC1 @AC_SIMPL-31047_AC2 @D23 @D21
  Scenario: A linked consent assertion is shown with its update action
    Given an active usage contract on the Provider side
    And a contract consent assertion with status ACTIVE is linked to the usage contract
    Then the details show the consent assertion with status ACTIVE and its manage URL
    And the available actions for cm-writer are REQUEST_REVOCATION, SUSPEND, TERMINATE, UPDATE_CONSENT
    And the available actions for cm-reader are none
    And the overview row has no consent assertion

  @AC_SIMPL-31047_AC3 @D23
  Scenario: A change in the consent manager shows on the next read
    Given an active usage contract on the Provider side
    And a contract consent assertion with status ACTIVE is linked to the usage contract
    Then the details show the consent assertion with status ACTIVE and its manage URL
    When the consent assertion is changed to WITHDRAWN in the consent manager
    Then the details show the consent assertion with status WITHDRAWN and its manage URL

  @AC_SIMPL-31047_AC4 @D23
  Scenario: Without a consent assertion there is no update action
    Given an active usage contract on the Provider side
    Then the usage contract has no consentAssertion
    And the available actions for cm-writer are REQUEST_REVOCATION, SUSPEND, TERMINATE

  @D23 @D32 @serial
  Scenario: Consent Management down only degrades the details
    Given an active usage contract on the Provider side
    And a contract consent assertion with status ACTIVE is linked to the usage contract
    And the consent stub is in mode UNAVAILABLE
    Then the usage contract has no consentAssertion
    And the available actions for cm-writer are REQUEST_REVOCATION, SUSPEND, TERMINATE

  @D23 @D21
  Scenario: A Consumer-side usage contract shows no consent assertion
    Given an active usage contract on the Consumer side
    And a contract consent assertion with status ACTIVE is linked to the usage contract
    Then the usage contract has no consentAssertion
    And the available actions for cm-writer are REQUEST_REVOCATION
