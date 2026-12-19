Feature: Reading usage contracts for the connector and for billing

  @D46 @D11
  Scenario Outline: The agreement search finds active Provider-side usage contracts
    Given a Provider usage contract that is "<state>"
    When billing searches agreements of this negotiation by "<filters>"
    Then billing finds exactly this agreement

    Examples:
      | state     | filters                                            |
      | active    | consumerId                                         |
      | active    | assetId, providerId, consumerId, contractDefinitionId |
      | suspended | consumerId                                         |

  @D46 @negative
  Scenario Outline: Every filter of the agreement search must match
    Given a Provider usage contract that is "active"
    When billing searches by the matching consumerId and a wrong "<filter>"
    Then billing finds nothing

    Examples:
      | filter               |
      | assetId              |
      | providerId           |
      | contractDefinitionId |

  @D46 @D31
  Scenario: The second page of the agreement search holds the next agreement
    Given two active Provider usage contracts of the same Consumer
    Then pages 0 and 1 of size 1 of the agreement search hold one of the two each in order

  @D46 @negative
  Scenario Outline: The agreement search leaves out usage contracts that are not active
    Given a <side> usage contract that is "<state>"
    When billing searches agreements of this negotiation by "consumerId"
    Then billing finds nothing

    Examples:
      | side     | state      |
      | Provider | created    |
      | Provider | signed     |
      | Provider | revoked    |
      | Provider | terminated |
      | Consumer | active     |

  @D46 @D31 @NFR-05
  Scenario: The agreement search is paged and sorted
    Given a Provider usage contract that is "active"
    When billing searches all agreements with "page=0&size=100"
    Then the list has page 0 of size 100 with at most that many items
    And the agreements are sorted by agreement id

  @D46 @D31 @negative
  Scenario Outline: Invalid paging gives 400
    When billing searches all agreements with "<query>"
    Then the response is a problem 400 "badRequest"

    Examples:
      | query      |
      | size=101   |
      | size=0     |
      | surprise=1 |

  @D46 @negative
  Scenario: An unknown field in the agreement search gives 400
    When the connector calls operation "billing-search" with changes
      | field   | value |
      | unknown | x     |
    Then the response is a problem 400 "badRequest"

  @D22 @D55 @D10
  Scenario: The agreement data carries the status, the lifecycle status and UTC dates
    Given a Provider usage contract that is "active"
    When the connector calls operation "agreement"
    Then the response status is 200
    And the response field "contractAgreementId" is "{agr}"
    And the response field "contractDefinitionId" is "{def}"
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "assetId" is "{asset}"
    And the response field "providerId" is "{provider}"
    And the response field "consumerId" is "{consumer}"
    And the response field "status" is "FINALIZED"
    And the response field "lifecycleStatus" is "ACTIVE"
    And the response field "providerSignatureDate" is a UTC date-time

  @D36 @negative
  Scenario: An unknown agreement gives 404
    Given a new negotiation
    When the connector calls operation "agreement"
    Then the response is a problem 404 "notFound"

  @D36 @negative
  Scenario: An agreement id that is not a UUID gives 400
    When the connector sends "GET" to "/agreements/not-a-uuid"
    Then the response is a problem 400 "badRequest"
