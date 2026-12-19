Feature: Inbound lifecycle messages and convergence of the two parties

  @D22 @D44
  Scenario: A repeated message id changes nothing and answers 200
    Given a Provider usage contract that is "active"
    When the counter-party sends "REQUEST_REVOCATION" as message "one"
    Then the response status is 200
    And the response field "processStatus" is "REVOCATION_PENDING"
    When the counter-party sends "REQUEST_REVOCATION" as message "one"
    Then the response status is 200
    And the response field "processStatus" is "REVOCATION_PENDING"

  @D22 @D7 @negative
  Scenario: A message that the state does not allow gives 409
    Given a Consumer usage contract that is "active"
    When the counter-party sends "REACTIVATE"
    Then the response is a problem 409 "conflict"

  @D22 @negative
  Scenario: A message for an unknown negotiation gives 404
    Given a new negotiation
    When the counter-party sends "SUSPEND"
    Then the response is a problem 404 "notFound"

  @D44 @negative
  Scenario: A sender that is not the counter-party is refused
    Given a Consumer usage contract that is "active"
    When a participant that is not the counter-party sends "SUSPEND"
    Then the response is a problem 403 "forbidden"
    And the usage contract shows
      | lifecycleStatus | ACTIVE |

  @D44 @negative
  Scenario Outline: The sender role must be allowed to take the action
    Given a <side> usage contract that is "<state>"
    When the counter-party sends "<action>"
    Then the response is a problem 403 "forbidden"

    Examples:
      | side     | state     | action               |
      | Provider | active    | SUSPEND              |
      | Provider | suspended | REACTIVATE           |
      | Provider | active    | TERMINATE            |
      | Consumer | suspended | REQUEST_REACTIVATION |

  @D44 @negative
  Scenario: A message without a sender gives 400
    Given a Provider usage contract that is "active"
    When the connector calls operation "message" with changes
      | field    | value    |
      | senderId | <remove> |
    Then the response is a problem 400 "badRequest"
    And the problem names the field "senderId"

  @D43 @D22 @D32 @D59 @D62 @serial
  Scenario: A repeat after a failure sends the same message id and the parties converge
    Given a Provider usage contract that is "active"
    And the neighbour "counterparty" is in mode "FAIL_500"
    When the writer performs the action "SUSPEND" with reason "Because"
    Then the response is a problem 500 "internalServerError"
    When the neighbour "counterparty" works again
    And the writer performs the action "SUSPEND" with reason "Because"
    Then the response status is 200
    And the response field "lifecycleStatus" is "SUSPENDED"
    And the counter-party received "SUSPEND" twice with the same version 5 message id

  @D55
  Scenario: A date with another offset is accepted and answered in UTC
    Given a Provider usage contract that is "active"
    When the counter-party sends "REQUEST_REVOCATION" dated with an offset
    Then the response status is 200
    And the response field "lastRequest.requestedDate" is a UTC date-time
