Feature: The Consumer side receives the usage contract offer
  POST /contractOffers/{contractNegotiationId} on the Contract Manager (D12) calls the UI backend first
  (POST /contractOffers/{id}, D56) and then creates the Consumer-side record. SIMPL-21924 AC2.

  @AC_SIMPL-21924_AC2 @D12 @D1 @D3 @D9 @D55
  Scenario: A received offer creates a pending Consumer-side usage contract and a presentation
    Given an unused "CONSUMER" usage contract "A"
    When the connector delivers the usage contract offer for "A"
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "status" equals "INITIATED"
    And the usage contract "A" reads "side" as "CONSUMER"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"
    And the usage contract "A" reads "offerStatus" as "CREATED"
    And the usage contract "A" reads "lifecycleStatus" as "PENDING"
    And the usage contract "A" reads "processStatus" as "NONE"
    And the usage contract "A" reads "resourceDescriptionId" as "{A.asset}"
    And the usage contract "A" reads "providerId" as "{A.prov}"
    And the usage contract "A" reads "consumerId" as "{A.cons}"
    And the usage contract "A" reads "contractAgreementId" as "{A.agr}"
    And the UI backend offer "A" reads "humanReadable" as "{A.html}"
    And the UI backend offer "A" reads "hash" as "{A.hash}"
    And the UI backend offer "A" reads "status" as "CREATED"

  @AC_SIMPL-21924_AC2 @D9 @D36 @D55
  Scenario: The UI backend offer has the schema names and UTC dates only
    Given a Consumer-side usage contract "A" in state "CREATED"
    When "reader" reads the UI backend offer "A"
    Then the response status is 200
    And the response body has exactly the fields "contractNegotiationId,humanReadable,hash,status,createdDate,lastUpdatedDate"
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "createdDate" is a UTC date-time
    And the response field "lastUpdatedDate" is a UTC date-time

  @AC_SIMPL-21924_AC2 @D12 @D21
  Scenario: The optional names of the offer are kept
    Given a Consumer-side usage contract "A" received with provider name "Provider {run}" and resource name "Resource {run}"
    Then the usage contract "A" reads "providerName" as "Provider {run}"
    And the usage contract "A" reads "resourceName" as "Resource {run}"

  @D12 @D36 @D56
  Scenario: The UI backend creates a presentation and answers only the offer URL
    Given an unused "CONSUMER" usage contract "A"
    When I call the operation "uiOfferPost" for "A" as "uiKey"
    Then the response status is 201
    And the response body has exactly the fields "offerUrl"
    And the response field "offerUrl" equals "http://frontend.test/contractOffers/{A.neg}"

  @D12 @D31 @negative
  Scenario: A second offer for the same negotiation is refused by the UI backend
    Given an unused "CONSUMER" usage contract "A"
    When I call the operation "uiOfferPost" for "A" as "uiKey"
    And I call the operation "uiOfferPost" for "A" as "uiKey"
    Then the response is a problem with status 409 and type "conflict"

  @D12 @D31 @negative
  Scenario: A second offer for the same negotiation is refused by the Contract Manager
    Given a Consumer-side usage contract "A" in state "CREATED"
    When the connector delivers the usage contract offer for "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"

  @D12 @D33 @negative
  Scenario: When the UI backend call fails nothing is stored and the answer is 500
    Given an unused "CONSUMER" usage contract "A"
    And the UI backend already holds a presentation for "A"
    When the connector delivers the usage contract offer for "A"
    Then the response is a problem with status 500 and type "internalServerError"
    And the problem detail reveals no internals
    And the usage contract "A" is not stored

  @D12 @D17 @D30 @D36 @OWA-API10 @negative
  Scenario Outline: An invalid offer is refused and nothing is stored
    Given an unused "CONSUMER" usage contract "A"
    And the next request <change>
    When I call the operation "offerReceipt" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the problem names the invalid field "<field>"
    And the usage contract "A" is not stored

    Examples:
      | change                                                                  | field         |
      | drops the body field "humanReadable"                                    | humanReadable |
      | drops the body field "hash"                                             | hash          |
      | sets the body field "hash" to the JSON value "8743b52063cd84097a65d1633f5c74f5" | hash |
      | sets the body field "hash" to the JSON value "{longid:64}"              | hash          |
      | sets the body field "status" to the JSON value "ACCEPTED"               | status        |
      | sets the body field "providerName" to the JSON value "{long:257}"       | providerName  |
      | sets the body field "assetId" to the JSON value "bad id!"               | assetId       |

  @D12 @D17 @negative
  Scenario: A human-readable version that does not match the hash is refused with 400
    Given an unused "CONSUMER" usage contract "A"
    And the next request sets the body field "humanReadable" to the JSON value "<p>other</p>"
    When I call the operation "offerReceipt" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

  @D12 @D30 @OWA-API10 @negative
  Scenario Outline: An offer with content outside the allow list is refused
    Given an unused "CONSUMER" usage contract "A"
    And the human-readable version of "A" is "<html>"
    When the connector delivers the usage contract offer for "A"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

    Examples:
      | html                                      |
      | <p>ok</p><script>alert(1)</script>        |
      | <img src="http://x.test/a.png">           |
      | <p onmouseover="x()">ok</p>               |
      | <a href="http://x.test">link</a>          |

  @D12 @D30 @D36 @negative
  Scenario: The UI backend refuses an invalid presentation as well
    Given an unused "CONSUMER" usage contract "A"
    And the next request sets the body field "hash" to the JSON value "8743b52063cd84097a65d1633f5c74f5"
    When I call the operation "uiOfferPost" for "A" as "uiKey"
    Then the response is a problem with status 400 and type "badRequest"

  @D12 @D30 @D36 @negative
  Scenario: The UI backend refuses content outside the allow list
    Given an unused "CONSUMER" usage contract "A"
    And the human-readable version of "A" is "<p>x</p><script>1</script>"
    When I call the operation "uiOfferPost" for "A" as "uiKey"
    Then the response is a problem with status 400 and type "badRequest"

  @D12 @D26 @D50 @negative
  Scenario: Only the connector key may deliver an offer
    Given an unused "CONSUMER" usage contract "A"
    When I call the operation "offerReceipt" for "A" as "writer"
    Then the response is a problem with status 401 and type "unauthorized"
    And the usage contract "A" is not stored

  @D30 @D12
  Scenario: Names are plain text and returned JSON-encoded
    Given a Consumer-side usage contract "A" received with provider name "<b>Prov</b> & co" and resource name "<script>x</script>"
    Then the usage contract "A" reads "providerName" as "<b>Prov</b> & co"
    And the usage contract "A" reads "resourceName" as "<script>x</script>"

  @D30 @D12 @negative
  Scenario: A name with a control character is refused
    Given an unused "CONSUMER" usage contract "A"
    And the next request sets the body field "resourceName" to the JSON value "bad\u0007name"
    When I call the operation "offerReceipt" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored
