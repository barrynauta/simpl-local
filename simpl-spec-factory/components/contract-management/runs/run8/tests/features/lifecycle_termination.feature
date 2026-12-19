Feature: Termination by the Provider (SIMPL-31118) and the counter-party channel

  @AC_SIMPL-31118_AC1 @AC_SIMPL-31118_AC2 @D7 @D22
  Scenario Outline: The Provider terminates and open requests are closed
    Given a usage contract on the Provider side in lifecycle state <state>
    When the user performs TERMINATE
    Then the answer is the usage contract with lifecycle status TERMINATED and process status NONE
    And the counter-party received the action TERMINATE
    And the usage contract reads establishmentStatus FINALIZED
    And the agreement data of the connector shows lifecycle status TERMINATED
    And the available actions for cm-writer are none

    Examples:
      | state                |
      | ACTIVE               |
      | SUSPENDED            |
      | REVOCATION_REQUESTED |
      | REVOCATION_PENDING   |
      | REACTIVATION_PENDING |

  @AC_SIMPL-31118_AC3 @D7 @D22
  Scenario: The Consumer sees the termination and cannot consume
    Given an active usage contract on the Consumer side
    When the counter-party sends TERMINATE
    Then the overview row shows lifecycle status TERMINATED and process status NONE
    And the available actions for cm-writer are none
    And the agreement data of the connector shows lifecycle status TERMINATED

  @AC_SIMPL-31118_AC4 @D22 @negative
  Scenario: Termination without a reason changes nothing
    Given an active usage contract on the Provider side
    When the user performs TERMINATE without a reason
    Then the answer is a 400 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

  @AC_SIMPL-31118_AC5 @D7 @negative
  Scenario Outline: Revoked or terminated usage contracts, and Consumers, cannot terminate
    Given a usage contract on the <side> side in lifecycle state <state>
    When the user performs TERMINATE
    Then the answer is a 409 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | side     | state      |
      | Provider | REVOKED    |
      | Provider | TERMINATED |
      | Consumer | ACTIVE     |

  @AC_SIMPL-31118_AC5 @D7 @negative
  Scenario: A pending usage contract cannot be terminated
    Given a Provider-side usage contract in establishment status CREATED
    When the user performs TERMINATE
    Then the answer is a 409 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

  @AC_SIMPL-31118_AC6 @D22 @D33 @serial @negative
  Scenario: A technical failure of the termination changes nothing
    Given an active usage contract on the Provider side
    And the counterparty stub is in mode FAIL_500
    When the user performs TERMINATE
    Then the answer is a 500 problem
    And the usage contract is unchanged

  @AC_SIMPL-31118_AC7 @D26 @negative
  Scenario Outline: Without CONTRACT_WRITE there is no termination
    Given an active usage contract on the Provider side
    When the <user> performs TERMINATE
    Then the answer is a 403 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |

  @D31 @negative @NFR-04 @Q3
  Scenario Outline: Reasons outside the limits are refused
    Given an active usage contract on the Provider side
    When the user performs SUSPEND with the reason <kind>
    Then the answer is a 400 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | kind                |
      | <blank>             |
      | <empty>             |
      | <1001 chars>        |
      | <control character> |

  @D30 @D31
  Scenario Outline: A reason is plain text and stored as given
    Given an active usage contract on the Provider side
    When the user performs SUSPEND with the reason <kind>
    Then the response status is 200
    And the reason is read back unchanged

    Examples:
      | kind         |
      | <1000 chars> |
      | <two lines>  |
      | <markup>     |

  @D36 @D22 @negative @OWA-API3
  Scenario Outline: Unknown fields and values of an action are refused
    Given an active usage contract on the Provider side
    When the user sends an action with <field> set to <value>
    Then the answer is a 400 problem
    And the counter-party received nothing new
    And the usage contract is unchanged

    Examples:
      | field    | value          |
      | surprise | x              |
      | action   | DELETE         |

  @D22 @D27 @negative
  Scenario: An action on an unknown usage contract gives 404
    When the user performs an action on an unknown usage contract
    Then the answer is a 404 problem

  @D43 @D22 @serial
  Scenario: A repeated action converges with the same messageId
    Given an active usage contract on the Provider side
    And the counterparty stub is in mode FAIL_500
    When the user performs SUSPEND
    Then the answer is a 500 problem
    When the counterparty stub recovers
    And the user performs SUSPEND
    Then the answer is the usage contract with lifecycle status SUSPENDED and process status NONE
    And both attempts carried the same version 5 messageId

  @D22 @MSV-04
  Scenario: A repeated inbound message changes nothing
    Given an active usage contract on the Consumer side
    When the counter-party sends SUSPEND
    Then the response status is 200
    When the counter-party sends the same message again
    Then the answer is the usage contract with lifecycle status SUSPENDED and process status NONE
    And the usage contract is unchanged

  @D22 @D7 @negative
  Scenario Outline: An inbound message that the state does not allow gives 409
    Given a usage contract on the <side> side in lifecycle state <state>
    When the counter-party sends <action>
    Then the answer is a 409 problem
    And the usage contract is unchanged

    Examples:
      | side     | state                | action             |
      | Consumer | SUSPENDED            | SUSPEND            |
      | Consumer | ACTIVE               | REACTIVATE         |
      | Provider | ACTIVE               | ACCEPT_REVOCATION  |
      | Provider | REVOCATION_REQUESTED | REQUEST_REVOCATION |

  @D44 @negative @OWA-API1
  Scenario: A sender that is not the counter-party is refused
    Given an active usage contract on the Consumer side
    When a participant that is not the counter-party sends SUSPEND
    Then the answer is a 403 problem
    And the usage contract is unchanged

  @D44 @D7 @negative
  Scenario Outline: A sender whose role may not take the action is refused
    Given a usage contract on the <side> side in lifecycle state <state>
    When the counter-party sends <action>
    Then the answer is a 403 problem
    And the usage contract is unchanged

    Examples:
      | side     | state     | action               |
      | Provider | ACTIVE    | SUSPEND              |
      | Provider | ACTIVE    | TERMINATE            |
      | Provider | SUSPENDED | REACTIVATE           |
      | Consumer | SUSPENDED | REQUEST_REACTIVATION |

  @D44 @D22 @negative
  Scenario Outline: A message with a missing field is refused
    Given an active usage contract on the Consumer side
    When a lifecycle message arrives without <field>
    Then the answer is a 400 problem
    And the usage contract is unchanged

    Examples:
      | field     |
      | senderId  |
      | messageId |
      | action    |

  @D22 @negative
  Scenario: A message for an unknown negotiation gives 404
    When a lifecycle message arrives for an unknown negotiation
    Then the answer is a 404 problem

  @D43 @D22
  Scenario: The same action on a newer record version has a new messageId
    Given an active usage contract on the Provider side
    When the user performs SUSPEND
    Then the response status is 200
    When the user performs REACTIVATE
    Then the response status is 200
    When the user performs SUSPEND
    Then the response status is 200
    And the two SUSPEND messages carry different version 5 messageIds

  @D30 @D31 @D22 @negative
  Scenario Outline: A reason from the counter-party is limited like a user's reason
    Given an active usage contract on the Consumer side
    When the counter-party sends SUSPEND with the reason <kind>
    Then the answer is a 400 problem
    And the usage contract is unchanged

    Examples:
      | kind                |
      | <1001 chars>        |
      | <control character> |

  @AC_SIMPL-31118_AC3 @D7 @D22
  Scenario Outline: A termination from the Provider closes the Consumer's open request
    Given a usage contract on the Consumer side in lifecycle state <state>
    When the counter-party sends TERMINATE
    Then the answer is the usage contract with lifecycle status TERMINATED and process status NONE

    Examples:
      | state                  |
      | REVOCATION_REQUESTED   |
      | REACTIVATION_REQUESTED |

  @D55 @D22
  Scenario: A lifecycle message with another offset is accepted
    Given an active usage contract on the Consumer side
    When the counter-party sends SUSPEND dated with a +02:00 offset
    Then the answer is the usage contract with lifecycle status SUSPENDED and process status NONE
