Feature: Lifecycle actions after the agreement
  SIMPL-31053, 31076, 31115, 31116, 31117, 31118 and decisions D7, D22, D43, D44, D45: seven user-driven actions,
  the counter-party first, then the local commit; an inbound channel applies the counter-party effect.

  @AC_SIMPL-31053_AC3 @D22 @D21 @D55
  Scenario: The last request is shown on the usage contract
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    When "writer" performs the action "REQUEST_REVOCATION" with the reason "Because we say so" on "A"
    Then the response status is 200
    And the response field "lastRequest.action" equals "REQUEST_REVOCATION"
    And the response field "lastRequest.reason" equals "Because we say so"
    And the response field "lastRequest.requestedBy" equals "SELF"
    And the response field "lastRequest.requestedDate" is a UTC date-time
    And the response field "availableActions" contains "TERMINATE"

  @D7 @D22 @D43
  Scenario Outline: An action that D7 allows changes both views and goes to the counter-party first
    Given a "<side>" usage contract "A" in the state "<from>"
    And the stub journals are cleared
    When "writer" performs the action "<action>" with the reason "<reason>" on "A"
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "lifecycleStatus" equals "<life>"
    And the response field "processStatus" equals "<proc>"
    And the usage contract "A" is unchanged in the state "<life>/<proc>"
    And the counter-party stub received the lifecycle message "<action>" for "A"
    And the lifecycle message has the sender "{PARTICIPANT_ID}" and a UUID version 5 message id

    @AC_SIMPL-31053_AC3
    Examples: request revocation
      | side     | from        | action             | reason         | life   | proc                 |
      | PROVIDER | ACTIVE/NONE | REQUEST_REVOCATION | Please end it  | ACTIVE | REVOCATION_REQUESTED |
      | CONSUMER | ACTIVE/NONE | REQUEST_REVOCATION | Please end it  | ACTIVE | REVOCATION_REQUESTED |

    @AC_SIMPL-31076_AC2
    Examples: accept the revocation request
      | side     | from                        | action            | reason | life    | proc |
      | PROVIDER | ACTIVE/REVOCATION_PENDING   | ACCEPT_REVOCATION | <none> | REVOKED | NONE |
      | CONSUMER | ACTIVE/REVOCATION_PENDING   | ACCEPT_REVOCATION | agreed | REVOKED | NONE |

    @AC_SIMPL-31076_AC3
    Examples: reject the revocation request
      | side     | from                        | action            | reason        | life   | proc |
      | PROVIDER | ACTIVE/REVOCATION_PENDING   | REJECT_REVOCATION | Not accepted  | ACTIVE | NONE |
      | CONSUMER | ACTIVE/REVOCATION_PENDING   | REJECT_REVOCATION | Not accepted  | ACTIVE | NONE |

    @AC_SIMPL-31115_AC2
    Examples: suspend
      | side     | from        | action  | reason          | life      | proc |
      | PROVIDER | ACTIVE/NONE | SUSPEND | Terms violated  | SUSPENDED | NONE |

    @AC_SIMPL-31116_AC2
    Examples: request reactivation
      | side     | from           | action             | reason            | life      | proc                   |
      | CONSUMER | SUSPENDED/NONE | REQUEST_REACTIVATION | Issue is fixed  | SUSPENDED | REACTIVATION_REQUESTED |

    @AC_SIMPL-31117_AC2
    Examples: reactivate
      | side     | from                           | action     | reason | life   | proc |
      | PROVIDER | SUSPENDED/NONE                 | REACTIVATE | <none> | ACTIVE | NONE |
      | PROVIDER | SUSPENDED/REACTIVATION_PENDING | REACTIVATE | <none> | ACTIVE | NONE |

    @AC_SIMPL-31118_AC2
    Examples: terminate
      | side     | from                           | action    | reason         | life       | proc |
      | PROVIDER | ACTIVE/NONE                    | TERMINATE | Contract ended | TERMINATED | NONE |
      | PROVIDER | SUSPENDED/NONE                 | TERMINATE | Contract ended | TERMINATED | NONE |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED    | TERMINATE | Contract ended | TERMINATED | NONE |
      | PROVIDER | ACTIVE/REVOCATION_PENDING      | TERMINATE | Contract ended | TERMINATED | NONE |
      | PROVIDER | SUSPENDED/REACTIVATION_PENDING | TERMINATE | Contract ended | TERMINATED | NONE |

  @AC_SIMPL-31053_AC5 @D22 @D21
  Scenario: The counter-party sees the revocation request as pending
    Given a "CONSUMER" usage contract "A" in the state "ACTIVE/NONE"
    When the counter-party sends the action "REQUEST_REVOCATION" with the reason "Provider asks" for "A"
    Then the response status is 200
    And the response field "lifecycleStatus" equals "ACTIVE"
    And the response field "processStatus" equals "REVOCATION_PENDING"
    And the response field "lastRequest.requestedBy" equals "COUNTERPARTY"
    And the response field "lastRequest.reason" equals "Provider asks"
    And the available actions of "A" for "writer" include "ACCEPT_REVOCATION,REJECT_REVOCATION"

  @D22 @D7
  Scenario Outline: An inbound lifecycle message applies the effect on the receiving side
    Given a "<side>" usage contract "A" in the state "<from>"
    And the stub journals are cleared
    When the counter-party sends the action "<action>" with the reason "<reason>" for "A"
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "lifecycleStatus" equals "<life>"
    And the response field "processStatus" equals "<proc>"
    And the usage contract "A" is unchanged in the state "<life>/<proc>"
    And the counter-party stub received no lifecycle message for "A"

    @AC_SIMPL-31115_AC3
    Examples: the Consumer sees the suspension
      | side     | from                | action  | reason        | life      | proc |
      | CONSUMER | ACTIVE/NONE         | SUSPEND | Provider says | SUSPENDED | NONE |

    @AC_SIMPL-31053_AC5
    Examples: the counter-party sees the revocation request
      | side     | from        | action             | reason | life   | proc               |
      | PROVIDER | ACTIVE/NONE | REQUEST_REVOCATION | asks   | ACTIVE | REVOCATION_PENDING |

    @AC_SIMPL-31076_AC4
    Examples: the requester sees the accepted revocation
      | side     | from                        | action            | reason | life    | proc |
      | CONSUMER | ACTIVE/REVOCATION_REQUESTED | ACCEPT_REVOCATION | <none> | REVOKED | NONE |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED | ACCEPT_REVOCATION | <none> | REVOKED | NONE |

    @AC_SIMPL-31076_AC5
    Examples: the requester sees the rejected revocation
      | side     | from                        | action            | reason   | life   | proc |
      | CONSUMER | ACTIVE/REVOCATION_REQUESTED | REJECT_REVOCATION | rejected | ACTIVE | NONE |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED | REJECT_REVOCATION | rejected | ACTIVE | NONE |

    @AC_SIMPL-31116_AC3
    Examples: the Provider sees the reactivation request
      | side     | from           | action               | reason  | life      | proc                   |
      | PROVIDER | SUSPENDED/NONE | REQUEST_REACTIVATION | fixed   | SUSPENDED | REACTIVATION_PENDING   |

    @AC_SIMPL-31117_AC3
    Examples: the Consumer sees the reactivation
      | side     | from                             | action     | reason | life   | proc |
      | CONSUMER | SUSPENDED/NONE                   | REACTIVATE | <none> | ACTIVE | NONE |
      | CONSUMER | SUSPENDED/REACTIVATION_REQUESTED | REACTIVATE | <none> | ACTIVE | NONE |

    @AC_SIMPL-31118_AC3
    Examples: the Consumer sees the termination
      | side     | from                        | action    | reason | life       | proc |
      | CONSUMER | ACTIVE/NONE                 | TERMINATE | ended  | TERMINATED | NONE |
      | CONSUMER | SUSPENDED/NONE              | TERMINATE | ended  | TERMINATED | NONE |
      | CONSUMER | ACTIVE/REVOCATION_REQUESTED | TERMINATE | ended  | TERMINATED | NONE |

  @D7 @D22 @negative
  Scenario Outline: An action that D7 does not allow is refused with 409 and changes nothing
    Given a "<side>" usage contract "A" in the state "<from>"
    And the stub journals are cleared
    When "writer" performs the action "<action>" with the reason "valid reason" on "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" is unchanged in the state "<from>"
    And the counter-party stub received no lifecycle message for "A"

    @AC_SIMPL-31115_AC5 @AC_SIMPL-31053_AC2
    Examples: suspend and revocation request need an active usage contract
      | side     | from                           | action             |
      | PROVIDER | SUSPENDED/NONE                 | SUSPEND            |
      | PROVIDER | SUSPENDED/NONE                 | REQUEST_REVOCATION |
      | PROVIDER | REVOKED/NONE                   | SUSPEND            |
      | PROVIDER | REVOKED/NONE                   | REQUEST_REVOCATION |
      | PROVIDER | TERMINATED/NONE                | SUSPEND            |
      | PROVIDER | TERMINATED/NONE                | REQUEST_REVOCATION |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED    | SUSPEND            |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED    | REQUEST_REVOCATION |
      | PROVIDER | ACTIVE/REVOCATION_PENDING      | SUSPEND            |
      | PROVIDER | ACTIVE/REVOCATION_PENDING      | REQUEST_REVOCATION |
      | CONSUMER | SUSPENDED/NONE                 | REQUEST_REVOCATION |
      | CONSUMER | REVOKED/NONE                   | REQUEST_REVOCATION |
      | CONSUMER | TERMINATED/NONE                | REQUEST_REVOCATION |

    @AC_SIMPL-31076_AC7
    Examples: the revocation request is answered only when it is pending
      | side     | from                        | action            |
      | PROVIDER | ACTIVE/NONE                 | ACCEPT_REVOCATION |
      | PROVIDER | ACTIVE/NONE                 | REJECT_REVOCATION |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED | ACCEPT_REVOCATION |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED | REJECT_REVOCATION |
      | PROVIDER | SUSPENDED/NONE              | ACCEPT_REVOCATION |
      | CONSUMER | ACTIVE/NONE                 | ACCEPT_REVOCATION |
      | CONSUMER | ACTIVE/NONE                 | REJECT_REVOCATION |
      | CONSUMER | SUSPENDED/NONE              | REJECT_REVOCATION |

    @AC_SIMPL-31116_AC5
    Examples: reactivation is requested only on a suspended usage contract by the Consumer
      | side     | from                             | action               |
      | CONSUMER | ACTIVE/NONE                      | REQUEST_REACTIVATION |
      | CONSUMER | REVOKED/NONE                     | REQUEST_REACTIVATION |
      | CONSUMER | TERMINATED/NONE                  | REQUEST_REACTIVATION |
      | CONSUMER | SUSPENDED/REACTIVATION_REQUESTED | REQUEST_REACTIVATION |
      | PROVIDER | SUSPENDED/NONE                   | REQUEST_REACTIVATION |
      | PROVIDER | ACTIVE/NONE                      | REQUEST_REACTIVATION |

    @AC_SIMPL-31117_AC4
    Examples: reactivation only on a suspended usage contract and only by the Provider
      | side     | from                             | action     |
      | PROVIDER | ACTIVE/NONE                      | REACTIVATE |
      | PROVIDER | REVOKED/NONE                     | REACTIVATE |
      | PROVIDER | TERMINATED/NONE                  | REACTIVATE |
      | CONSUMER | SUSPENDED/NONE                   | REACTIVATE |
      | CONSUMER | SUSPENDED/REACTIVATION_REQUESTED | REACTIVATE |
      | CONSUMER | ACTIVE/NONE                      | REACTIVATE |

    @AC_SIMPL-31115_AC5 @AC_SIMPL-31118_AC5
    Examples: the Consumer may not suspend or terminate
      | side     | from                             | action    |
      | CONSUMER | ACTIVE/NONE                      | SUSPEND   |
      | CONSUMER | ACTIVE/NONE                      | TERMINATE |
      | CONSUMER | SUSPENDED/NONE                   | TERMINATE |
      | CONSUMER | SUSPENDED/REACTIVATION_REQUESTED | TERMINATE |

    @AC_SIMPL-31118_AC5
    Examples: terminate needs an ACTIVE or SUSPENDED usage contract
      | side     | from            | action    |
      | PROVIDER | REVOKED/NONE    | TERMINATE |
      | PROVIDER | TERMINATED/NONE | TERMINATE |

  @AC_SIMPL-31053_AC2 @AC_SIMPL-31115_AC5 @AC_SIMPL-31118_AC5 @D7 @D22 @negative
  Scenario Outline: A usage contract that is still being established allows no lifecycle action
    Given a "<side>" usage contract "A" in the state "<state>"
    When "writer" performs the action "<action>" with the reason "valid reason" on "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "establishmentStatus" as "<est>"
    And the available actions of "A" for "writer" exclude "<action>"

    Examples:
      | side     | state      | action             | est        |
      | PROVIDER | CREATED    | REQUEST_REVOCATION | CREATED    |
      | PROVIDER | CREATED    | SUSPEND            | CREATED    |
      | PROVIDER | CREATED    | TERMINATE          | CREATED    |
      | PROVIDER | SIGNED     | SUSPEND            | FINALIZING |
      | PROVIDER | SIGNED     | REQUEST_REVOCATION | FINALIZING |
      | CONSUMER | CREATED    | REQUEST_REVOCATION | CREATED    |
      | CONSUMER | FINALIZING | REQUEST_REVOCATION | FINALIZING |
      | CONSUMER | TERMINATED | REQUEST_REVOCATION | TERMINATED |
      | PROVIDER | TERMINATED | TERMINATE          | TERMINATED |

  @D7 @D21
  Scenario Outline: The available actions follow the side and the state
    Given a "<side>" usage contract "A" in the state "<from>"
    Then the available actions of "A" for "writer" include "<include>"
    And the available actions of "A" for "writer" exclude "<exclude>"
    And the available actions of "A" for "reader" are empty

    @AC_SIMPL-31053_AC1 @AC_SIMPL-31115_AC1 @AC_SIMPL-31118_AC1
    Examples: an active usage contract of the Provider
      | side     | from        | include                              | exclude                                                            |
      | PROVIDER | ACTIVE/NONE | REQUEST_REVOCATION,SUSPEND,TERMINATE | ACCEPT_REVOCATION,REJECT_REVOCATION,REACTIVATE,REQUEST_REACTIVATION,ACCEPT_OFFER,REJECT_OFFER |

    @AC_SIMPL-31053_AC1 @AC_SIMPL-31116_AC1
    Examples: an active usage contract of the Consumer
      | side     | from        | include            | exclude                                                         |
      | CONSUMER | ACTIVE/NONE | REQUEST_REVOCATION | SUSPEND,TERMINATE,REACTIVATE,REQUEST_REACTIVATION,ACCEPT_OFFER   |

    @AC_SIMPL-31076_AC1
    Examples: a pending revocation request
      | side     | from                      | include                                | exclude                                 |
      | PROVIDER | ACTIVE/REVOCATION_PENDING | ACCEPT_REVOCATION,REJECT_REVOCATION,TERMINATE | SUSPEND,REQUEST_REVOCATION       |
      | CONSUMER | ACTIVE/REVOCATION_PENDING | ACCEPT_REVOCATION,REJECT_REVOCATION    | SUSPEND,TERMINATE,REQUEST_REVOCATION    |

    @AC_SIMPL-31053_AC1
    Examples: an own open revocation request
      | side     | from                        | include   | exclude                                                |
      | PROVIDER | ACTIVE/REVOCATION_REQUESTED | TERMINATE | REQUEST_REVOCATION,SUSPEND,ACCEPT_REVOCATION,REJECT_REVOCATION |

    @AC_SIMPL-31117_AC1 @AC_SIMPL-31116_AC1
    Examples: a suspended usage contract
      | side     | from                           | include                | exclude                                        |
      | PROVIDER | SUSPENDED/NONE                 | REACTIVATE,TERMINATE   | SUSPEND,REQUEST_REVOCATION,REQUEST_REACTIVATION |
      | PROVIDER | SUSPENDED/REACTIVATION_PENDING | REACTIVATE,TERMINATE   | SUSPEND,REQUEST_REACTIVATION                    |
      | CONSUMER | SUSPENDED/NONE                 | REQUEST_REACTIVATION   | REACTIVATE,TERMINATE,SUSPEND,REQUEST_REVOCATION |

  @D7 @D21
  Scenario Outline: A finished or not yet agreed usage contract offers no lifecycle action
    Given a "<side>" usage contract "A" in the state "<from>"
    Then the available actions of "A" for "writer" are empty

    Examples:
      | side     | from            |
      | PROVIDER | REVOKED/NONE    |
      | PROVIDER | TERMINATED/NONE |
      | CONSUMER | REVOKED/NONE    |
      | CONSUMER | TERMINATED/NONE |
      | PROVIDER | CREATED         |
      | PROVIDER | TERMINATED      |
      | CONSUMER | ACTIVE/REVOCATION_REQUESTED |
      | CONSUMER | SUSPENDED/REACTIVATION_REQUESTED |

  @D7 @D22 @D26 @OWASP-02 @negative
  Scenario Outline: A user without the write role cannot change the lifecycle
    Given a "<side>" usage contract "A" in the state "<from>"
    And the stub journals are cleared
    When "<caller>" performs the action "<action>" with the reason "valid reason" on "A"
    Then the response is a problem with status 403 and type "forbidden"
    And the usage contract "A" is unchanged in the state "<from>"
    And the counter-party stub received no lifecycle message for "A"

    @AC_SIMPL-31053_AC7
    Examples: request revocation
      | side     | from        | action             | caller |
      | PROVIDER | ACTIVE/NONE | REQUEST_REVOCATION | reader |
      | PROVIDER | ACTIVE/NONE | REQUEST_REVOCATION | norole |

    @AC_SIMPL-31076_AC9
    Examples: respond to a revocation request
      | side     | from                      | action            | caller |
      | PROVIDER | ACTIVE/REVOCATION_PENDING | ACCEPT_REVOCATION | reader |
      | PROVIDER | ACTIVE/REVOCATION_PENDING | REJECT_REVOCATION | norole |

    @AC_SIMPL-31115_AC7
    Examples: suspend
      | side     | from        | action  | caller |
      | PROVIDER | ACTIVE/NONE | SUSPEND | reader |
      | PROVIDER | ACTIVE/NONE | SUSPEND | norole |

    @AC_SIMPL-31116_AC7
    Examples: request reactivation
      | side     | from           | action               | caller |
      | CONSUMER | SUSPENDED/NONE | REQUEST_REACTIVATION | reader |
      | CONSUMER | SUSPENDED/NONE | REQUEST_REACTIVATION | norole |

    @AC_SIMPL-31117_AC6
    Examples: reactivate
      | side     | from           | action     | caller |
      | PROVIDER | SUSPENDED/NONE | REACTIVATE | reader |
      | PROVIDER | SUSPENDED/NONE | REACTIVATE | norole |

    @AC_SIMPL-31118_AC7
    Examples: terminate
      | side     | from        | action    | caller |
      | PROVIDER | ACTIVE/NONE | TERMINATE | reader |
      | PROVIDER | ACTIVE/NONE | TERMINATE | norole |

  @D22 @D27 @negative
  Scenario Outline: A required reason that is missing, empty or blank is refused with 400 and nothing changes
    Given a "<side>" usage contract "A" in the state "<from>"
    And the stub journals are cleared
    When "writer" performs the action "<action>" with the reason "<reason>" on "A"
    Then the response is a problem with status 400 and type "badRequest"
    And the problem names the invalid field "reason"
    And the usage contract "A" is unchanged in the state "<from>"
    And the counter-party stub received no lifecycle message for "A"

    @AC_SIMPL-31053_AC4
    Examples: request revocation
      | side     | from        | action             | reason  |
      | PROVIDER | ACTIVE/NONE | REQUEST_REVOCATION | <none>  |
      | PROVIDER | ACTIVE/NONE | REQUEST_REVOCATION | <empty> |
      | CONSUMER | ACTIVE/NONE | REQUEST_REVOCATION | <blank> |

    @AC_SIMPL-31076_AC6
    Examples: reject a revocation request
      | side     | from                      | action            | reason  |
      | PROVIDER | ACTIVE/REVOCATION_PENDING | REJECT_REVOCATION | <none>  |
      | CONSUMER | ACTIVE/REVOCATION_PENDING | REJECT_REVOCATION | <blank> |

    @AC_SIMPL-31115_AC4
    Examples: suspend
      | side     | from        | action  | reason  |
      | PROVIDER | ACTIVE/NONE | SUSPEND | <none>  |
      | PROVIDER | ACTIVE/NONE | SUSPEND | <empty> |
      | PROVIDER | ACTIVE/NONE | SUSPEND | <blank> |

    @AC_SIMPL-31116_AC4
    Examples: request reactivation
      | side     | from           | action               | reason  |
      | CONSUMER | SUSPENDED/NONE | REQUEST_REACTIVATION | <none>  |
      | CONSUMER | SUSPENDED/NONE | REQUEST_REACTIVATION | <blank> |

    @AC_SIMPL-31118_AC4
    Examples: terminate
      | side     | from        | action    | reason  |
      | PROVIDER | ACTIVE/NONE | TERMINATE | <none>  |
      | PROVIDER | ACTIVE/NONE | TERMINATE | <empty> |

    @D31 @NFR-04
    Examples: a reason above 1000 characters
      | side     | from        | action  | reason       |
      | PROVIDER | ACTIVE/NONE | SUSPEND | {long:1001}  |

  @D22 @D31 @NFR-04
  Scenario: A reason of exactly 1000 characters is accepted
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    When "writer" performs the action "SUSPEND" with the reason "{long:1000}" on "A"
    Then the response status is 200
    And the response field "lastRequest.reason" matches "^x{1000}$"

  @D22 @D7
  Scenario: A reason is optional for accepting a revocation and for reactivating
    Given a "PROVIDER" usage contract "A" in the state "SUSPENDED/NONE"
    When "writer" performs the action "REACTIVATE" with the reason "<none>" on "A"
    Then the response status is 200

  @D30 @D22
  Scenario: A reason is plain text stored as given
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    When "writer" performs the action "SUSPEND" with the reason "<script>alert(1)</script> & more" on "A"
    Then the response status is 200
    And the response field "lastRequest.reason" equals "<script>alert(1)</script> & more"

  @D30 @D22 @negative
  Scenario: A reason with a control character is refused
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    When I send the JSON body {"action": "SUSPEND", "reason": "bad\u0007reason"} with "POST /usageContracts/{A.neg}/actions" to the service "cm" as "writer"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is unchanged in the state "ACTIVE/NONE"

  @D22 @D27 @negative
  Scenario Outline: An invalid action request is refused with 400 and nothing changes
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    When I send the JSON body <body> with "POST /usageContracts/{A.neg}/actions" to the service "cm" as "writer"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is unchanged in the state "ACTIVE/NONE"

    Examples:
      | body                                                  |
      | {"action": "NOT_AN_ACTION", "reason": "x"}            |
      | {"reason": "x"}                                       |
      | {"action": 5, "reason": "x"}                          |
      | {"action": "suspend", "reason": "x"}                  |
      | {"action": "SUSPEND", "reason": 5}                    |
      | {"action": "SUSPEND", "reason": "x", "extra": true}   |
      | {}                                                    |

  @D22 @D7 @negative
  Scenario: A Consumer cannot terminate and the Provider's lifecycle is not changed by a failed call
    Given a "CONSUMER" usage contract "A" in the state "ACTIVE/NONE"
    When "writer" performs the action "TERMINATE" with the reason "x" on "A"
    Then the response is a problem with status 409 and type "conflict"

  @D22 @D36
  Scenario Outline: The connector reads the lifecycle status of the agreement
    Given a "PROVIDER" usage contract "A" in the state "<from>"
    Then the connector reads the lifecycle status of "A" as "<life>"

    Examples:
      | from                           | life       |
      | ACTIVE/NONE                    | ACTIVE     |
      | SUSPENDED/NONE                 | SUSPENDED  |
      | ACTIVE/REVOCATION_REQUESTED    | ACTIVE     |
      | REVOKED/NONE                   | REVOKED    |
      | TERMINATED/NONE                | TERMINATED |

  @D22 @D44 @negative
  Scenario Outline: An inbound lifecycle message from the wrong sender or role is refused with 403
    Given a "<side>" usage contract "A" in the state "<from>"
    When a message from "<sender>" brings the action "<action>" with the reason "x" for "A"
    Then the response is a problem with status 403 and type "forbidden"
    And the usage contract "A" is unchanged in the state "<from>"

    Examples:
      | side     | from           | sender                | action               |
      | PROVIDER | ACTIVE/NONE    | {A.cons}              | SUSPEND              |
      | PROVIDER | SUSPENDED/NONE | {A.cons}              | REACTIVATE           |
      | PROVIDER | ACTIVE/NONE    | {A.cons}              | TERMINATE            |
      | CONSUMER | SUSPENDED/NONE | {A.prov}              | REQUEST_REACTIVATION |
      | PROVIDER | ACTIVE/NONE    | someone-else-{run}    | REQUEST_REVOCATION   |
      | CONSUMER | ACTIVE/NONE    | someone-else-{run}    | SUSPEND              |
      | CONSUMER | ACTIVE/NONE    | {A.cons}              | SUSPEND              |

  @D22 @D44 @D28 @negative
  Scenario Outline: An invalid inbound lifecycle message is refused with 400 and nothing changes
    Given a "CONSUMER" usage contract "A" in the state "ACTIVE/NONE"
    When I send the JSON body <body> with "POST /usageContracts/{A.neg}/lifecycleMessages" to the service "cm" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is unchanged in the state "ACTIVE/NONE"

    Examples:
      | body                                                                                                                  |
      | {"messageId": "11111111-1111-4111-8111-111111111111", "action": "SUSPEND", "reason": "x", "occurredAt": "2026-12-18T10:00:00Z"} |
      | {"messageId": "not-a-uuid", "action": "SUSPEND", "reason": "x", "occurredAt": "2026-12-18T10:00:00Z", "senderId": "x"} |
      | {"messageId": "11111111-1111-4111-8111-111111111111", "action": "NOPE", "reason": "x", "occurredAt": "2026-12-18T10:00:00Z", "senderId": "x"} |
      | {"messageId": "11111111-1111-4111-8111-111111111111", "action": "SUSPEND", "reason": "x", "occurredAt": "yesterday", "senderId": "x"} |

  @D22 @D28 @negative
  Scenario: An inbound lifecycle message for an unknown usage contract answers 404
    Given an unused "CONSUMER" usage contract "A"
    When the counter-party sends the action "SUSPEND" with the reason "x" for "A"
    Then the response is a problem with status 404 and type "notFound"

  @D22 @D28 @negative
  Scenario: An inbound lifecycle message that D7 does not allow answers 409
    Given a "CONSUMER" usage contract "A" in the state "REVOKED/NONE"
    When the counter-party sends the action "SUSPEND" with the reason "x" for "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" is unchanged in the state "REVOKED/NONE"

  @D22 @D43 @MSV-04
  Scenario: A repeated message id answers 200 and changes nothing
    Given a "CONSUMER" usage contract "A" in the state "ACTIVE/NONE"
    When the counter-party sends the action "SUSPEND" for "A" with the message id "{uuid}"
    Then the response status is 200
    And the usage contract "A" is unchanged in the state "SUSPENDED/NONE"
    When the counter-party repeats the last message for "A"
    Then the response status is 200
    And the response field "lifecycleStatus" equals "SUSPENDED"
    And the usage contract "A" is unchanged in the state "SUSPENDED/NONE"

  @D22 @D43 @negative
  Scenario: The same action with a new message id is a new message and is refused when D7 forbids it
    Given a "CONSUMER" usage contract "A" in the state "ACTIVE/NONE"
    When the counter-party sends the action "SUSPEND" with the reason "x" for "A"
    And the counter-party sends the action "SUSPEND" with the reason "x" for "A"
    Then the response is a problem with status 409 and type "conflict"

  @D45 @D22
  Scenario: Lifecycle changes are user-driven only: no automatic suspension follows a signed contract
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    When I wait 6 seconds
    Then the usage contract "A" is unchanged in the state "ACTIVE/NONE"
    And the counter-party stub received no lifecycle message for "A"
