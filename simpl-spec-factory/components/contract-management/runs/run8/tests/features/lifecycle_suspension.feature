Feature: Suspension, reactivation request and reactivation (SIMPL-31115, 31116, 31117)

  @AC_SIMPL-31115_AC1 @D7 @D21
  Scenario: An active Provider-side usage contract offers suspension
    Given an active usage contract on the Provider side
    Then the available actions for cm-writer are REQUEST_REVOCATION, SUSPEND, TERMINATE

  @AC_SIMPL-31115_AC2 @D7 @D22 @D45
  Scenario: The Provider suspends with a reason
    Given an active usage contract on the Provider side
    When the user performs SUSPEND
    Then the answer is the usage contract with lifecycle status SUSPENDED and process status NONE
    And the counter-party received the action SUSPEND
    And the agreement data of the connector shows lifecycle status SUSPENDED

  @AC_SIMPL-31115_AC3 @D7 @D22 @D1
  Scenario: The Consumer sees the suspension and cannot consume
    Given an active usage contract on the Consumer side
    When the counter-party sends SUSPEND
    Then the overview row shows lifecycle status SUSPENDED and process status NONE
    And the available actions for cm-writer are REQUEST_REACTIVATION
    And the agreement data of the connector shows lifecycle status SUSPENDED

  @AC_SIMPL-31115_AC4 @D22 @negative
  Scenario: Suspension without a reason changes nothing
    Given an active usage contract on the Provider side
    When the user performs SUSPEND without a reason
    Then the answer is a 400 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

  @AC_SIMPL-31115_AC5 @D7 @negative
  Scenario Outline: Suspension is refused outside Active without process status, and for a Consumer
    Given a usage contract on the <side> side in lifecycle state <state>
    When the user performs SUSPEND
    Then the answer is a 409 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | side     | state              |
      | Provider | SUSPENDED          |
      | Provider | REVOCATION_PENDING |
      | Provider | REVOKED            |
      | Provider | TERMINATED         |
      | Consumer | ACTIVE             |

  @AC_SIMPL-31115_AC6 @D22 @D33 @serial @negative
  Scenario: A technical failure of the suspension changes nothing
    Given an active usage contract on the Provider side
    And the counterparty stub is in mode FAIL_500
    When the user performs SUSPEND
    Then the answer is a 500 problem
    And the usage contract is unchanged

  @AC_SIMPL-31115_AC7 @D26 @negative
  Scenario Outline: Without CONTRACT_WRITE there is no suspension
    Given an active usage contract on the Provider side
    When the <user> performs SUSPEND
    Then the answer is a 403 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |

  @AC_SIMPL-31116_AC1 @D7 @D21
  Scenario: A suspended Consumer-side usage contract offers the reactivation request
    Given a usage contract on the Consumer side in lifecycle state SUSPENDED
    Then the available actions for cm-writer are REQUEST_REACTIVATION

  @AC_SIMPL-31116_AC2 @D7 @D22
  Scenario: The Consumer requests the reactivation
    Given a usage contract on the Consumer side in lifecycle state SUSPENDED
    When the user performs REQUEST_REACTIVATION
    Then the answer is the usage contract with lifecycle status SUSPENDED and process status REACTIVATION_REQUESTED
    And the counter-party received the action REQUEST_REACTIVATION

  @AC_SIMPL-31116_AC3 @D7 @D22
  Scenario: The Provider sees Pending reactivation
    Given a usage contract on the Provider side in lifecycle state SUSPENDED
    When the counter-party sends REQUEST_REACTIVATION
    Then the overview row shows lifecycle status SUSPENDED and process status REACTIVATION_PENDING
    And the available actions for cm-writer are REACTIVATE, TERMINATE

  @AC_SIMPL-31116_AC4 @D22 @negative
  Scenario: A reactivation request without a reason changes nothing
    Given a usage contract on the Consumer side in lifecycle state SUSPENDED
    When the user performs REQUEST_REACTIVATION without a reason
    Then the answer is a 400 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

  @AC_SIMPL-31116_AC5 @D7 @negative
  Scenario Outline: A reactivation request is refused when not suspended, open already, or from a Provider
    Given a usage contract on the <side> side in lifecycle state <state>
    When the user performs REQUEST_REACTIVATION
    Then the answer is a 409 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | side     | state                  |
      | Consumer | ACTIVE                 |
      | Consumer | TERMINATED             |
      | Consumer | REACTIVATION_REQUESTED |
      | Provider | SUSPENDED              |

  @AC_SIMPL-31116_AC6 @D22 @D33 @serial @negative
  Scenario: A technical failure of the reactivation request changes nothing
    Given a usage contract on the Consumer side in lifecycle state SUSPENDED
    And the counterparty stub is in mode FAIL_500
    When the user performs REQUEST_REACTIVATION
    Then the answer is a 500 problem
    And the usage contract is unchanged

  @AC_SIMPL-31116_AC7 @D26 @negative
  Scenario Outline: Without CONTRACT_WRITE there is no reactivation request
    Given a usage contract on the Consumer side in lifecycle state SUSPENDED
    When the <user> performs REQUEST_REACTIVATION
    Then the answer is a 403 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |

  @AC_SIMPL-31117_AC1 @D7 @D21
  Scenario Outline: A suspended Provider-side usage contract offers reactivation
    Given a usage contract on the Provider side in lifecycle state <state>
    Then the available actions for cm-writer are REACTIVATE, TERMINATE

    Examples:
      | state                |
      | SUSPENDED            |
      | REACTIVATION_PENDING |

  @AC_SIMPL-31117_AC2 @D7 @D22
  Scenario Outline: The Provider reactivates without a reason
    Given a usage contract on the Provider side in lifecycle state <state>
    When the user performs REACTIVATE
    Then the answer is the usage contract with lifecycle status ACTIVE and process status NONE
    And the counter-party received the action REACTIVATE

    Examples:
      | state                |
      | SUSPENDED            |
      | REACTIVATION_PENDING |

  @AC_SIMPL-31117_AC3 @D7 @D22
  Scenario Outline: The Consumer sees the reactivation
    Given a usage contract on the Consumer side in lifecycle state <state>
    When the counter-party sends REACTIVATE
    Then the overview row shows lifecycle status ACTIVE and process status NONE

    Examples:
      | state                  |
      | SUSPENDED              |
      | REACTIVATION_REQUESTED |

  @AC_SIMPL-31117_AC4 @D7 @negative
  Scenario Outline: Reactivation is refused when not suspended, or from a Consumer
    Given a usage contract on the <side> side in lifecycle state <state>
    When the user performs REACTIVATE
    Then the answer is a 409 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | side     | state      |
      | Provider | ACTIVE     |
      | Provider | TERMINATED |
      | Provider | REVOKED    |
      | Consumer | SUSPENDED  |

  @AC_SIMPL-31117_AC5 @D22 @D33 @serial @negative
  Scenario: A technical failure of the reactivation changes nothing
    Given a usage contract on the Provider side in lifecycle state SUSPENDED
    And the counterparty stub is in mode FAIL_500
    When the user performs REACTIVATE
    Then the answer is a 500 problem
    And the usage contract is unchanged

  @AC_SIMPL-31117_AC6 @D26 @negative
  Scenario Outline: Without CONTRACT_WRITE there is no reactivation
    Given a usage contract on the Provider side in lifecycle state SUSPENDED
    When the <user> performs REACTIVATE
    Then the answer is a 403 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |
