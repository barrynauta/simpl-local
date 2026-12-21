Feature: Overview and details of usage contracts

  @AC_SIMPL-30959_AC1 @D21 @D5
  Scenario: The overview shows each usage contract with the listed fields
    Given a Consumer usage contract that is "active"
    When the reader lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the list holds exactly this negotiation
    And the only list item shows
      | contractNegotiationId | {cn}           |
      | resourceDescriptionId | {asset}        |
      | resourceName          | {resourceName} |
      | consumerName          | {consumerName} |
      | providerName          | {providerName} |
      | lifecycleStatus       | ACTIVE         |
      | processStatus         | NONE           |
      | expirationDate        | <date>         |
    And the usage contract shows
      | expirationDate | <date> |

  @AC_SIMPL-30959_AC1 @D21
  Scenario: A usage contract that is still being established is listed
    Given a Consumer usage contract that is "offered"
    When the writer lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the list holds exactly this negotiation
    And the only list item shows
      | lifecycleStatus | PENDING |

  @AC_SIMPL-30959_AC1 @D21
  Scenario Outline: Each filter finds the usage contract
    Given a Consumer usage contract that is "offered"
    When the writer lists usage contracts with
      | contractNegotiationId | {cn}    |
      | <name>                | <value> |
    Then the list holds exactly this negotiation

    Examples:
      | name            | value          |
      | resourceName    | DATA {uid}     |
      | providerName    | org {uid}      |
      | lifecycleStatus | PENDING        |
      | processStatus   | NONE           |

  @AC_SIMPL-30959_AC1 @D21
  Scenario Outline: The name filters are contains and ignore case on their own
    Given a Consumer usage contract that is "offered"
    When the writer lists usage contracts filtered on "<name>" with value "<value>"
    Then the list holds exactly this negotiation

    Examples:
      | name         | value      |
      | resourceName | data {uid} |
      | providerName | ORG {uid}  |

  @AC_SIMPL-30959_AC1 @D21 @negative
  Scenario: Filters are combined with AND
    Given a Consumer usage contract that is "offered"
    When the writer lists usage contracts with
      | contractNegotiationId | {cn}   |
      | lifecycleStatus       | ACTIVE |
    Then the list is empty

  @AC_SIMPL-30959_AC1 @D21 @negative
  Scenario: The process status filter leaves out other process statuses
    Given a Consumer usage contract that is "offered"
    When the writer lists usage contracts with
      | contractNegotiationId | {cn}     |
      | processStatus         | ACCEPTED |
    Then the list is empty

  @AC_SIMPL-30959_AC1 @D21 @D31
  Scenario: The second page of the overview holds the next usage contract
    Given two offered usage contracts whose resource names share a tag
    Then pages 0 and 1 of size 1 of the overview filtered on the tag hold one of the two each

  @AC_SIMPL-30959_AC2 @D21
  Scenario: A filter without a match gives an empty overview
    When the writer lists usage contracts filtered on "resourceName" with value "nothing-{uid}"
    Then the list is empty

  @AC_SIMPL-30959_AC1 @D21 @D31 @NFR-05
  Scenario: The overview is paged and sorted by last update
    Given a Consumer usage contract that is "offered"
    When the writer lists usage contracts with
      | size | 100 |
    Then the list has page 0 of size 100 with at most that many items
    And the list is sorted by last update, newest first
    When the writer lists usage contracts with
      | page | 0 |
      | size | 1 |
    Then the list has page 0 of size 1 with at most that many items

  @D21 @D31 @D36 @NFR-04 @negative
  Scenario Outline: An invalid query parameter gives 400
    When the writer lists usage contracts with
      | <name> | <value> |
    Then the response is a problem 400 "badRequest"

    Examples:
      | name            | value   |
      | size            | 101     |
      | size            | 0       |
      | size            | abc     |
      | page            | -1      |
      | lifecycleStatus | active  |
      | processStatus   | PENDING |
      | surprise        | 1       |

  @AC_SIMPL-30959_AC3 @D26 @negative
  Scenario Outline: A user without the role cannot read the overview
    When <actor> calls operation "list"
    Then the response is a problem <status> "<type>"

    Examples:
      | actor                             | status | type         |
      | a caller without credentials      | 401    | unauthorized |
      | a caller with a tampered token    | 401    | unauthorized |
      | a caller with a garbage token     | 401    | unauthorized |
      | the connector                     | 401    | unauthorized |
      | the user without a role           | 403    | forbidden    |

  @AC_SIMPL-30960_AC1 @D21 @D26
  Scenario: The details show the selected usage contract and lead back to the overview
    Given a Consumer usage contract that is "offered"
    When the reader calls operation "details"
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "resourceDescriptionId" is "{asset}"
    And the response field "resourceName" is "{resourceName}"
    And the response field "consumerName" is "{consumerName}"
    And the response field "providerName" is "{providerName}"
    And the response field "lifecycleStatus" is "PENDING"
    And the response field "processStatus" is "NONE"
    When the reader calls operation "ui-get"
    Then the response field "humanReadable" is "{html}"
    When the reader calls operation "list"
    Then the response status is 200

  @AC_SIMPL-30960_AC1 @D21 @negative
  Scenario: Unknown details give 404
    Given a new negotiation
    When the writer calls operation "details"
    Then the response is a problem 404 "notFound"

  @D36 @D31
  Scenario: The offer list of the Contract UI backend is paged
    Given a Consumer usage contract that is "offered"
    When the writer asks the Contract UI backend for offers with "page=0&size=1"
    Then the list has page 0 of size 1 with at most that many items

  @D36 @D31 @negative
  Scenario Outline: An invalid offer list parameter gives 400
    When the writer asks the Contract UI backend for offers with "<query>"
    Then the response is a problem 400 "badRequest"

    Examples:
      | query      |
      | size=101   |
      | size=0     |
      | page=-1    |
      | surprise=1 |
