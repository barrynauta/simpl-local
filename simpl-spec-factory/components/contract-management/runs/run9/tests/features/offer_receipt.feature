Feature: The Consumer side receives the usage contract offer (D12)

  @AC_SIMPL-21924_AC2 @D12 @D1 @D3 @D5
  Scenario: The offer arrives and a Pending usage contract exists
    Given a new negotiation on the Consumer side
    When the connector delivers the usage contract offer to the Consumer side
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "INITIATED"
    And the usage contract has side "CONSUMER"
    And the usage contract has lifecycleStatus "PENDING"
    And the usage contract has establishmentStatus "CREATED"
    And the usage contract has offerStatus "CREATED"
    And the usage contract has resourceDescriptionId "{asset}"
    And the offer in the UI backend has status "CREATED"

  @D36 @D9 @D55 @AC_SIMPL-30960_AC1
  Scenario: The UI backend offer has the decided fields
    Given a Consumer-side usage contract "created"
    When reader calls "ui offer get"
    Then the response status is 200
    And the response is a UI offer with the decided fields

  @D56 @E9 @AC_SIMPL-21924_AC2
  Scenario: The UI backend answers with the front end page
    Given a new negotiation on the Consumer side
    When the connector delivers an offer to the UI backend
    Then the response status is 201
    And the offer URL points at the front end page of this negotiation

  @D12 @D31 @negative
  Scenario: A second offer for the same negotiation
    Given a Consumer-side usage contract "created"
    When the connector delivers the usage contract offer to the Consumer side
    Then the response is the problem 409
    When the connector delivers an offer to the UI backend
    Then the response is the problem 409

  @D17 @D36 @negative
  Scenario Outline: A wrong hash or a forbidden status is refused by the Contract Manager
    Given a new negotiation on the Consumer side
    When connector calls "offer receipt" with the body field "<field>" set to "<value>"
    Then the response is the problem 400
    And no usage contract is stored for this negotiation
    And the UI backend has no offer for this negotiation

    Examples:
      | field  | value                                                            |
      | hash   | 0000000000000000000000000000000000000000000000000000000000000000 |
      | hash   | 8743b52063cd84097a65d1633f5c74f5                                 |
      | status | APPROVED                                                         |

  @D30 @D36 @negative
  Scenario: The Contract Manager refuses forbidden HTML
    Given a new negotiation on the Consumer side
    When the offer receipt carries the terms "<p>a</p><script>alert(1)</script>"
    Then the response is the problem 400
    And no usage contract is stored for this negotiation

  @D17 @D30 @D36 @negative
  Scenario Outline: The UI backend refuses a wrong hash or forbidden HTML
    Given a new negotiation on the Consumer side
    When contract-manager calls "ui offer create" with the body field "<field>" set to "<value>"
    Then the response is the problem 400
    And the UI backend has no offer for this negotiation

    Examples:
      | field         | value                                                            |
      | hash          | 0000000000000000000000000000000000000000000000000000000000000000 |

  @D30 @D36 @negative
  Scenario: The UI backend refuses forbidden HTML with a matching hash
    Given a new negotiation on the Consumer side
    When the UI backend receives the terms "<p>a</p><script>alert(1)</script>"
    Then the response is the problem 400
    And the UI backend has no offer for this negotiation

  @D48 @D50 @negative
  Scenario Outline: Only the connector key delivers offers
    Given a new negotiation on the Consumer side
    When <caller> calls "offer receipt"
    Then the response is the problem <status>
    And no usage contract is stored for this negotiation

    Examples:
      | caller     | status |
      | ui-backend | 403    |
      | writer     | 401    |

  @D26 @E3 @negative
  Scenario Outline: The UI backend accepts only the Contract Manager key on offer creation
    Given a new negotiation on the Consumer side
    When <caller> calls "ui offer create"
    Then the response is the problem 401
    And the UI backend has no offer for this negotiation

    Examples:
      | caller    |
      | no key    |
      | wrong key |
      | writer    |

  @D29 @D61 @negative
  Scenario: The UI backend refuses another Content-Type
    Given a new negotiation on the Consumer side
    When contract-manager calls "ui offer create" with Content-Type "text/plain"
    Then the response is the problem 415
    And the UI backend has no offer for this negotiation
