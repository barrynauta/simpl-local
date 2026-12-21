Feature: Provider creates the usage contract offer (SIMPL-19829)

  @AC_SIMPL-19829_AC1 @D12 @D38 @D13 @D2 @D4 @D67
  Scenario: Successful creation
    Given a new negotiation on the Provider side
    When the connector creates the usage contract offer
    Then the response status is 201
    And the response field "status" is "CREATED"
    And the response field "contractAgreementId" is "{ca}"
    And the response field "contractDefinitionId" is "{cd}"
    And the connector received a "OFFER_CREATED" notification
    And the notification payload has the fields "contractNegotiationId, contractAgreementId, contractDefinitionId, contractOfferId, assetId, providerId, consumerId, createdDate, humanReadable, hash"
    And the notification payload field "hash" is "{hash}"
    And the usage contract has establishmentStatus "CREATED"
    And the usage contract has side "PROVIDER"
    And the usage contract has resourceDescriptionId "{asset}"
    And the usage contract has resourceName "{resource}"
    And the usage contract has lifecycleStatus "PENDING"
    And the usage contract has processStatus "NONE"
    And the usage contract has a UTC createdDate

  @AC_SIMPL-19829_AC1 @D12 @D6
  Scenario: Creation moves an INITIATED record to CREATED
    Given a Provider-side usage contract "initiated"
    When the connector creates the usage contract offer
    Then the response status is 201
    And the usage contract has establishmentStatus "CREATED"

  @AC_SIMPL-19829_AC2 @D12 @D38 @D27 @negative
  Scenario Outline: A required field is missing
    Given a new negotiation on the Provider side
    When connector calls "create offer" with the body field "<field>" removed
    Then the response is the problem 400
    And the problem names the field "<field>"
    And no usage contract is stored for this negotiation
    And the connector received no "OFFER_CREATED" notification

    Examples:
      | field                 |
      | contractNegotiationId |
      | assetId               |
      | providerId            |
      | consumerId            |
      | humanReadable         |
      | hash                  |

  @AC_SIMPL-19829_AC2 @D12 @D38 @D36 @D31 @D17 @OWA-API3 @negative
  Scenario Outline: A field has an invalid value or is unknown
    Given a new negotiation on the Provider side
    When connector calls "create offer" with the body field "<field>" set to "<value>"
    Then the response is the problem 400
    And the usage contract list has nothing with this resource name

    Examples:
      | field                 | value          |
      | contractNegotiationId | bad_id         |
      | assetId               | bad id         |
      | consumerId            | bad id         |
      | hash                  | 8743b52063cd84097a65d1633f5c74f5 |
      | hash                  | 0000000000000000000000000000000000000000000000000000000000000000 |
      | status                | FINALIZED      |
      | providerId            | bad id         |
      | contractNegotiationId | {id129}        |

  @D31 @D30 @D12 @AC_SIMPL-19829_AC2 @Q3 @negative
  Scenario Outline: A name that is too long or has a control character
    Given a new negotiation on the Provider side
    When connector calls "create offer" with the body field "<field>" set to "<value>"
    Then the response is the problem 400
    And no usage contract is stored for this negotiation

    Examples:
      | field        | value     |
      | resourceName | {name257} |
      | providerName | {control} |

  @D30 @D38 @AC_SIMPL-19829_AC2 @OWT-A05 @negative
  Scenario Outline: Terms outside the allow list are refused
    Given a new negotiation on the Provider side
    When the create call carries the terms "<html>"
    Then the response is the problem 400
    And no usage contract is stored for this negotiation

    Examples:
      | html                                  |
      | <p>a</p><script>alert(1)</script>     |
      | <img src='x'>                         |
      | <p><a href='http://evil.test'>x</a></p> |
      | <p onclick='x()'>a</p>                |
      | <iframe></iframe>                     |
      | <style>p{}</style>                    |
      | <form></form>                         |
      | <p style='color:red'>a</p>            |

  @D30 @AC_SIMPL-19829_AC1
  Scenario: Terms inside the allow list are accepted
    Given a new negotiation on the Provider side
    When the create call carries the terms "<h1>T</h1><ul><li><strong>a</strong> <em>b</em></li></ul><table><thead><tr><th rowspan='1'>c</th></tr></thead></table><div><span>d</span><br></div>"
    Then the response status is 201

  @D31 @Q3 @NFR-04 @AC_SIMPL-19829_AC2 @negative
  Scenario: humanReadable over 1 MiB
    Given a new negotiation on the Provider side
    When the create call carries terms of 1048577 bytes
    Then the response is the problem 400
    And no usage contract is stored for this negotiation

  @D31 @Q3 @NFR-04 @AC_SIMPL-19829_AC1
  Scenario: humanReadable of exactly 1 MiB
    Given a new negotiation on the Provider side
    When the create call carries terms of 1048576 bytes
    Then the response status is 201

  @AC_SIMPL-19829_AC2 @D12 @D57 @negative
  Scenario Outline: A path parameter is invalid
    Given a new negotiation on the Provider side
    And the <what> id of the connector call is "<value>"
    When the connector creates the usage contract offer
    Then the response is the problem 400
    And no usage contract is stored for this negotiation

    Examples:
      | what       | value      |
      | agreement  | not-a-uuid |
      | definition | bad_def    |

  @D12 @D27 @negative @AC_SIMPL-19829_AC2
  Scenario: The agreement id already belongs to a usage contract
    Given a Provider-side usage contract "created"
    When connector calls "create offer" with the body field "contractNegotiationId" set to "other-{uid}"
    Then the response is the problem 409

  @D12 @D6 @negative @AC_SIMPL-19829_AC2
  Scenario Outline: The record is past CREATED or terminated
    Given a Provider-side usage contract "<state>"
    When the connector creates the usage contract offer
    Then the response is the problem 409

    Examples:
      | state                       |
      | awaiting confirmation       |
      | terminated before agreement |

  @AC_SIMPL-19829_AC3 @D26 @negative
  Scenario Outline: The API key is missing or invalid
    Given a new negotiation on the Provider side
    When <caller> calls "create offer"
    Then the response is the problem 401
    And no usage contract is stored for this negotiation

    Examples:
      | caller    |
      | no key    |
      | wrong key |
      | writer    |

  @AC_SIMPL-19829_AC4 @D60 @negative
  Scenario Outline: An unsupported method
    Given a new negotiation on the Provider side
    When connector calls "create offer" with method <method>
    Then the response is the problem 405
    And the response has an Allow header
    And no usage contract is stored for this negotiation

    Examples:
      | method |
      | GET    |
      | DELETE |

  @AC_SIMPL-19829_AC5 @D29 @D61 @API-X02 @negative
  Scenario Outline: An unsupported or missing Content-Type
    Given a new negotiation on the Provider side
    When connector calls "create offer" with Content-Type "<type>"
    Then the response is the problem 415
    And no usage contract is stored for this negotiation

    Examples:
      | type            |
      | text/plain      |
      | application/xml |
      | none            |

  @AC_SIMPL-19829_AC6 @D27 @store-down @negative
  Scenario: The store is down
    Given the Contract Manager without its store
    And a new negotiation on the Provider side
    When the connector creates the usage contract offer
    Then the response is the problem 500
