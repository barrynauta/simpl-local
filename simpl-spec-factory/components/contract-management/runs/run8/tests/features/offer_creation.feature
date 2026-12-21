Feature: The Provider creates the usage contract offer (SIMPL-19829)

  @AC_SIMPL-19829_AC1 @D12 @D13 @D38
  Scenario: Successful creation and hand-over to the connector
    Given a new negotiation on the Provider side
    When the connector creates the usage contract offer
    Then the creation is acknowledged with status CREATED
    And the usage contract reads establishmentStatus CREATED
    And the usage contract reads lifecycleStatus PENDING
    And the usage contract reads contractAgreementId of the offer
    And the connector receives the machine-readable usage contract offer

  @AC_SIMPL-19829_AC1 @D6 @D12
  Scenario: Creation after the existence check moves the record to CREATED
    Given a Provider-side usage contract in establishment status INITIATED
    When the connector creates the usage contract offer
    Then the creation is acknowledged with status CREATED
    And the usage contract reads establishmentStatus CREATED

  @AC_SIMPL-19829_AC1 @D12 @D21
  Scenario: Optional fields can be left out and are then absent
    Given a new negotiation on the Provider side
    When the connector creates the usage contract offer without the optional fields
    Then the creation is acknowledged with status CREATED
    And the usage contract has no resourceName
    And the usage contract has no consumerName

  @AC_SIMPL-19829_AC1 @D31 @D38 @NFR-04 @Q3
  Scenario: A human-readable version of exactly 1 MiB is accepted
    Given a new negotiation on the Provider side
    When the connector creates the usage contract offer with humanReadable set to <1 MiB>
    Then the creation is acknowledged with status CREATED

  @AC_SIMPL-19829_AC2 @D12 @D30 @D31 @D38 @D17 @negative @NFR-04 @Q3
  Scenario Outline: Invalid content is refused and nothing is stored
    Given a new negotiation on the Provider side
    When the connector creates the usage contract offer with <field> set to <value>
    Then the answer is a 400 problem
    And the problem names the field <field>
    And no usage contract was stored for the resource name

    Examples:
      | field                 | value            |
      | contractNegotiationId | <missing>        |
      | assetId               | <missing>        |
      | providerId            | <missing>        |
      | consumerId            | <missing>        |
      | humanReadable         | <missing>        |
      | hash                  | <missing>        |
      | hash                  | <wrong hash>     |
      | hash                  | <uppercase hash> |
      | hash                  | <md5 hash>       |
      | assetId               | has space        |
      | consumerName          | <257 chars>      |
      | surprise              | x                |
      | humanReadable         | <over 1 MiB>     |

  @AC_SIMPL-19829_AC2 @D30 @D38 @negative @OWASP-04
  Scenario Outline: HTML outside the allow list is refused, not cleaned
    Given a new negotiation on the Provider side
    When the connector creates the usage contract offer with humanReadable set to <html>
    Then the answer is a 400 problem
    And no usage contract was stored for the resource name

    Examples:
      | html                                          |
      | <p>ok</p><script>alert(1)</script>            |
      | <p onclick="alert(1)">x</p>                   |
      | <a href="http://evil.example">x</a>           |
      | <img src="x">                                 |
      | <iframe></iframe>                             |
      | <style>p{}</style>                            |
      | <form><p>x</p></form>                         |
      | <p class="a">x</p>                            |
      | <object></object>                             |

  @AC_SIMPL-19829_AC1 @D30 @D38
  Scenario: Allowed elements and attributes are accepted
    Given a new negotiation on the Provider side
    When the connector creates the usage contract offer with humanReadable set to <h1>T</h1><div><table><caption>c</caption><thead><tr><th colspan="2">h</th></tr></thead><tbody><tr><td rowspan="1"><strong>a</strong><em>b</em></td></tr></tbody></table><ul><li>x<br></li></ul><span>y</span></div>
    Then the creation is acknowledged with status CREATED

  @AC_SIMPL-19829_AC2 @D36 @negative
  Scenario: An agreement id that is not a UUID is refused
    Given a new negotiation on the Provider side
    When the connector creates a usage contract offer with agreement id not-a-uuid
    Then the answer is a 400 problem
    And no usage contract was stored for the resource name

  @AC_SIMPL-19829_AC2 @D12 @D27 @negative
  Scenario: An agreement id already in use gives 409
    Given another Provider-side usage contract in establishment status CREATED
    And a new negotiation on the Provider side
    When the connector creates the usage contract offer with the agreement id of the first one
    Then the answer is a 409 problem
    And no usage contract is listed for this negotiation

  @D12 @D6 @negative
  Scenario Outline: A negotiation that ended or is past CREATED gives 409
    Given a Provider-side usage contract in establishment status <status>
    When the connector creates the usage contract offer under a new agreement id
    Then the answer is a 409 problem
    And the usage contract keeps establishmentStatus <status>

    Examples:
      | status     |
      | TERMINATED |
      | FINALIZING |
      | FINALIZED  |

  @AC_SIMPL-19829_AC3 @D26 @negative
  Scenario Outline: No or a wrong API key gives 401 and creates nothing
    Given a new negotiation on the Provider side
    When <caller> calls the operation create
    Then the answer is a 401 problem
    And no usage contract is listed for this negotiation

    Examples:
      | caller    |
      | nobody    |
      | wrong-key |

  @AC_SIMPL-19829_AC4 @D60 @negative
  Scenario: An unsupported method gives 405 and creates nothing
    Given a new negotiation on the Provider side
    When connector-key sends PUT to the path of create
    Then the answer is a 405 problem
    And the response has the Allow header
    And no usage contract is listed for this negotiation

  @AC_SIMPL-19829_AC5 @D29 @D61 @API-X02 @negative
  Scenario Outline: An unsupported or missing Content-Type gives 415 and creates nothing
    Given a new negotiation on the Provider side
    When the allowed caller calls the operation create with <variant>
    Then the answer is a 415 problem
    And no usage contract is listed for this negotiation

    Examples:
      | variant                     |
      | Content-Type text/plain     |
      | Content-Type application/xml |
      | no Content-Type             |

  @AC_SIMPL-19829_AC6 @D27 @store-down @negative
  Scenario: A backend without its store answers 500 to create
    When the operation create is called on the Contract Manager without its store
    Then the answer is a 500 problem

  @AC_SIMPL-19829_AC1 @D13 @D32 @D64 @slow @serial
  Scenario: A failing connector notification is retried three times and undoes nothing
    Given no other connector notification is still being retried
    And a new negotiation on the Provider side
    And the connector stub is in mode FAIL_500
    When the connector creates the usage contract offer
    Then the creation is acknowledged with status CREATED
    And after the 4th try of OFFER_CREATED the usage contract is still CREATED
    And the connector notification OFFER_CREATED is tried exactly 4 times

  @D12 @D31 @negative
  Scenario: A second creation for a CREATED record gives 409
    Given a Provider-side usage contract in establishment status CREATED
    When the connector creates the usage contract offer
    Then the answer is a 409 problem
    And the usage contract keeps establishmentStatus CREATED
