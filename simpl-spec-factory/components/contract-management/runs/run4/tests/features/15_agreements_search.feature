Feature: Billing read of active usage contracts (POST /agreements/search)
  Decision D46: Provider-side usage contracts that are active in the sense of D11, filtered by exact match,
  paged, sorted by contractAgreementId ascending.

  @D46 @D11 @BLG-col-paging
  Scenario: Only active Provider-side usage contracts are returned, with paging fields
    Given a Provider-side usage contract "A" in state "ACTIVE/NONE"
    And a second Provider-side contract "B" sharing consumer and resource with "A" in state "UNUSED"
    And a Provider-side usage contract "C" in state "CREATED"
    When the connector searches the active agreements with the body {"providerId": "{A.prov}"} and the query "<none>"
    Then the response status is 200
    And the response field "page" equals "0"
    And the response field "size" equals "20"
    And the response field "totalItems" equals "1"
    And the response field "items.0.contractAgreementId" equals "{A.agr}"
    And the response field "items.0.consumerId" equals "{A.cons}"

  @D46 @D11
  Scenario: A suspended usage contract is still active in the sense of D11
    Given a Provider-side usage contract "A" in state "SUSPENDED/NONE"
    When the connector searches the active agreements with the body {"providerId": "{A.prov}"} and the query "<none>"
    Then the response field "totalItems" equals "1"

  @D46 @D11
  Scenario Outline: A usage contract that is not active is not returned
    Given a Provider-side usage contract "A" in state "<state>"
    When the connector searches the active agreements with the body {"providerId": "{A.prov}"} and the query "<none>"
    Then the response status is 200
    And the response field "totalItems" equals "0"
    And the response field "items" has 0 items

    Examples:
      | state           |
      | CREATED         |
      | SIGNED          |
      | TERMINATED      |
      | REVOKED/NONE    |
      | TERMINATED/NONE |

  @D46
  Scenario Outline: The search filters by exact match and combines the filters
    Given a Provider-side usage contract "A" in state "ACTIVE/NONE"
    When the connector searches the active agreements with the body <body> and the query "<none>"
    Then the response status is 200
    And the response field "totalItems" equals "<total>"

    Examples:
      | body                                                          | total |
      | {"assetId": "{A.asset}"}                                      | 1     |
      | {"consumerId": "{A.cons}"}                                    | 1     |
      | {"contractDefinitionId": "{A.defn}"}                          | 1     |
      | {"providerId": "{A.prov}", "consumerId": "{A.cons}"}          | 1     |
      | {"providerId": "{A.prov}", "consumerId": "other-{run}"}       | 0     |
      | {"assetId": "{A.asset}-x"}                                    | 0     |

  @D46
  Scenario: The items are sorted by contractAgreementId ascending and paged
    Given a Provider-side usage contract "A" in state "ACTIVE/NONE"
    And another Provider-side contract "B" of the provider of "A" in state "ACTIVE"
    When the connector searches the active agreements with the body {"providerId": "{A.prov}"} and the query "size=1&page=0"
    Then the response field "totalItems" equals "2"
    And the response field "items" has 1 items
    When the connector searches the active agreements with the body {"providerId": "{A.prov}"} and the query "size=20"
    Then the response field "items" has 2 items
    And the agreement items are sorted by contractAgreementId ascending

  @D46 @D31 @NFR-04 @negative
  Scenario Outline: An invalid paging value or an unknown field is refused with 400
    When the connector searches the active agreements with the body <body> and the query "<query>"
    Then the response is a problem with status 400 and type "badRequest"

    Examples:
      | body                      | query     |
      | {}                        | size=0    |
      | {}                        | size=101  |
      | {}                        | page=-1   |
      | {}                        | size=x    |
      | {"unknown": "x"}          | <none>    |
      | {"consumerId": 5}         | <none>    |

  @D46
  Scenario: An empty body lists all active usage contracts
    When the connector searches the active agreements with the body {} and the query "size=5"
    Then the response status is 200
    And the response field "size" equals "5"
    And the response field "totalItems" is at least 0
