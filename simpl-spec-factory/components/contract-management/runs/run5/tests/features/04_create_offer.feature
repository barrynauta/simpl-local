Feature: The Provider creates the usage contract offer (POST .../create)
  SIMPL-19829 and decisions D12, D38: create answers 201, sends OFFER_CREATED to the connector after the commit.

  @AC_SIMPL-19829_AC1 @D12 @D13 @D38 @D55
  Scenario: A usage contract offer is created
    Given an unused "PROVIDER" usage contract "A"
    When the connector creates the usage contract offer for "A"
    Then the response status is 201
    And the response field "contractAgreementId" equals "{A.agr}"
    And the response field "contractDefinitionId" equals "{A.defn}"
    And the response field "status" equals "CREATED"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"
    And the usage contract "A" reads "lifecycleStatus" as "PENDING"
    And the usage contract "A" reads "processStatus" as "NONE"
    And the usage contract "A" reads "side" as "PROVIDER"
    And the usage contract "A" reads "contractAgreementId" as "{A.agr}"
    And the usage contract "A" reads "resourceDescriptionId" as "{A.asset}"
    And the usage contract "A" reads "consumerId" as "{A.cons}"
    And the usage contract "A" reads "providerId" as "{A.prov}"

  @AC_SIMPL-19829_AC1 @D12 @D13 @D38
  Scenario: The machine-readable usage contract offer goes to the connector after the commit
    Given an unused "PROVIDER" usage contract "A"
    When the connector creates the usage contract offer for "A"
    Then the response status is 201
    And the connector stub received the notification "OFFER_CREATED" for "A"
    And the notification payload field "contractNegotiationId" equals "{A.neg}"
    And the notification payload field "contractAgreementId" equals "{A.agr}"
    And the notification payload field "contractDefinitionId" equals "{A.defn}"
    And the notification payload field "assetId" equals "{A.asset}"
    And the notification payload field "providerId" equals "{A.prov}"
    And the notification payload field "consumerId" equals "{A.cons}"
    And the notification payload field "humanReadable" equals "{A.html}"
    And the notification payload field "hash" equals "{A.hash}"
    And the notification payload field "createdDate" is present

  @AC_SIMPL-19829_AC1 @D12 @D13
  Scenario: The contract offer id is passed on when given
    Given an unused "PROVIDER" usage contract "A"
    And the next request adds the body field "contractOfferId" with the value "offer-{run}-1"
    When I call the operation "create" for "A" as "connector"
    Then the response status is 201
    And the connector stub received the notification "OFFER_CREATED" for "A"
    And the notification payload field "contractOfferId" equals "offer-{run}-1"

  @AC_SIMPL-19829_AC1 @D12
  Scenario: Create moves an INITIATED record to CREATED
    Given a Provider-side usage contract "A" in state "INITIATED"
    When the connector creates the usage contract offer for "A"
    Then the response status is 201
    And the usage contract "A" reads "establishmentStatus" as "CREATED"

  @AC_SIMPL-19829_AC1 @D12 @D21
  Scenario: The display names are kept and shown
    Given an unused "PROVIDER" usage contract "A"
    And the next request adds the body field "resourceName" with the value "Resource {run}"
    And the next request adds the body field "providerName" with the value "Provider {run}"
    And the next request adds the body field "consumerName" with the value "Consumer {run}"
    When I call the operation "create" for "A" as "connector"
    Then the response status is 201
    And the usage contract "A" reads "resourceName" as "Resource {run}"
    And the usage contract "A" reads "providerName" as "Provider {run}"
    And the usage contract "A" reads "consumerName" as "Consumer {run}"

  @AC_SIMPL-19829_AC1 @D12 @D21 @BLG-jsn-null
  Scenario: Names that were not sent are absent
    Given a Provider-side usage contract "A" in state "CREATED"
    Then the usage contract "A" has no field "resourceName"
    And the usage contract "A" has no field "providerName"
    And the usage contract "A" has no field "consumerName"

  @AC_SIMPL-19829_AC1 @D4 @D22 @D36 @D55
  Scenario: The connector reads the agreement data with the connector names
    Given a Provider-side usage contract "A" in state "CREATED"
    When the connector reads the agreement of "A"
    Then the response status is 200
    And the response field "contractAgreementId" equals "{A.agr}"
    And the response field "contractDefinitionId" equals "{A.defn}"
    And the response field "status" equals "CREATED"
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "assetId" equals "{A.asset}"
    And the response field "providerId" equals "{A.prov}"
    And the response field "consumerId" equals "{A.cons}"
    And the response field "lifecycleStatus" equals "PENDING"

  @AC_SIMPL-19829_AC2 @D12 @D27 @D38 @negative
  Scenario Outline: A create request with an invalid body is refused and nothing is stored
    Given an unused "PROVIDER" usage contract "A"
    And the next request <change>
    When I call the operation "create" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the problem names the invalid field "<field>"
    And the usage contract "A" is not stored

    Examples:
      | change                                                          | field                |
      | drops the body field "contractNegotiationId"                    | contractNegotiationId |
      | drops the body field "assetId"                                  | assetId              |
      | drops the body field "providerId"                               | providerId           |
      | drops the body field "consumerId"                               | consumerId           |
      | drops the body field "humanReadable"                            | humanReadable        |
      | drops the body field "hash"                                     | hash                 |
      | sets the body field "assetId" to the JSON value "bad id!"       | assetId              |
      | sets the body field "providerId" to the JSON value "{longid:129}" | providerId         |
      | sets the body field "consumerId" to the JSON value 42           | consumerId           |
      | sets the body field "contractNegotiationId" to the JSON value "no/slash" | contractNegotiationId |
      | sets the body field "hash" to the JSON value "ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789" | hash |
      | sets the body field "hash" to the JSON value "8743b52063cd84097a65d1633f5c74f5" | hash       |
      | sets the body field "hash" to the JSON value "{longid:64}"      | hash                 |
      | sets the body field "resourceName" to the JSON value "{long:257}" | resourceName       |
      | sets the body field "providerName" to the JSON value ""         | providerName         |
      | sets the body field "consumerName" to the JSON value "{long:257}" | consumerName       |

  @AC_SIMPL-19829_AC2 @D12 @D17 @D38 @negative
  Scenario: A hash that does not match the human-readable version is refused
    Given an unused "PROVIDER" usage contract "A"
    And the next request sets the body field "humanReadable" to the JSON value "<table><tr><td>other terms</td></tr></table>"
    When I call the operation "create" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

  @AC_SIMPL-19829_AC2 @D30 @D38 @OWA-API10 @negative
  Scenario Outline: Human-readable content outside the allow list is refused, not cleaned
    Given an unused "PROVIDER" usage contract "A"
    And the human-readable version of "A" is "<html>"
    When I call the operation "create" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

    Examples:
      | html                                                            |
      | <p>ok</p><script>alert(1)</script>                              |
      | <p onclick="x()">ok</p>                                         |
      | <p style="color:red">ok</p>                                     |
      | <img src="http://x.test/a.png">                                 |
      | <iframe src="http://x.test"></iframe>                           |
      | <a href="http://x.test">link</a>                                |
      | <form action="/x"><input name="a"></form>                       |
      | <object data="x.swf"></object>                                  |
      | <style>p{color:red}</style><p>x</p>                             |
      | <link rel="stylesheet" href="x.css"><p>x</p>                    |
      | <td colspan="2" class="x">x</td>                                |

  @AC_SIMPL-19829_AC1 @D30 @D38
  Scenario Outline: Human-readable content inside the allow list is accepted unchanged
    Given an unused "PROVIDER" usage contract "A"
    And the human-readable version of "A" is "<html>"
    When I call the operation "create" for "A" as "connector"
    Then the response status is 201
    And the connector stub received the notification "OFFER_CREATED" for "A"
    And the notification payload field "humanReadable" equals "<html>"

    Examples:
      | html                                                                                  |
      | <table><thead><tr><th colspan="2">Terms</th></tr></thead><tbody><tr><td rowspan="1">a</td><td>b</td></tr></tbody></table> |
      | <h1>Title</h1><p>One<br>two <strong>bold</strong> <em>it</em> <b>b</b> <i>i</i></p><ul><li>x</li></ul><ol><li>y</li></ol> |
      | <div><span>text</span><h6>small</h6></div>                                            |

  @AC_SIMPL-19829_AC2 @D12 @negative
  Scenario: A contract id that is used again by another usage contract is refused
    Given a Provider-side usage contract "A" in state "CREATED"
    And an unused "PROVIDER" usage contract "B"
    And the usage contract "B" uses the agreement id of "A"
    When the connector creates the usage contract offer for "B"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "B" is not stored

  @AC_SIMPL-19829_AC2 @D12 @negative
  Scenario: A second create for the same negotiation is refused
    Given a Provider-side usage contract "A" in state "CREATED"
    When the connector creates the usage contract offer for "A"
    Then the response is a problem with status 409 and type "conflict"

  @AC_SIMPL-19829_AC2 @D12 @negative
  Scenario: Create on a terminated usage contract is refused
    Given a Provider-side usage contract "A" in state "TERMINATED"
    And the usage contract "A" has a new agreement id
    When the connector creates the usage contract offer for "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"

  @AC_SIMPL-19829_AC2 @D28 @D57 @negative
  Scenario Outline: An invalid path parameter is refused with 400
    Given an unused "PROVIDER" usage contract "A"
    When I send the JSON body {"contractNegotiationId": "{A.neg}", "assetId": "{A.asset}", "providerId": "{A.prov}", "consumerId": "{A.cons}", "humanReadable": "{A.html}", "hash": "{A.hash}"} with "POST <path>" to the service "cm" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

    Examples:
      | path                                                                               |
      | /credentials/agreements/not-a-uuid/definitions/def-1/create                        |
      | /credentials/agreements/{A.agr}/definitions/{longid:129}/create                    |
      | /credentials/agreements/{A.agr}/definitions/bad%20id/create                        |

  @AC_SIMPL-19829_AC3 @D26 @negative
  Scenario Outline: Create without a valid API key is refused
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "create" for "A" as "<caller>"
    Then the response is a problem with status 401 and type "unauthorized"
    And the usage contract "A" is not stored

    Examples:
      | caller   |
      | noAuth   |
      | wrongKey |

  @AC_SIMPL-19829_AC4 @D28 @negative
  Scenario Outline: Create with a wrong method is refused
    Given an unused "PROVIDER" usage contract "A"
    When I call with the method "<method>" the operation "create" for "A" as "connector"
    Then the response is a problem with status 405 and type "methodNotAllowed"
    And the usage contract "A" is not stored

    Examples:
      | method |
      | GET    |
      | PUT    |
      | DELETE |
      | PATCH  |

  @AC_SIMPL-19829_AC5 @D29 @API-38 @negative
  Scenario Outline: Create with another media type is refused
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the content type "<ct>"
    When I call the operation "create" for "A" as "connector"
    Then the response is a problem with status 415 and type "unsupportedMediaType"
    And the usage contract "A" is not stored

    Examples:
      | ct                                  |
      | text/plain                          |
      | application/xml                     |
      | application/x-www-form-urlencoded   |
