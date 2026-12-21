Feature: The usage contract offer arrives on the Consumer side

  @AC_SIMPL-21924_AC2 @D12 @D1 @D5
  Scenario: The Consumer side holds a pending usage contract once the offer arrives
    Given a new negotiation on the Consumer side
    When the Consumer side receives the usage contract offer
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "INITIATED"
    And the usage contract shows
      | field                 | value          |
      | side                  | CONSUMER       |
      | establishmentStatus   | CREATED        |
      | lifecycleStatus       | PENDING        |
      | processStatus         | NONE           |
      | offerStatus           | CREATED        |
      | resourceDescriptionId | {asset}        |
      | resourceName          | {resourceName} |
      | providerName          | {providerName} |
      | consumerName          | {consumerName} |
    And the Contract UI backend shows the offer with status "CREATED"

  @AC_SIMPL-30960_AC1 @D9 @D12 @D55
  Scenario: The offer of the Contract UI backend has the schema field names
    Given a Consumer usage contract that is "offered"
    When the writer calls operation "ui-get"
    Then the response status is 200
    And the response field "humanReadable" is "{html}"
    And the response field "hash" is "{hash}"
    And the response field "status" is "CREATED"
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "createdDate" is a UTC date-time
    And the response field "lastUpdatedDate" is a UTC date-time
    And the response field "contractData" is absent
    And the response field "humanReadableData" is absent
    And the response field "hashData" is absent

  @D12 @D31 @negative
  Scenario: A second offer for the same negotiation gives 409
    Given a Consumer usage contract that is "offered"
    When the Consumer side receives the usage contract offer
    Then the response is a problem 409 "conflict"
    When the Contract Manager key calls operation "ui-offer-create"
    Then the response is a problem 409 "conflict"

  @D30 @D36 @D9 @negative
  Scenario Outline: An invalid offer is refused and nothing is stored
    Given a new negotiation on the Consumer side
    When the connector calls operation "offer-receipt" with changes
      | field   | value   |
      | <field> | <value> |
    Then the response is a problem 400 "badRequest"
    And no usage contract is stored for the negotiation
    And the Contract UI backend has no offer for the negotiation

    Examples:
      | field         | value                                                              |
      | hash          | 0000000000000000000000000000000000000000000000000000000000000000 |
      | hash          | 8743b52063cd84097a65d1633f5c74f5                                   |
      | hash          | <remove>                                                           |
      | humanReadable | <remove>                                                           |
      | status        | APPROVED                                                           |
      | surprise      | x                                                                  |

  @D30 @negative @OWA-API10
  Scenario Outline: Content outside the allow list is refused, even with a matching hash
    Given a new negotiation on the Consumer side
    And the human-readable terms are "<html>"
    When the Consumer side receives the usage contract offer
    Then the response is a problem 400 "badRequest"
    And no usage contract is stored for the negotiation
    And the Contract UI backend has no offer for the negotiation

    Examples:
      | html                                        |
      | <script>alert(1)</script>                   |
      | <style>p{}</style><p>a</p>                  |
      | <iframe></iframe>                           |
      | <p onclick='x()'>a</p>                      |
      | <a href='http://evil.test'>a</a>            |
      | <img src='x.png'>                           |
      | <form></form>                               |
      | <p style='color:red'>a</p>                  |

  @D30
  Scenario: All allowed elements and attributes are accepted and stored unchanged
    Given a new negotiation on the Consumer side
    And the human-readable terms are "<div><h1>a</h1><h2>a</h2><h3>a</h3><h4>a</h4><h5>a</h5><h6>a</h6><span>s</span><table><caption>c</caption><thead><tr><th colspan='2'>h</th></tr></thead><tbody><tr><td rowspan='1'>d</td><td>e</td></tr></tbody><tfoot><tr><td>f</td><td>g</td></tr></tfoot></table><p>p<br><strong>s</strong><em>e</em><b>b</b><i>i</i></p><ul><li>u</li></ul><ol><li>o</li></ol></div>"
    When the Consumer side receives the usage contract offer
    Then the response status is 200
    When the writer calls operation "ui-get"
    Then the response field "humanReadable" is "{html}"

  @D31 @Q3 @NFR-04
  Scenario: A human-readable version of exactly 1 MiB is accepted
    Given a new negotiation on the Consumer side
    And the human-readable terms are 1048576 bytes long
    When the Consumer side receives the usage contract offer
    Then the response status is 200

  @D31 @Q3 @NFR-04 @negative
  Scenario: A human-readable version above 1 MiB is refused
    Given a new negotiation on the Consumer side
    And the human-readable terms are 1048577 bytes long
    When the Consumer side receives the usage contract offer
    Then the response is a problem 400 "badRequest"
    And no usage contract is stored for the negotiation

  @D12 @D56 @E9
  Scenario: The Contract UI backend answers 201 with the front end page only
    Given a new negotiation on the Consumer side
    When the Contract Manager key calls operation "ui-offer-create"
    Then the response status is 201
    And the response has exactly the fields "offerUrl"
    And the response field "offerUrl" is "{frontendUrl}/contractOffers/{cn}"

  @D30 @D36 @negative
  Scenario: The Contract UI backend refuses a hash that does not match
    Given a new negotiation on the Consumer side
    When the Contract Manager key calls operation "ui-offer-create" with changes
      | field | value                                                              |
      | hash  | 0000000000000000000000000000000000000000000000000000000000000000 |
    Then the response is a problem 400 "badRequest"
    And the Contract UI backend has no offer for the negotiation

  @D30 @D31 @negative
  Scenario Outline: The Contract UI backend refuses content outside the allow list
    Given a new negotiation on the Consumer side
    And the human-readable terms are "<html>"
    When the Contract Manager key calls operation "ui-offer-create"
    Then the response is a problem 400 "badRequest"
    And the Contract UI backend has no offer for the negotiation

    Examples:
      | html                             |
      | <script>alert(1)</script>        |
      | <p onclick='x()'>a</p>           |
      | <a href='http://evil.test'>a</a> |

  @D31 @Q3 @NFR-04 @negative
  Scenario: The Contract UI backend refuses a human-readable version above 1 MiB
    Given a new negotiation on the Consumer side
    And the human-readable terms are 1048577 bytes long
    When the Contract Manager key calls operation "ui-offer-create"
    Then the response is a problem 400 "badRequest"
    And the Contract UI backend has no offer for the negotiation

  @D12 @D33
  @wip
  Scenario: When the Contract UI backend fails, nothing is stored and the answer is 500
    # The stack has no way to make the Contract UI backend fail from outside.
    Given a new negotiation on the Consumer side
    When the Consumer side receives the usage contract offer
    Then the response is a problem 500 "internalServerError"

  @E9 @D44
  @wip
  Scenario: The counter-party id of the test environment is accepted as consumer id
    # E9 gives an id with dots; the id pattern of D11 and D12 has no dot. Open contradiction.
    Given a new negotiation
    When the connector calls operation "search" with changes
      | field      | value          |
      | consumerId | {counterparty} |
    Then the response status is 200
