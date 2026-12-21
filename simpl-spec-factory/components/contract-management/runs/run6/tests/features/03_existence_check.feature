Feature: Existence check of a usage contract (POST /agreements/{contractNegotiationId}/search)
  SIMPL-19824 and decision D11: the Provider checks that the Consumer has no active usage contract.

  @AC_SIMPL-19824_AC1 @D11 @D13 @D55
  Scenario: No active usage contract is found
    Given an unused "PROVIDER" usage contract "A"
    When the connector runs the existence check for "A"
    Then the response status is 200
    And the response field "activeContractFound" equals "false"
    And the response field "contractAgreementId" is absent
    And the response field "contractDefinitionId" is absent
    And the usage contract "A" reads "establishmentStatus" as "INITIATED"
    And the usage contract "A" reads "side" as "PROVIDER"
    And the usage contract "A" reads "lifecycleStatus" as "PENDING"
    And the connector stub received the notification "EXISTENCE_CHECK_COMPLETED" for "A"
    And the notification payload field "activeContractFound" equals "false"
    And the notification carries a UTC "occurredAt"

  @AC_SIMPL-19824_AC2 @D11 @D13
  Scenario Outline: An active usage contract is found and the establishment is terminated
    Given a Provider-side usage contract "P1" in state "<state>"
    And an unused "PROVIDER" usage contract "A"
    When the connector runs the existence check of "A" copying consumer and resource from "P1"
    Then the response status is 200
    And the response field "activeContractFound" equals "true"
    And the response field "contractAgreementId" equals "{P1.agr}"
    And the response field "contractDefinitionId" equals "{P1.defn}"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the usage contract "A" reads "lifecycleStatus" as "TERMINATED"
    And the connector stub received the notification "EXISTENCE_CHECK_COMPLETED" for "A"
    And the notification payload field "activeContractFound" equals "true"
    And the notification payload field "contractAgreementId" equals "{P1.agr}"

    Examples:
      | state         |
      | ACTIVE/NONE   |
      | SUSPENDED/NONE |

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: A usage contract that is not active does not count
    Given a Provider-side usage contract "P1" in state "<state>"
    And an unused "PROVIDER" usage contract "A"
    When the connector runs the existence check of "A" copying consumer and resource from "P1"
    Then the response status is 200
    And the response field "activeContractFound" equals "false"
    And the usage contract "A" reads "establishmentStatus" as "INITIATED"

    Examples:
      | state      |
      | CREATED    |
      | SIGNED     |
      | TERMINATED |
      | INITIATED  |

  @AC_SIMPL-19824_AC1 @D11
  Scenario: A usage contract of another resource does not count
    Given a Provider-side usage contract "P1" in state "ACTIVE/NONE"
    And an unused "PROVIDER" usage contract "A"
    When the connector runs the existence check for "A"
    Then the response field "activeContractFound" equals "false"

  @D11
  Scenario: A record that exists is left as it is and the result is computed again
    Given a Provider-side usage contract "P1" in state "CREATED"
    When the connector runs the existence check for "P1"
    Then the response status is 200
    And the response field "activeContractFound" equals "false"
    And the usage contract "P1" reads "establishmentStatus" as "CREATED"

  @D11
  Scenario: The existence check twice for the same negotiation keeps one record
    Given an unused "PROVIDER" usage contract "A"
    When the connector runs the existence check for "A"
    And the connector runs the existence check for "A"
    Then the response status is 200
    And "reader" lists usage contracts with the query "contractNegotiationId={A.neg}"
    And the response field "totalItems" equals "1"

  @AC_SIMPL-19824_AC3 @D11 @D27 @negative
  Scenario Outline: Invalid request parameters are refused and no record is created
    Given an unused "PROVIDER" usage contract "A"
    And the next request <change>
    When I call the operation "search" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the problem names the invalid field "<field>"
    And the usage contract "A" is not stored

    Examples:
      | change                                                    | field      |
      | drops the body field "consumerId"                         | consumerId |
      | drops the body field "assetId"                            | assetId    |
      | sets the body field "consumerId" to the JSON value "bad id!" | consumerId |
      | sets the body field "assetId" to the JSON value "{longid:129}" | assetId    |
      | sets the body field "consumerId" to the JSON value 12345  | consumerId |
      | sets the body field "assetId" to the JSON value ""        | assetId    |
      | sets the body field "providerId" to the JSON value "no way!" | providerId |

  @AC_SIMPL-19824_AC3 @D11 @negative
  Scenario: An empty body is refused and no record is created
    Given an unused "PROVIDER" usage contract "A"
    When I send the JSON body {} with "POST /agreements/{A.neg}/search" to the service "cm" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

  @AC_SIMPL-19824_AC3 @D11 @negative
  Scenario: A body that is not JSON is refused and no record is created
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the content type "application/json"
    When I send the raw text "{this is not json" with "POST /agreements/{A.neg}/search" to the service "cm" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

  @AC_SIMPL-19824_AC4 @D26 @negative
  Scenario Outline: A call without a valid API key is refused and no record is created
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "search" for "A" as "<caller>"
    Then the response is a problem with status 401 and type "unauthorized"
    And the usage contract "A" is not stored

    Examples:
      | caller   |
      | noAuth   |
      | wrongKey |

  @AC_SIMPL-19824_AC5 @D28 @negative
  Scenario Outline: A wrong HTTP method is refused and no record is created
    Given an unused "PROVIDER" usage contract "A"
    When I call with the method "<method>" the operation "search" for "A" as "connector"
    Then the response is a problem with status 405 and type "methodNotAllowed"
    And the usage contract "A" is not stored

    Examples:
      | method |
      | GET    |
      | PUT    |
      | DELETE |
      | PATCH  |

  @D29 @API-38 @negative
  Scenario: The existence check refuses another media type
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the content type "application/xml"
    When I call the operation "search" for "A" as "connector"
    Then the response is a problem with status 415 and type "unsupportedMediaType"
    And the usage contract "A" is not stored

  @D13 @D32 @breaker @serial
  Scenario: A failing connector does not undo the existence check and the notification is retried
    Given the "connector" stub answers in mode "FAIL_500"
    And an unused "PROVIDER" usage contract "A"
    When the connector runs the existence check for "A"
    Then the response status is 200
    And the usage contract "A" reads "establishmentStatus" as "INITIATED"
    And the connector stub received at least 2 attempts of the notification "EXISTENCE_CHECK_COMPLETED" for "A"

  @AC_SIMPL-19824_AC2 @D11
  Scenario Outline: The optional filters narrow the existence check
    Given a Provider-side usage contract "P1" in state "ACTIVE/NONE"
    And an unused "PROVIDER" usage contract "A"
    When I send the JSON body {"consumerId": "{P1.cons}", "assetId": "{P1.asset}", "<filter>": "<value>"} with "POST /agreements/{A.neg}/search" to the service "cm" as "connector"
    Then the response status is 200
    And the response field "activeContractFound" equals "<found>"

    Examples:
      | filter               | value             | found |
      | contractAgreementId  | {P1.agr}          | true  |
      | contractAgreementId  | other-{run}       | false |
      | contractDefinitionId | {P1.defn}         | true  |
      | contractDefinitionId | other-{run}       | false |
      | providerId           | {P1.prov}         | true  |
      | providerId           | other-{run}       | false |
