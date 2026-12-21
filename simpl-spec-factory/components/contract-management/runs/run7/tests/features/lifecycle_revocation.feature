Feature: Revocation of a usage contract

  @AC_SIMPL-31053_AC1 @D21 @D7
  Scenario Outline: An active usage contract can be asked to be revoked
    Given a <side> usage contract that is "active"
    Then the writer is offered "REQUEST_REVOCATION"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC2 @D7 @D21
  Scenario Outline: Revocation is not offered for a usage contract that is not active
    Given a <side> usage contract that is "<state>"
    Then the writer is not offered "REQUEST_REVOCATION"
    When the writer performs the action "REQUEST_REVOCATION" with reason "No longer needed"
    Then the response is a problem 409 "conflict"
    And the counter-party has received no "REQUEST_REVOCATION"

    Examples:
      | side     | state                |
      | Provider | created              |
      | Provider | suspended            |
      | Provider | revoked              |
      | Provider | terminated           |
      | Consumer | offered              |
      | Consumer | revocation-pending   |
      | Consumer | revocation-requested |

  @AC_SIMPL-31053_AC3 @D22 @D7 @D44
  Scenario Outline: A revocation request with a reason is recorded and forwarded
    Given a <side> usage contract that is "active"
    When the writer performs the action "REQUEST_REVOCATION" with reason "No longer needed {uid}"
    Then the response status is 200
    And the response field "processStatus" is "REVOCATION_REQUESTED"
    And the response field "lifecycleStatus" is "ACTIVE"
    And the response field "lastRequest.action" is "REQUEST_REVOCATION"
    And the response field "lastRequest.reason" is "No longer needed {uid}"
    And the response field "lastRequest.requestedBy" is "SELF"
    And the response field "lastRequest.requestedDate" is a UTC date-time
    And the counter-party has received "REQUEST_REVOCATION" with reason "No longer needed {uid}"

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC4 @D22 @D31 @D30 @negative
  Scenario Outline: A missing or invalid reason changes nothing
    Given a Provider usage contract that is "active"
    When the writer calls operation "action" with changes
      | field  | value    |
      | action | REQUEST_REVOCATION |
      | reason | <reason> |
    Then the response is a problem 400 "badRequest"
    And the problem names the field "reason"
    And the usage contract shows
      | lifecycleStatus | ACTIVE |
      | processStatus   | NONE   |
    And the counter-party has received no "REQUEST_REVOCATION"

    Examples:
      | reason        |
      | <remove>      |
      | <json:"">     |
      | <json:"   ">  |
      | <repeat:1001> |
      | bad\u0007text |

  @D30 @D31
  Scenario Outline: A reason is stored as given
    Given a Provider usage contract that is "active"
    When the writer performs the action "REQUEST_REVOCATION" with reason "<reason>"
    Then the response status is 200
    And the response field "lastRequest.reason" is "<stored>"

    Examples:
      | reason               | stored               |
      | <b>not</b> & 'quoted' | <b>not</b> & 'quoted' |

  @D31 @NFR-04
  Scenario: A reason of 1000 characters is accepted
    Given a Provider usage contract that is "active"
    When the writer performs the action "REQUEST_REVOCATION" with reason "<repeat:1000>"
    Then the response status is 200

  @AC_SIMPL-31053_AC5 @D22 @D7 @D5
  Scenario Outline: The counter-party sees a pending revocation
    Given a <side> usage contract that is "active"
    When the counter-party sends "REQUEST_REVOCATION"
    Then the response status is 200
    When the reader lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the only list item shows
      | lifecycleStatus | ACTIVE             |
      | processStatus   | REVOCATION_PENDING |
    And the usage contract shows
      | lastRequest.requestedBy | COUNTERPARTY |

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31053_AC6 @AC_SIMPL-31076_AC8 @D22 @D32 @D33 @serial @negative
  Scenario Outline: A technical failure shows an error and changes nothing
    Given a Provider usage contract that is "<state>"
    And the neighbour "counterparty" is in mode "UNAVAILABLE"
    When the writer performs the action "<action>" with reason "Because"
    Then the response is a problem 500 "internalServerError"
    And the usage contract shows
      | lifecycleStatus | ACTIVE    |
      | processStatus   | <process> |

    Examples:
      | state              | action              | process            |
      | active             | REQUEST_REVOCATION  | NONE               |
      | revocation-pending | ACCEPT_REVOCATION   | REVOCATION_PENDING |
      | revocation-pending | REJECT_REVOCATION   | REVOCATION_PENDING |

  @AC_SIMPL-31053_AC7 @AC_SIMPL-31076_AC9 @D26 @negative
  Scenario Outline: A user without the right role cannot act
    Given a Provider usage contract that is "<state>"
    Then the available actions for the reader are "none"
    When the user without a role performs the action "<action>" with reason "Because"
    Then the response is a problem 403 "forbidden"
    When the reader performs the action "<action>" with reason "Because"
    Then the response is a problem 403 "forbidden"
    And the counter-party has received no "<action>"

    Examples:
      | state              | action             |
      | active             | REQUEST_REVOCATION |
      | revocation-pending | ACCEPT_REVOCATION  |

  @AC_SIMPL-31076_AC1 @D21 @D7
  Scenario Outline: A pending revocation can be answered
    Given a <side> usage contract that is "revocation-pending"
    Then the writer is offered "ACCEPT_REVOCATION, REJECT_REVOCATION"
    And the usage contract shows
      | lastRequest.reason | Setup reason |

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31076_AC2 @D22 @D7
  Scenario Outline: Accepting a revocation revokes and tells the counter-party
    Given a <side> usage contract that is "revocation-pending"
    When the writer performs the action "ACCEPT_REVOCATION" without a reason
    Then the response status is 200
    And the response field "lifecycleStatus" is "REVOKED"
    And the response field "processStatus" is "NONE"
    And the counter-party has received "ACCEPT_REVOCATION" with reason ""

    Examples:
      | side     |
      | Provider |
      | Consumer |

  @AC_SIMPL-31076_AC3 @D22 @D7
  Scenario: Rejecting a revocation keeps the usage contract active
    Given a Consumer usage contract that is "revocation-pending"
    When the writer performs the action "REJECT_REVOCATION" with reason "Still needed {uid}"
    Then the response status is 200
    And the response field "lifecycleStatus" is "ACTIVE"
    And the response field "processStatus" is "NONE"
    And the counter-party has received "REJECT_REVOCATION" with reason "Still needed {uid}"

  @AC_SIMPL-31076_AC4 @AC_SIMPL-31076_AC5 @D22 @D7
  Scenario Outline: The requester sees the answer of the counter-party
    Given a Consumer usage contract that is "revocation-requested"
    When the counter-party sends "<answer>"
    Then the response status is 200
    When the reader lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the only list item shows
      | lifecycleStatus | <status> |
      | processStatus   | NONE     |

    Examples:
      | answer            | status  |
      | ACCEPT_REVOCATION | REVOKED |
      | REJECT_REVOCATION | ACTIVE  |

  @AC_SIMPL-31076_AC6 @D22 @negative
  Scenario: A rejection without a reason changes nothing
    Given a Provider usage contract that is "revocation-pending"
    When the writer performs the action "REJECT_REVOCATION" without a reason
    Then the response is a problem 400 "badRequest"
    And the usage contract shows
      | processStatus | REVOCATION_PENDING |

  @AC_SIMPL-31076_AC7 @D7 @negative
  Scenario Outline: There is nothing to answer unless a revocation is pending
    Given a <side> usage contract that is "<state>"
    Then the writer is not offered "ACCEPT_REVOCATION, REJECT_REVOCATION"
    When the writer performs the action "ACCEPT_REVOCATION" without a reason
    Then the response is a problem 409 "conflict"

    Examples:
      | side     | state                |
      | Provider | active               |
      | Provider | suspended            |
      | Consumer | revocation-requested |
      | Consumer | revoked              |
