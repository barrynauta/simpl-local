Feature: Lifecycle actions (SIMPL-31053, 31076, 31115, 31116, 31117, 31118)

  # ---------------------------------------------------------------- revocation request
  @AC_SIMPL-31053_AC1 @D7 @D21
  Scenario Outline: An active usage contract offers the revocation request
    Given a <side>-side usage contract "active"
    Then writer sees the available actions include "REQUEST_REVOCATION"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC2 @D7 @D21 @negative
  Scenario Outline: A usage contract that is not Active and Empty does not offer the revocation request
    Given a <side>-side usage contract "<state>"
    Then writer sees the available actions do not include "REQUEST_REVOCATION"
    When writer performs REQUEST_REVOCATION with reason "valid"
    Then the response is the problem 409
    And the counter-party received no new message

    Examples:
      | side     | state                  |
      | Provider | suspended              |
      | Consumer | created                |
      | Consumer | terminated             |
      | Provider | revocation requested   |
      | Consumer | pending revocation     |

  @AC_SIMPL-31053_AC3 @D7 @D22 @D43 @D44 @D65 @SEC-X01
  Scenario Outline: Requesting a revocation
    Given a <side>-side usage contract "active"
    When writer performs REQUEST_REVOCATION with reason "valid"
    Then the response status is 200
    And the response field "lifecycleStatus" is "ACTIVE"
    And the response field "processStatus" is "REVOCATION_REQUESTED"
    And the counter-party received the action "REQUEST_REVOCATION"
    And the counter-party call used its own API key and no inbound key
    And the usage contract keeps the last request "REQUEST_REVOCATION" by "SELF"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC4 @D22 @D31 @D30 @negative
  Scenario Outline: A missing or invalid reason changes nothing
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    When writer performs REQUEST_REVOCATION with reason "<reason>"
    Then the response is the problem 400
    And the usage contract is unchanged
    And the counter-party received nothing for this negotiation

    Examples:
      | reason              |
      | none                |
      | blank               |
      | 1001 characters     |
      | a control character |

  @AC_SIMPL-31053_AC3 @D31 @D30 @Q3
  Scenario Outline: A reason at the limit is accepted and returned as given
    Given a Provider-side usage contract "active"
    When writer performs REQUEST_REVOCATION with reason "<reason>"
    Then the response status is 200
    And the last request reason is returned as given

    Examples:
      | reason          |
      | 1000 characters |
      | two lines       |
      | markup          |

  @AC_SIMPL-31053_AC5 @D7 @D22 @D44
  Scenario Outline: The counter-party sees the revocation request
    Given a <side>-side usage contract "pending revocation"
    Then the overview shows the usage contract with lifecycle "ACTIVE" and process "REVOCATION_PENDING"
    And the usage contract keeps the last request "REQUEST_REVOCATION" by "COUNTERPARTY"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC6 @D22 @D33 @D43 @D62 @serial @negative
  Scenario: A technical failure changes nothing and a repeat converges
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    And the counterparty stub answers in mode FAIL_500
    When writer performs REQUEST_REVOCATION with reason "valid"
    Then the response is the problem 500
    And the usage contract is unchanged
    When the counterparty stub works again
    And writer performs REQUEST_REVOCATION with reason "valid"
    Then the response status is 200
    And the counter-party received the same messageId twice with version 5

  @D43 @D22
  Scenario: The same action on a later record version has a new messageId
    Given a Provider-side usage contract "active"
    When writer performs SUSPEND with reason "valid"
    Then the response status is 200
    When writer performs REACTIVATE with reason "none"
    Then the response status is 200
    When writer performs SUSPEND with reason "valid"
    Then the response status is 200
    And the counter-party received two SUSPEND messages with different messageIds

  @AC_SIMPL-31053_AC7 @D26 @negative
  Scenario Outline: Without CONTRACT_WRITE no action is possible
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    When <user> performs REQUEST_REVOCATION with reason "valid"
    Then the response is the problem <status>
    And the usage contract is unchanged
    And the counter-party received nothing for this negotiation

    Examples:
      | user   | status |
      | reader | 403    |
      | norole | 403    |

  @AC_SIMPL-31053_AC7 @D26 @D21 @negative
  Scenario: A reader sees no actions
    Given a Provider-side usage contract "active"
    Then reader sees no available actions

  # ---------------------------------------------------------------- response to a revocation request
  @AC_SIMPL-31076_AC1 @D7 @D21
  Scenario Outline: A pending revocation offers the response
    Given a <side>-side usage contract "pending revocation"
    Then writer sees the available actions include "ACCEPT_REVOCATION"
    And writer sees the available actions include "REJECT_REVOCATION"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31076_AC2 @D7 @D22
  Scenario Outline: Accepting a revocation request
    Given a <side>-side usage contract "pending revocation"
    Then the usage contract keeps the last request "REQUEST_REVOCATION" by "COUNTERPARTY"
    When writer performs ACCEPT_REVOCATION with reason "none"
    Then the response status is 200
    And the usage contract shows lifecycle "REVOKED" and process "NONE"
    And the counter-party received the action "ACCEPT_REVOCATION"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31076_AC3 @D7 @D22
  Scenario Outline: Rejecting a revocation request
    Given a <side>-side usage contract "pending revocation"
    When writer performs REJECT_REVOCATION with reason "valid"
    Then the response status is 200
    And the usage contract shows lifecycle "ACTIVE" and process "NONE"
    And the counter-party received the action "REJECT_REVOCATION"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31076_AC4 @AC_SIMPL-31076_AC5 @D7 @D22 @D44
  Scenario Outline: The requester sees the response
    Given a <side>-side usage contract "revocation requested"
    When the counter-party sends <action>
    Then the response status is 200
    And the overview shows the usage contract with lifecycle "<lifecycle>" and process "NONE"

    @AC_SIMPL-31076_AC4
    Examples:
      | side     | action            | lifecycle |
      | Provider | ACCEPT_REVOCATION | REVOKED   |
      | Consumer | ACCEPT_REVOCATION | REVOKED   |

    @AC_SIMPL-31076_AC5
    Examples:
      | side     | action            | lifecycle |
      | Provider | REJECT_REVOCATION | ACTIVE    |
      | Consumer | REJECT_REVOCATION | ACTIVE    |

  @AC_SIMPL-31076_AC6 @D22 @negative
  Scenario: A rejection without a reason
    Given a Provider-side usage contract "pending revocation"
    And I keep the usage contract as it is now
    When writer performs REJECT_REVOCATION with reason "none"
    Then the response is the problem 400
    And the usage contract is unchanged
    And the counter-party received nothing for this negotiation

  @AC_SIMPL-31076_AC7 @D7 @negative
  Scenario Outline: No response outside Pending revocation
    Given a Provider-side usage contract "<state>"
    Then writer sees the available actions do not include "ACCEPT_REVOCATION"
    And writer sees the available actions do not include "REJECT_REVOCATION"
    When writer performs ACCEPT_REVOCATION with reason "none"
    Then the response is the problem 409

    Examples:
      | state                |
      | active               |
      | revocation requested |
      | suspended            |
      | revoked              |

  @AC_SIMPL-31076_AC8 @D22 @D33 @serial @negative
  Scenario Outline: A response that fails technically changes nothing
    Given a Provider-side usage contract "pending revocation"
    And I keep the usage contract as it is now
    And the counterparty stub answers in mode FAIL_500
    When writer performs <action> with reason "valid"
    Then the response is the problem 500
    And the usage contract is unchanged

    Examples:
      | action            |
      | ACCEPT_REVOCATION |
      | REJECT_REVOCATION |

  @AC_SIMPL-31076_AC9 @D26 @negative
  Scenario Outline: Without the role no response
    Given a Provider-side usage contract "pending revocation"
    And I keep the usage contract as it is now
    When <user> performs ACCEPT_REVOCATION with reason "none"
    Then the response is the problem 403
    And the usage contract is unchanged

    Examples:
      | user   |
      | norole |
      | reader |

  # ---------------------------------------------------------------- suspension
  @AC_SIMPL-31115_AC1 @D7 @D21
  Scenario: An active Provider-side usage contract offers suspension
    Given a Provider-side usage contract "active"
    Then writer sees exactly the available actions "REQUEST_REVOCATION, SUSPEND, TERMINATE"

  @AC_SIMPL-31115_AC2 @D7 @D22
  Scenario: Suspending
    Given a Provider-side usage contract "active"
    When writer performs SUSPEND with reason "valid"
    Then the response status is 200
    And the usage contract shows lifecycle "SUSPENDED" and process "NONE"
    And the counter-party received the action "SUSPEND"

  @AC_SIMPL-31115_AC3 @D7 @D22 @D44 @D1
  Scenario: The Consumer sees the suspension
    Given a Consumer-side usage contract "suspended"
    Then the overview shows the usage contract with lifecycle "SUSPENDED" and process "NONE"
    When connector calls "get agreement"
    Then the response field "lifecycleStatus" is "SUSPENDED"

  @AC_SIMPL-31115_AC4 @D22 @negative
  Scenario: Suspending without a reason
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    When writer performs SUSPEND with reason "none"
    Then the response is the problem 400
    And the usage contract is unchanged
    And the counter-party received nothing for this negotiation

  @AC_SIMPL-31115_AC5 @D7 @negative
  Scenario Outline: Suspension is not offered
    Given a <side>-side usage contract "<state>"
    Then writer sees the available actions do not include "SUSPEND"
    When writer performs SUSPEND with reason "valid"
    Then the response is the problem 409

    Examples:
      | side     | state              |
      | Provider | suspended          |
      | Provider | revoked            |
      | Provider | pending revocation |
      | Provider | created            |
      | Consumer | active             |

  @AC_SIMPL-31115_AC6 @D22 @D33 @serial @negative
  Scenario: A suspension that fails technically
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    And the counterparty stub answers in mode TIMEOUT
    When writer performs SUSPEND with reason "valid"
    Then the response is the problem 500
    And the usage contract is unchanged

  @AC_SIMPL-31115_AC7 @D26 @negative
  Scenario: Without the role no suspension
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    When norole performs SUSPEND with reason "valid"
    Then the response is the problem 403
    And the usage contract is unchanged

  # ---------------------------------------------------------------- reactivation request
  @AC_SIMPL-31116_AC1 @D7 @D21
  Scenario: A suspended Consumer-side usage contract offers the reactivation request
    Given a Consumer-side usage contract "suspended"
    Then writer sees exactly the available actions "REQUEST_REACTIVATION"

  @AC_SIMPL-31116_AC2 @D7 @D22
  Scenario: Requesting reactivation
    Given a Consumer-side usage contract "suspended"
    When writer performs REQUEST_REACTIVATION with reason "valid"
    Then the response status is 200
    And the usage contract shows lifecycle "SUSPENDED" and process "REACTIVATION_REQUESTED"
    And the counter-party received the action "REQUEST_REACTIVATION"

  @AC_SIMPL-31116_AC3 @D7 @D44
  Scenario: The Provider sees the reactivation request
    Given a Provider-side usage contract "pending reactivation"
    Then the overview shows the usage contract with lifecycle "SUSPENDED" and process "REACTIVATION_PENDING"

  @AC_SIMPL-31116_AC4 @D22 @negative
  Scenario: Requesting reactivation without a reason
    Given a Consumer-side usage contract "suspended"
    And I keep the usage contract as it is now
    When writer performs REQUEST_REACTIVATION with reason "none"
    Then the response is the problem 400
    And the usage contract is unchanged

  @AC_SIMPL-31116_AC5 @D7 @negative
  Scenario Outline: A reactivation request is not offered
    Given a <side>-side usage contract "<state>"
    Then writer sees the available actions do not include "REQUEST_REACTIVATION"
    When writer performs REQUEST_REACTIVATION with reason "valid"
    Then the response is the problem 409

    Examples:
      | side     | state                  |
      | Consumer | active                 |
      | Consumer | reactivation requested |
      | Consumer | terminated             |
      | Provider | suspended              |

  @AC_SIMPL-31116_AC6 @D22 @serial @negative
  Scenario: A reactivation request that fails technically
    Given a Consumer-side usage contract "suspended"
    And I keep the usage contract as it is now
    And the counterparty stub answers in mode UNAVAILABLE
    When writer performs REQUEST_REACTIVATION with reason "valid"
    Then the response is the problem 500
    And the usage contract is unchanged

  @AC_SIMPL-31116_AC7 @D26 @negative
  Scenario: Without the role no reactivation request
    Given a Consumer-side usage contract "suspended"
    And I keep the usage contract as it is now
    When norole performs REQUEST_REACTIVATION with reason "valid"
    Then the response is the problem 403
    And the usage contract is unchanged

  # ---------------------------------------------------------------- reactivation
  @AC_SIMPL-31117_AC1 @D7 @D21
  Scenario: A suspended Provider-side usage contract offers reactivation
    Given a Provider-side usage contract "suspended"
    Then writer sees exactly the available actions "REACTIVATE, TERMINATE"

  @AC_SIMPL-31117_AC2 @D7 @D22
  Scenario Outline: Reactivating
    Given a Provider-side usage contract "<state>"
    When writer performs REACTIVATE with reason "none"
    Then the response status is 200
    And the usage contract shows lifecycle "ACTIVE" and process "NONE"
    And the counter-party received the action "REACTIVATE"

    Examples:
      | state                |
      | suspended            |
      | pending reactivation |

  @AC_SIMPL-31117_AC3 @D7 @D44
  Scenario: The Consumer sees the reactivation
    Given a Consumer-side usage contract "reactivation requested"
    When the counter-party sends REACTIVATE
    Then the response status is 200
    And the overview shows the usage contract with lifecycle "ACTIVE" and process "NONE"

  @AC_SIMPL-31117_AC4 @D7 @negative
  Scenario Outline: Reactivation is not offered
    Given a <side>-side usage contract "<state>"
    Then writer sees the available actions do not include "REACTIVATE"
    When writer performs REACTIVATE with reason "none"
    Then the response is the problem 409

    Examples:
      | side     | state      |
      | Provider | active     |
      | Provider | terminated |
      | Consumer | suspended  |

  @AC_SIMPL-31117_AC5 @D22 @serial @negative
  Scenario: A reactivation that fails technically
    Given a Provider-side usage contract "suspended"
    And I keep the usage contract as it is now
    And the counterparty stub answers in mode FAIL_500
    When writer performs REACTIVATE with reason "none"
    Then the response is the problem 500
    And the usage contract is unchanged

  @AC_SIMPL-31117_AC6 @D26 @negative
  Scenario: Without the role no reactivation
    Given a Provider-side usage contract "suspended"
    And I keep the usage contract as it is now
    When norole performs REACTIVATE with reason "none"
    Then the response is the problem 403
    And the usage contract is unchanged

  # ---------------------------------------------------------------- termination
  @AC_SIMPL-31118_AC1 @D7 @D21
  Scenario Outline: Termination is offered for an agreed usage contract
    Given a Provider-side usage contract "<state>"
    Then writer sees the available actions include "TERMINATE"

    Examples:
      | state                |
      | active               |
      | suspended            |
      | revocation requested |
      | pending reactivation |

  @AC_SIMPL-31118_AC2 @D7 @D22 @D5
  Scenario Outline: Terminating closes any open request
    Given a Provider-side usage contract "<state>"
    When writer performs TERMINATE with reason "valid"
    Then the response status is 200
    And the usage contract shows lifecycle "TERMINATED" and process "NONE"
    And the usage contract has establishmentStatus "FINALIZED"
    And the counter-party received the action "TERMINATE"

    Examples:
      | state                |
      | active               |
      | suspended            |
      | pending revocation   |
      | pending reactivation |

  @AC_SIMPL-31118_AC3 @D7 @D44 @D22
  Scenario: The Consumer sees the termination
    Given a Consumer-side usage contract "terminated"
    Then the overview shows the usage contract with lifecycle "TERMINATED" and process "NONE"
    When connector calls "get agreement"
    Then the response field "lifecycleStatus" is "TERMINATED"

  @AC_SIMPL-31118_AC4 @D22 @negative
  Scenario: Terminating without a reason
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    When writer performs TERMINATE with reason "none"
    Then the response is the problem 400
    And the usage contract is unchanged

  @AC_SIMPL-31118_AC5 @D7 @negative
  Scenario Outline: Termination is not offered
    Given a <side>-side usage contract "<state>"
    Then writer sees the available actions do not include "TERMINATE"
    When writer performs TERMINATE with reason "valid"
    Then the response is the problem 409

    Examples:
      | side     | state      |
      | Provider | created    |
      | Provider | revoked    |
      | Provider | terminated |
      | Consumer | active     |

  @AC_SIMPL-31118_AC6 @D22 @serial @negative
  Scenario: A termination that fails technically
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    And the counterparty stub answers in mode FAIL_500
    When writer performs TERMINATE with reason "valid"
    Then the response is the problem 500
    And the usage contract is unchanged

  @AC_SIMPL-31118_AC7 @D26 @negative
  Scenario: Without the role no termination
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    When norole performs TERMINATE with reason "valid"
    Then the response is the problem 403
    And the usage contract is unchanged

  # ---------------------------------------------------------------- inbound messages
  @D22 @D43
  Scenario: A repeated messageId changes nothing
    Given a Provider-side usage contract "pending revocation"
    When the counter-party repeats the same lifecycle message
    Then the response status is 200
    And the usage contract shows lifecycle "ACTIVE" and process "REVOCATION_PENDING"

  @D55 @D22
  Scenario: A time with another offset is accepted
    Given a Provider-side usage contract "active"
    When the counter-party sends REQUEST_REVOCATION dated with the offset "+02:00"
    Then the response status is 200

  @D44 @D26 @negative
  Scenario: A sender that is not the counter-party
    Given a Provider-side usage contract "active"
    And I keep the usage contract as it is now
    When the counter-party sends REQUEST_REVOCATION with senderId "did:web:intruder.test"
    Then the response is the problem 403
    And the usage contract is unchanged

  @D44 @D7 @negative
  Scenario Outline: A sender whose role may not take the action
    Given a <side>-side usage contract "<state>"
    And I keep the usage contract as it is now
    When the counter-party sends <action>
    Then the response is the problem 403
    And the usage contract is unchanged

    Examples:
      | side     | state     | action               |
      | Provider | active    | SUSPEND              |
      | Provider | active    | TERMINATE            |
      | Provider | suspended | REACTIVATE           |
      | Consumer | suspended | REQUEST_REACTIVATION |

  @D44 @negative
  Scenario: A message without senderId
    Given a Provider-side usage contract "active"
    When the counter-party sends a lifecycle message without "senderId"
    Then the response is the problem 400

  @D22 @negative
  Scenario: An inbound message the state does not allow
    Given a Provider-side usage contract "active"
    When the counter-party sends ACCEPT_REVOCATION
    Then the response is the problem 409

  @D22 @negative
  Scenario: An inbound message for an unknown negotiation
    Given a new negotiation on the Provider side
    When the counter-party sends REQUEST_REVOCATION
    Then the response is the problem 404

  @D22 @D26 @negative
  Scenario: An unknown negotiation for a user action
    Given a new negotiation on the Provider side
    When writer performs SUSPEND with reason "valid"
    Then the response is the problem 404

  @D22 @D36 @negative
  Scenario Outline: An invalid action request
    Given a Provider-side usage contract "active"
    When writer calls "lifecycle action" with the body field "<field>" set to "<value>"
    Then the response is the problem 400

    Examples:
      | field  | value   |
      | action | DESTROY |
      | extra  | x       |
