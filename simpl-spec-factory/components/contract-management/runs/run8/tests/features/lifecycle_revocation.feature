Feature: Revocation request and answer (SIMPL-31053, 31076)

  @AC_SIMPL-31053_AC1 @D7 @D21
  Scenario Outline: An active usage contract offers the revocation request
    Given an active usage contract on the <side> side
    Then the available actions for cm-writer are <actions>

    Examples:
      | side     | actions                                |
      | Provider | REQUEST_REVOCATION, SUSPEND, TERMINATE |
      | Consumer | REQUEST_REVOCATION                     |

  @AC_SIMPL-31053_AC2 @D7 @D21 @negative
  Scenario Outline: A usage contract that is not active cannot get a revocation request
    Given a usage contract on the <side> side in lifecycle state <state>
    Then the available actions for cm-writer are <actions>
    When the user performs REQUEST_REVOCATION
    Then the answer is a 409 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | side     | state                  | actions                                        |
      | Provider | SUSPENDED              | REACTIVATE, TERMINATE                          |
      | Consumer | SUSPENDED              | REQUEST_REACTIVATION                           |
      | Provider | REVOCATION_REQUESTED   | TERMINATE                                      |
      | Consumer | REVOCATION_REQUESTED   | none                                           |
      | Provider | REVOKED                | none                                           |
      | Consumer | TERMINATED             | none                                           |

  @AC_SIMPL-31053_AC3 @D7 @D22 @D44 @D65 @SEC-X01 @E9
  Scenario Outline: A revocation request is sent to the counter-party and recorded
    Given an active usage contract on the <side> side
    When the user performs REQUEST_REVOCATION
    Then the answer is the usage contract with lifecycle status ACTIVE and process status REVOCATION_REQUESTED
    And the counter-party received the action REQUEST_REVOCATION
    And the call to the counter-party used its own key and no inbound key
    And the last request is REQUEST_REVOCATION by SELF with its reason

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC4 @D22 @D31 @negative
  Scenario Outline: A revocation request without a reason changes nothing
    Given an active usage contract on the <side> side
    When the user performs REQUEST_REVOCATION without a reason
    Then the answer is a 400 problem
    And the counter-party received nothing new
    And the problem names the field reason
    And the usage contract is unchanged

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC5 @D7 @D22
  Scenario Outline: The counter-party sees Pending revocation
    Given an active usage contract on the <side> side
    When the counter-party sends REQUEST_REVOCATION
    Then the answer is the usage contract with lifecycle status ACTIVE and process status REVOCATION_PENDING
    And the overview row shows lifecycle status ACTIVE and process status REVOCATION_PENDING
    And the last request is REQUEST_REVOCATION by COUNTERPARTY with its reason

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC6 @D22 @D33 @D27 @serial @negative
  Scenario Outline: A counter-party that does not confirm means nothing changes
    Given an active usage contract on the Consumer side
    And the counterparty stub is in mode <mode>
    When the user performs REQUEST_REVOCATION
    Then the answer is a 500 problem
    And the usage contract is unchanged

    Examples:
      | mode        |
      | FAIL_500    |
      | UNAVAILABLE |
      | TIMEOUT     |

  @AC_SIMPL-31053_AC7 @D26 @negative
  Scenario Outline: Without CONTRACT_WRITE no revocation can be requested
    Given an active usage contract on the Provider side
    When the <user> performs REQUEST_REVOCATION
    Then the answer is a 403 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |

  @AC_SIMPL-31076_AC1 @D7 @D21
  Scenario Outline: A pending revocation offers the two answers
    Given a usage contract on the <side> side in lifecycle state REVOCATION_PENDING
    Then the available actions for cm-writer are <actions>

    Examples:
      | side     | actions                                         |
      | Provider | ACCEPT_REVOCATION, REJECT_REVOCATION, TERMINATE |
      | Consumer | ACCEPT_REVOCATION, REJECT_REVOCATION            |

  @AC_SIMPL-31076_AC2 @D7 @D22
  Scenario Outline: Accepting a revocation request revokes the usage contract
    Given a usage contract on the <side> side in lifecycle state REVOCATION_PENDING
    Then the last request is REQUEST_REVOCATION by COUNTERPARTY with its reason
    When the user performs ACCEPT_REVOCATION
    Then the answer is the usage contract with lifecycle status REVOKED and process status NONE
    And the counter-party received the action ACCEPT_REVOCATION
    And the agreement data of the connector shows lifecycle status REVOKED
    And the available actions for cm-writer are none

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31076_AC3 @D7 @D22
  Scenario Outline: Rejecting a revocation request with a reason keeps the usage contract active
    Given a usage contract on the <side> side in lifecycle state REVOCATION_PENDING
    When the user performs REJECT_REVOCATION
    Then the answer is the usage contract with lifecycle status ACTIVE and process status NONE
    And the counter-party received the action REJECT_REVOCATION

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31076_AC4 @AC_SIMPL-31076_AC5 @D7 @D22
  Scenario Outline: The requester sees the answer
    Given a usage contract on the <side> side in lifecycle state REVOCATION_REQUESTED
    When the counter-party sends <answer>
    Then the overview row shows lifecycle status <life> and process status NONE

    Examples:
      | side     | answer            | life    |
      | Provider | ACCEPT_REVOCATION | REVOKED |
      | Consumer | ACCEPT_REVOCATION | REVOKED |
      | Provider | REJECT_REVOCATION | ACTIVE  |
      | Consumer | REJECT_REVOCATION | ACTIVE  |

  @AC_SIMPL-31076_AC6 @D22 @negative
  Scenario: Rejecting without a reason changes nothing
    Given a usage contract on the Consumer side in lifecycle state REVOCATION_PENDING
    When the user performs REJECT_REVOCATION without a reason
    Then the answer is a 400 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

  @AC_SIMPL-31076_AC7 @D7 @negative
  Scenario Outline: Without a pending revocation there is nothing to answer
    Given a usage contract on the Provider side in lifecycle state <state>
    When the user performs ACCEPT_REVOCATION
    Then the answer is a 409 problem
    And the counter-party received nothing new
    When the user performs REJECT_REVOCATION
    Then the answer is a 409 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | state                |
      | ACTIVE               |
      | REVOCATION_REQUESTED |
      | SUSPENDED            |
      | REVOKED              |

  @AC_SIMPL-31076_AC8 @D22 @D33 @serial @negative
  Scenario Outline: A technical failure of the answer changes nothing
    Given a usage contract on the Consumer side in lifecycle state REVOCATION_PENDING
    And the counterparty stub is in mode FAIL_500
    When the user performs <answer>
    Then the answer is a 500 problem
    And the usage contract is unchanged

    Examples:
      | answer            |
      | ACCEPT_REVOCATION |
      | REJECT_REVOCATION |

  @AC_SIMPL-31076_AC9 @D26 @negative
  Scenario Outline: Without CONTRACT_WRITE a revocation cannot be answered
    Given a usage contract on the Consumer side in lifecycle state REVOCATION_PENDING
    When the <user> performs ACCEPT_REVOCATION
    Then the answer is a 403 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |
