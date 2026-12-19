Feature: Suspension, reactivation and termination

  @D7 @D21
  Scenario Outline: The available actions follow the side and the state
    Given a <side> usage contract that is "<state>"
    Then the available actions for the writer are "<actions>"
    And the available actions for the reader are "none"

    Examples:
      | side     | state                  | actions                                        |
      | Provider | active                 | REQUEST_REVOCATION, SUSPEND, TERMINATE         |
      | Consumer | active                 | REQUEST_REVOCATION                             |
      | Provider | suspended              | REACTIVATE, TERMINATE                          |
      | Consumer | suspended              | REQUEST_REACTIVATION                           |
      | Provider | revocation-pending     | ACCEPT_REVOCATION, REJECT_REVOCATION, TERMINATE |
      | Provider | revocation-requested   | TERMINATE                                      |
      | Consumer | revocation-requested   | none                                           |
      | Provider | reactivation-pending   | REACTIVATE, TERMINATE                          |
      | Consumer | reactivation-requested | none                                           |
      | Provider | revoked                | none                                           |
      | Provider | terminated             | none                                           |
      | Provider | created                | none                                           |

  @AC_SIMPL-31115_AC1 @AC_SIMPL-31115_AC2 @D7 @D22
  Scenario: The Provider suspends an active usage contract with a reason
    Given a Provider usage contract that is "active"
    Then the writer is offered "SUSPEND"
    When the writer performs the action "SUSPEND" with reason "Policy breach {uid}"
    Then the response status is 200
    And the response field "lifecycleStatus" is "SUSPENDED"
    And the response field "processStatus" is "NONE"
    And the counter-party has received "SUSPEND" with reason "Policy breach {uid}"

  @AC_SIMPL-31115_AC3 @D22
  Scenario: The Consumer sees the suspension and consumption is not allowed
    Given a Consumer usage contract that is "active"
    When the counter-party sends "SUSPEND"
    Then the response status is 200
    When the reader lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the only list item shows
      | lifecycleStatus | SUSPENDED |
      | processStatus   | NONE      |
    When the connector calls operation "agreement"
    Then the response field "lifecycleStatus" is "SUSPENDED"

  @AC_SIMPL-31115_AC4 @AC_SIMPL-31116_AC4 @AC_SIMPL-31118_AC4 @D22 @negative
  Scenario Outline: An action without a reason changes nothing
    Given a <side> usage contract that is "<state>"
    When the writer performs the action "<action>" without a reason
    Then the response is a problem 400 "badRequest"
    And the usage contract shows
      | lifecycleStatus | <status> |
      | processStatus   | NONE     |
    And the counter-party has received no "<action>"

    Examples:
      | side     | state     | action               | status    |
      | Provider | active    | SUSPEND              | ACTIVE    |
      | Consumer | suspended | REQUEST_REACTIVATION | SUSPENDED |
      | Provider | active    | TERMINATE            | ACTIVE    |

  @AC_SIMPL-31115_AC5 @D7 @negative
  Scenario Outline: Suspension is not possible unless the usage contract is active with nothing open
    Given a <side> usage contract that is "<state>"
    Then the writer is not offered "SUSPEND"
    When the writer performs the action "SUSPEND" with reason "Because"
    Then the response is a problem 409 "conflict"

    Examples:
      | side     | state              |
      | Provider | created            |
      | Provider | suspended          |
      | Provider | revocation-pending |
      | Provider | revoked            |
      | Provider | terminated         |
      | Consumer | active             |

  @AC_SIMPL-31115_AC6 @AC_SIMPL-31116_AC6 @AC_SIMPL-31117_AC5 @AC_SIMPL-31118_AC6 @D22 @D32 @serial @negative
  Scenario Outline: A technical failure changes nothing
    Given a <side> usage contract that is "<state>"
    And the neighbour "counterparty" is in mode "FAIL_500"
    When the writer performs the action "<action>" with reason "Because"
    Then the response is a problem 500 "internalServerError"
    And the usage contract shows
      | lifecycleStatus | <status> |
      | processStatus   | NONE     |

    Examples:
      | side     | state     | action               | status    |
      | Provider | active    | SUSPEND              | ACTIVE    |
      | Consumer | suspended | REQUEST_REACTIVATION | SUSPENDED |
      | Provider | suspended | REACTIVATE           | SUSPENDED |
      | Provider | active    | TERMINATE            | ACTIVE    |

  @AC_SIMPL-31115_AC7 @AC_SIMPL-31116_AC7 @AC_SIMPL-31117_AC6 @AC_SIMPL-31118_AC7 @D26 @negative
  Scenario Outline: A user without the right role cannot act
    Given a <side> usage contract that is "<state>"
    Then the available actions for the reader are "none"
    When the user without a role performs the action "<action>" with reason "Because"
    Then the response is a problem 403 "forbidden"
    When the reader performs the action "<action>" with reason "Because"
    Then the response is a problem 403 "forbidden"
    And the usage contract shows
      | lifecycleStatus | <status> |

    Examples:
      | side     | state     | action               | status    |
      | Provider | active    | SUSPEND              | ACTIVE    |
      | Consumer | suspended | REQUEST_REACTIVATION | SUSPENDED |
      | Provider | suspended | REACTIVATE           | SUSPENDED |
      | Provider | active    | TERMINATE            | ACTIVE    |

  @AC_SIMPL-31116_AC1 @AC_SIMPL-31116_AC2 @D7 @D22
  Scenario: The Consumer requests the reactivation of a suspended usage contract
    Given a Consumer usage contract that is "suspended"
    Then the writer is offered "REQUEST_REACTIVATION"
    When the writer performs the action "REQUEST_REACTIVATION" with reason "Breach solved {uid}"
    Then the response status is 200
    And the response field "lifecycleStatus" is "SUSPENDED"
    And the response field "processStatus" is "REACTIVATION_REQUESTED"
    And the counter-party has received "REQUEST_REACTIVATION" with reason "Breach solved {uid}"

  @AC_SIMPL-31116_AC3 @D7
  Scenario: The Provider sees the reactivation request
    Given a Provider usage contract that is "suspended"
    When the counter-party sends "REQUEST_REACTIVATION"
    Then the response status is 200
    When the reader lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the only list item shows
      | lifecycleStatus | SUSPENDED            |
      | processStatus   | REACTIVATION_PENDING |

  @AC_SIMPL-31116_AC5 @D7 @negative
  Scenario Outline: Reactivation can only be requested for a suspended usage contract
    Given a <side> usage contract that is "<state>"
    Then the writer is not offered "REQUEST_REACTIVATION"
    When the writer performs the action "REQUEST_REACTIVATION" with reason "Because"
    Then the response is a problem 409 "conflict"

    Examples:
      | side     | state                  |
      | Consumer | active                 |
      | Consumer | offered                |
      | Consumer | reactivation-requested |
      | Consumer | terminated             |
      | Provider | suspended              |

  @AC_SIMPL-31117_AC1 @AC_SIMPL-31117_AC2 @D7 @D22
  Scenario Outline: The Provider reactivates a suspended usage contract
    Given a Provider usage contract that is "<state>"
    Then the writer is offered "REACTIVATE"
    When the writer performs the action "REACTIVATE" without a reason
    Then the response status is 200
    And the response field "lifecycleStatus" is "ACTIVE"
    And the response field "processStatus" is "NONE"
    And the counter-party has received "REACTIVATE" with reason ""

    Examples:
      | state                |
      | suspended            |
      | reactivation-pending |

  @AC_SIMPL-31117_AC3 @D7
  Scenario: The Consumer sees the reactivation
    Given a Consumer usage contract that is "reactivation-requested"
    When the counter-party sends "REACTIVATE"
    Then the response status is 200
    When the reader lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the only list item shows
      | lifecycleStatus | ACTIVE |
      | processStatus   | NONE   |

  @AC_SIMPL-31117_AC4 @D7 @negative
  Scenario Outline: Reactivation is not possible unless the usage contract is suspended
    Given a <side> usage contract that is "<state>"
    Then the writer is not offered "REACTIVATE"
    When the writer performs the action "REACTIVATE" without a reason
    Then the response is a problem 409 "conflict"

    Examples:
      | side     | state      |
      | Provider | active     |
      | Provider | revoked    |
      | Provider | terminated |
      | Consumer | suspended  |

  @AC_SIMPL-31118_AC1 @AC_SIMPL-31118_AC2 @D7 @D22
  Scenario Outline: The Provider terminates an agreed usage contract with a reason
    Given a Provider usage contract that is "<state>"
    Then the writer is offered "TERMINATE"
    When the writer performs the action "TERMINATE" with reason "Conditions met {uid}"
    Then the response status is 200
    And the response field "lifecycleStatus" is "TERMINATED"
    And the response field "processStatus" is "NONE"
    And the response field "establishmentStatus" is "FINALIZED"
    And the counter-party has received "TERMINATE" with reason "Conditions met {uid}"

    Examples:
      | state                |
      | active               |
      | suspended            |
      | revocation-pending   |
      | reactivation-pending |

  @AC_SIMPL-31118_AC3 @D22
  Scenario: The Consumer sees the termination and consumption is not allowed
    Given a Consumer usage contract that is "active"
    When the counter-party sends "TERMINATE"
    Then the response status is 200
    When the reader lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the only list item shows
      | lifecycleStatus | TERMINATED |
      | processStatus   | NONE       |
    When the connector calls operation "agreement"
    Then the response field "lifecycleStatus" is "TERMINATED"

  @AC_SIMPL-31118_AC5 @D7 @negative
  Scenario Outline: A pending, revoked or terminated usage contract cannot be terminated
    Given a <side> usage contract that is "<state>"
    Then the writer is not offered "TERMINATE"
    When the writer performs the action "TERMINATE" with reason "Because"
    Then the response is a problem 409 "conflict"

    Examples:
      | side     | state      |
      | Provider | created    |
      | Provider | revoked    |
      | Provider | terminated |
      | Consumer | active     |

  @D22 @D36 @negative
  Scenario: An action on an unknown usage contract gives 404
    Given a new negotiation
    When the writer performs the action "SUSPEND" with reason "Because"
    Then the response is a problem 404 "notFound"

  @D22 @D36 @negative
  Scenario Outline: An unknown action or field gives 400
    Given a Provider usage contract that is "active"
    When the writer calls operation "action" with changes
      | field   | value   |
      | <field> | <value> |
    Then the response is a problem 400 "badRequest"
    And the usage contract shows
      | lifecycleStatus | ACTIVE |

    Examples:
      | field  | value    |
      | action | DESTROY  |
      | action | <remove> |
      | extra  | x        |
