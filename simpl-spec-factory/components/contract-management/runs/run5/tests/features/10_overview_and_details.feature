Feature: Overview and details of usage contracts
  SIMPL-30959, SIMPL-30960 and decision D21: GET /usageContracts (filters, paging) and
  GET /usageContracts/{contractNegotiationId} with availableActions, and the UI backend offer list.

  @AC_SIMPL-30959_AC1 @D21 @D55 @BLG-col-paging
  Scenario: The overview lists the usage contracts of both sides with their statuses
    Given a Provider-side usage contract "P" in state "CREATED"
    And a Consumer-side usage contract "C" in state "CREATED"
    When "reader" lists usage contracts with the query "contractNegotiationId={P.neg}"
    Then the response status is 200
    And the response field "page" equals "0"
    And the response field "size" equals "20"
    And the response field "totalItems" equals "1"
    And the list item "P" has "side" equal to "PROVIDER"
    And the list item "P" has "lifecycleStatus" equal to "PENDING"
    And the list item "P" has "processStatus" equal to "NONE"
    And the list item "P" has "establishmentStatus" equal to "CREATED"
    And the list item "P" has "consumerId" equal to "{P.cons}"
    When "reader" lists usage contracts with the query "contractNegotiationId={C.neg}"
    Then the list item "C" has "side" equal to "CONSUMER"
    And the list item "C" has "offerStatus" equal to "CREATED"

  @AC_SIMPL-30959_AC1 @D21
  Scenario Outline: The overview filters by name, status and process
    Given a named Provider-side contract "A" with provider name "Alpha-{run}-Provider" and resource name "Alpha-{run}-Resource" in state "CREATED"
    And a named Provider-side contract "B" with provider name "Beta-{run}-Provider" and resource name "Beta-{run}-Resource" in state "CREATED"
    When "reader" lists usage contracts with the query "<query>"
    Then the response status is 200
    And the list <alpha> the usage contract "A"
    And the list <beta> the usage contract "B"

    Examples:
      | query                                   | alpha            | beta                |
      | resourceName=alpha-{run}-RESOURCE       | contains         | does not contain    |
      | resourceName={run}-Resource&providerName=beta-{run} | does not contain | contains |
      | providerName=ALPHA-{run}                | contains         | does not contain    |
      | providerName={run}-provider             | contains         | contains            |
      | providerName=Alpha-{run}&lifecycleStatus=PENDING | contains | does not contain   |
      | providerName={run}&lifecycleStatus=ACTIVE | does not contain | does not contain  |
      | providerName={run}&processStatus=NONE   | contains         | contains            |
      | providerName={run}&processStatus=ACCEPTED | does not contain | does not contain  |
      | contractNegotiationId={A.neg}           | contains         | does not contain    |

  @AC_SIMPL-30959_AC1 @D21 @BLG-col-paging
  Scenario: The overview pages with page and size and totalItems
    Given a named Provider-side contract "A" with provider name "Page-{run}" and resource name "R1" in state "CREATED"
    And I wait 2 seconds
    And a named Provider-side contract "B" with provider name "Page-{run}" and resource name "R2" in state "CREATED"
    And I wait 2 seconds
    And a named Provider-side contract "C" with provider name "Page-{run}" and resource name "R3" in state "CREATED"
    When "reader" lists usage contracts with the query "providerName=Page-{run}&size=2&page=0"
    Then the response field "items" has 2 items
    And the response field "totalItems" equals "3"
    And the response field "size" equals "2"
    When "reader" lists usage contracts with the query "providerName=Page-{run}&size=2&page=1"
    Then the response field "items" has 1 items
    And the response field "page" equals "1"
    When "reader" lists usage contracts with the query "providerName=Page-{run}&size=2&page=2"
    Then the response status is 200
    And the response field "items" has 0 items

  @AC_SIMPL-30959_AC1 @D21
  Scenario: The overview is sorted by the last update, newest first
    Given a named Provider-side contract "A" with provider name "Sort-{run}" and resource name "R1" in state "CREATED"
    And I wait 2 seconds
    And a named Provider-side contract "B" with provider name "Sort-{run}" and resource name "R2" in state "CREATED"
    And I wait 2 seconds
    And a named Provider-side contract "C" with provider name "Sort-{run}" and resource name "R3" in state "CREATED"
    When "reader" lists usage contracts with the query "providerName=Sort-{run}"
    Then the list shows the usage contracts "C,B,A" in this order
    And I wait 2 seconds
    When the connector sets the status of "A" to "TERMINATED"
    And "reader" lists usage contracts with the query "providerName=Sort-{run}"
    Then the list shows the usage contracts "A,C,B" in this order
    And the items are sorted by "lastUpdatedDate" descending

  @AC_SIMPL-30959_AC2 @D21
  Scenario Outline: An overview without a match is an empty list, not an error
    When "reader" lists usage contracts with the query "<query>"
    Then the response status is 200
    And the response field "items" has 0 items
    And the response field "totalItems" equals "0"

    Examples:
      | query                                          |
      | contractNegotiationId=nothing-{run}-here       |
      | providerName=no-such-provider-{run}            |
      | resourceName=no-such-resource-{run}            |

  @AC_SIMPL-30959_AC1 @D21 @D31 @NFR-04 @negative
  Scenario Outline: An invalid overview parameter is refused with 400
    When "reader" lists usage contracts with the query "<query>"
    Then the response is a problem with status 400 and type "badRequest"

    Examples:
      | query                       |
      | size=0                      |
      | size=101                    |
      | size=-1                     |
      | size=abc                    |
      | page=-1                     |
      | page=abc                    |
      | lifecycleStatus=UNKNOWN     |
      | lifecycleStatus=pending     |
      | processStatus=DONE          |
      | unknown=1                   |

  @D21 @D31 @NFR-04
  Scenario Outline: The page size boundaries are accepted
    When "reader" lists usage contracts with the query "size=<size>"
    Then the response status is 200
    And the response field "size" equals "<size>"

    Examples:
      | size |
      | 1    |
      | 100  |

  @AC_SIMPL-30959_AC3 @D26 @negative
  Scenario Outline: The overview is refused without a token or without a role
    When "<caller>" lists usage contracts with the query "<none>"
    Then the response is a problem with status <code> and type "<ptype>"

    Examples:
      | caller        | code | ptype        |
      | noAuth        | 401  | unauthorized |
      | tamperedToken | 401  | unauthorized |
      | norole        | 403  | forbidden    |

  @AC_SIMPL-30960_AC1 @D21 @D55 @BLG-jsn-null
  Scenario: The details of a Provider-side usage contract
    Given a named Provider-side contract "A" with provider name "Prov-{run}" and resource name "Res-{run}" in state "CREATED"
    When "reader" reads the usage contract "A"
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "side" equals "PROVIDER"
    And the response field "contractAgreementId" equals "{A.agr}"
    And the response field "resourceDescriptionId" equals "{A.asset}"
    And the response field "resourceName" equals "Res-{run}"
    And the response field "providerName" equals "Prov-{run}"
    And the response field "consumerId" equals "{A.cons}"
    And the response field "providerId" equals "{A.prov}"
    And the response field "lifecycleStatus" equals "PENDING"
    And the response field "processStatus" equals "NONE"
    And the response field "establishmentStatus" equals "CREATED"
    And the response field "createdDate" is a UTC date-time
    And the response field "lastUpdatedDate" is a UTC date-time
    And the response field "offerStatus" is absent
    And the response field "consentAssertion" is absent
    And the response body has no null values

  @AC_SIMPL-30960_AC1 @D21 @D55
  Scenario: The details of a finalised usage contract carry dates, validation and expiration
    Given a Consumer-side usage contract "A" in state "ACTIVE/NONE"
    When "reader" reads the usage contract "A"
    Then the response status is 200
    And the response field "side" equals "CONSUMER"
    And the response field "lifecycleStatus" equals "ACTIVE"
    And the response field "establishmentStatus" equals "FINALIZED"
    And the response field "offerStatus" equals "ACCEPTED"
    And the response field "consumerSignatureDate" is a UTC date-time
    And the response field "expirationDate" is a UTC date-time
    And the response field "validation.result" equals "SUCCESS"
    And the response field "validation.validatedAt" is a UTC date-time
    And the response body has no null values

  @AC_SIMPL-30960_AC1 @D21 @D26
  Scenario Outline: The available actions follow the role of the caller
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "<caller>" reads the usage contract "A"
    Then the response status is 200
    And the response field "availableActions" has <n> items

    Examples:
      | caller | n |
      | reader | 0 |
      | writer | 2 |

  @AC_SIMPL-30960_AC1 @D21 @negative
  Scenario: The details of an unknown usage contract answer 404
    Given an unused "PROVIDER" usage contract "A"
    When "reader" reads the usage contract "A"
    Then the response is a problem with status 404 and type "notFound"

  @AC_SIMPL-30960_AC1 @D26 @negative
  Scenario Outline: The details are refused without a token or without a role
    Given a Provider-side usage contract "A" in state "CREATED"
    When "<caller>" reads the usage contract "A"
    Then the response is a problem with status <code> and type "<ptype>"

    Examples:
      | caller        | code | ptype        |
      | noAuth        | 401  | unauthorized |
      | norole        | 403  | forbidden    |

  @D26 @D21
  Scenario: Every user of the participant reaches all usage contracts
    Given a Provider-side usage contract "A" in state "CREATED"
    When "reader" reads the usage contract "A"
    Then the response status is 200
    When "writer" reads the usage contract "A"
    Then the response status is 200

  @AC_SIMPL-30959_AC1 @D21 @D14 @D55
  Scenario: The UI backend lists the offers with paging and the schema names
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "reader" lists UI backend offers with the query "size=5"
    Then the response status is 200
    And the response field "size" equals "5"
    And the response field "page" equals "0"
    And the response field "totalItems" is at least 1
    And the response field "items.0.contractNegotiationId" is present
    And the response field "items.0.humanReadable" is present
    And the response field "items.0.hash" is present
    And the response field "items.0.createdDate" is a UTC date-time
    And the response field "items.0.contractData" is absent
    And the UI backend list shows "A" with the status "CREATED"

  @D21 @D31 @NFR-04 @negative
  Scenario Outline: The UI backend list refuses invalid paging
    When "reader" lists UI backend offers with the query "<query>"
    Then the response is a problem with status 400 and type "badRequest"

    Examples:
      | query     |
      | size=0    |
      | size=101  |
      | page=-1   |
      | size=abc  |

  @D21 @D14
  Scenario: The UI backend returns an unknown offer as 404
    Given an unused "CONSUMER" usage contract "A"
    When "reader" reads the UI backend offer "A"
    Then the response is a problem with status 404 and type "notFound"

  @D21 @D14 @D26 @negative
  Scenario Outline: The UI backend offer details are refused without a token or without a role
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "<caller>" reads the UI backend offer "A"
    Then the response is a problem with status <code> and type "<ptype>"

    Examples:
      | caller | code | ptype        |
      | noAuth | 401  | unauthorized |
      | norole | 403  | forbidden    |
