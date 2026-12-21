Feature: Overview and details of usage contracts (SIMPL-30959, SIMPL-30960)

  @AC_SIMPL-30959_AC1 @D21 @D5
  Scenario: The overview carries the decided columns
    Given a Consumer-side usage contract "active"
    When reader calls "list" with the query "contractNegotiationId={cn}"
    Then the response status is 200
    And the list holds exactly this usage contract
    And the listed usage contract has its identity, names, statuses and expiration date

  @AC_SIMPL-30959_AC1 @D21 @D5
  Scenario: Establishing and Provider-side usage contracts are listed
    Given a Provider-side usage contract "created"
    When reader calls "list" with the query "contractNegotiationId={cn}"
    Then the list holds exactly this usage contract
    And the listed usage contract has lifecycleStatus "PENDING" and processStatus "NONE"

  @AC_SIMPL-30959_AC1 @D21
  Scenario Outline: A single filter finds the usage contract
    Given a Consumer-side usage contract "created"
    When reader calls "list" with the query "<query>"
    Then the response status is 200
    And the list includes this usage contract

    Examples:
      | query                                 |
      | resourceName={resource-upper}         |
      | resourceName={resource-part}          |
      | providerName={providername-part}      |
      | lifecycleStatus=PENDING&size=100      |
      | processStatus=NONE&size=100           |

  @AC_SIMPL-30959_AC1 @D21
  Scenario: Filters are combined with AND
    Given a Consumer-side usage contract "created"
    When reader calls "list" with the query "resourceName={resource-part}&providerName={providername-part}&lifecycleStatus=PENDING&processStatus=NONE&contractNegotiationId={cn}"
    Then the list holds exactly this usage contract
    When reader calls "list" with the query "contractNegotiationId={cn}&lifecycleStatus=ACTIVE"
    Then the list is empty
    When reader calls "list" with the query "contractNegotiationId={cn}&processStatus=ACCEPTED"
    Then the list is empty

  @AC_SIMPL-30959_AC1 @D21 @D31
  Scenario: The list is paged and sorted by the last change
    Given three Consumer-side usage contracts from one Provider
    When reader lists them with page 0 and size 2
    Then the page has 2 items, 3 in total, newest change first
    When reader lists them with page 1 and size 2
    Then the page has 1 items, 3 in total, newest change first

  @AC_SIMPL-30959_AC2 @D21
  Scenario: No matching usage contract gives an empty table
    When reader calls "list" with the query "resourceName=no-such-resource-{uid}"
    Then the response status is 200
    And the list is empty

  @D31 @D21 @Q3 @NFR-04 @negative @AC_SIMPL-30959_AC1
  Scenario Outline: An invalid query is refused
    When reader calls "list" with the query "<query>"
    Then the response is the problem 400

    Examples:
      | query                    |
      | size=101                 |
      | size=0                   |
      | page=-1                  |
      | size=abc                 |
      | lifecycleStatus=Pending2 |
      | processStatus=WRONG      |
      | unknown=1                |

  @D31 @D21 @NFR-04 @AC_SIMPL-30959_AC1
  Scenario: The largest page is allowed
    When reader calls "list" with the query "size=100"
    Then the response status is 200

  @AC_SIMPL-30959_AC3 @D26 @E2 @negative
  Scenario Outline: A caller without the right cannot open the overview
    When <caller> calls "list"
    Then the response is the problem <status>

    Examples:
      | caller         | status |
      | no token       | 401    |
      | tampered token | 401    |
      | norole         | 403    |

  @AC_SIMPL-30960_AC1 @D21 @D55
  Scenario: The details carry the data and the human readable version
    Given a Consumer-side usage contract "created"
    When reader calls "details"
    Then the response status is 200
    And the listed usage contract has its identity, names, statuses and no expiration date
    When reader calls "ui offer get"
    Then the response field "humanReadable" is "{html}"

  @AC_SIMPL-30960_AC1 @D21 @D26 @negative
  Scenario Outline: The details need a role
    Given a Consumer-side usage contract "created"
    When <caller> calls "details"
    Then the response is the problem <status>

    Examples:
      | caller   | status |
      | norole   | 403    |
      | no token | 401    |

  @D21 @AC_SIMPL-30960_AC1 @negative
  Scenario: Details of an unknown usage contract
    Given a new negotiation on the Consumer side
    When reader calls "details"
    Then the response is the problem 404

  @D36 @D9 @AC_SIMPL-30959_AC1
  Scenario: The UI backend list is paged
    Given a Consumer-side usage contract "created"
    When reader calls "ui offer list" with the query "page=0&size=100"
    Then the response status is 200
    And the response is a page of UI offers

  @D36 @D31 @negative
  Scenario Outline: An invalid UI backend page is refused
    When reader calls "ui offer list" with the query "<query>"
    Then the response is the problem 400

    Examples:
      | query     |
      | size=101  |
      | size=0    |
      | other=1   |

  @D26 @D36 @negative
  Scenario Outline: The UI backend reading operations need a role
    Given a Consumer-side usage contract "created"
    When <caller> calls "<operation>"
    Then the response is the problem <status>

    Examples:
      | caller           | operation     | status |
      | no token         | ui offer list | 401    |
      | norole           | ui offer list | 403    |
      | no token         | ui offer get  | 401    |
      | norole           | ui offer get  | 403    |
      | contract-manager | ui offer list | 401    |

  @D14 @D36 @negative
  Scenario: An unknown UI backend offer
    Given a new negotiation on the Consumer side
    When reader calls "ui offer get"
    Then the response is the problem 404

  @D46 @D57
  Scenario: Billing reads the active Provider-side usage contracts
    Given a Provider-side usage contract "active"
    When connector calls "agreements search"
    Then the response status is 200
    And the agreements search page holds exactly this usage contract

  @D46 @D11
  Scenario Outline: Billing reads suspended but not ended or pending usage contracts
    Given a Provider-side usage contract "<state>"
    When connector calls "agreements search"
    Then the agreements search page has <count> items

    Examples:
      | state                 | count |
      | suspended             | 1     |
      | revoked               | 0     |
      | awaiting confirmation | 0     |

  @D46 @D57 @D31
  Scenario: The agreements search is paged, sorted and filtered
    Given three active Provider-side usage contracts for one Consumer
    Then the agreements search pages of size 2 hold them in ascending agreement id order
    And the agreements search filters are exact and combined with AND

  @D46 @negative
  Scenario: Billing does not read Consumer-side usage contracts
    Given a Consumer-side usage contract "active"
    When connector calls "agreements search"
    Then the agreements search page has 0 items

  @D46 @D31 @negative
  Scenario Outline: An invalid agreements search
    When connector calls "agreements search" with the query "<query>"
    Then the response is the problem 400

    Examples:
      | query    |
      | size=101 |
      | size=0   |
      | foo=1    |

  @D46 @negative
  Scenario: An unknown body field in the agreements search
    When connector calls "agreements search" with the body field "color" set to "red"
    Then the response is the problem 400
