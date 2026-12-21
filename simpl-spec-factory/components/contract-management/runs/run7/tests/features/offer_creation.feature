Feature: The Provider creates the usage contract offer

  @AC_SIMPL-19829_AC1 @D12 @D38 @D13 @D9 @D4
  Scenario: A valid request creates the offer and sends it to the connector
    Given a new negotiation
    When the Provider creates the usage contract offer
    Then the response status is 201
    And the response field "status" is "CREATED"
    And the response field "contractAgreementId" is "{agr}"
    And the response field "contractDefinitionId" is "{def}"
    And the connector receives a "OFFER_CREATED" notification
    And the notification payload field "contractNegotiationId" is "{cn}"
    And the notification payload field "contractAgreementId" is "{agr}"
    And the notification payload field "contractDefinitionId" is "{def}"
    And the notification payload field "contractOfferId" is "{offer}"
    And the notification payload field "assetId" is "{asset}"
    And the notification payload field "providerId" is "{provider}"
    And the notification payload field "consumerId" is "{consumer}"
    And the notification payload field "createdDate" is present
    And the notification payload field "humanReadable" is "{html}"
    And the notification payload field "hash" is "{hash}"
    And the usage contract shows
      | field                 | value          |
      | side                  | PROVIDER       |
      | establishmentStatus   | CREATED        |
      | lifecycleStatus       | PENDING        |
      | contractAgreementId   | {agr}          |
      | resourceDescriptionId | {asset}        |
      | resourceName          | {resourceName} |
      | providerName          | {providerName} |
      | consumerName          | {consumerName} |
      | createdDate           | <date>         |
      | lastUpdatedDate       | <date>         |
    And the usage contract has no null values

  @AC_SIMPL-19829_AC1 @D12
  Scenario: The optional fields may be left out
    Given a new negotiation
    When the connector calls operation "create" with changes
      | field           | value    |
      | contractOfferId | <remove> |
      | resourceName    | <remove> |
      | providerName    | <remove> |
      | consumerName    | <remove> |
    Then the response status is 201
    And the usage contract shows
      | resourceName | <absent> |
      | providerName | <absent> |

  @AC_SIMPL-19829_AC2 @D12 @D38 @D27 @negative
  Scenario Outline: A missing or invalid field gives 400 and creates no offer
    Given a new negotiation
    When the connector calls operation "create" with changes
      | field   | value   |
      | <field> | <value> |
    Then the response is a problem 400 "badRequest"
    And the problem names the field "<field>"
    And no usage contract is stored for the negotiation

    Examples:
      | field         | value                                                              |
      | assetId       | <remove>                                                           |
      | providerId    | <remove>                                                           |
      | consumerId    | <remove>                                                           |
      | humanReadable | <remove>                                                           |
      | hash          | <remove>                                                           |
      | hash          | 0000000000000000000000000000000000000000000000000000000000000000 |
      | hash          | 8743b52063cd84097a65d1633f5c74f5                                   |
      | assetId       | has space                                                          |
      | consumerId    | <repeat:129>                                                       |
      | resourceName  | <repeat:257>                                                       |
      | providerName  | bad\u0007name                                                      |
      | extraField    | x                                                                  |

  @AC_SIMPL-19829_AC2 @D12 @negative
  Scenario: A missing contract negotiation id gives 400
    Given a new negotiation
    When the connector calls operation "create" with changes
      | field                 | value    |
      | contractNegotiationId | <remove> |
    Then the response is a problem 400 "badRequest"
    And the problem names the field "contractNegotiationId"

  @AC_SIMPL-19829_AC2 @D30 @D38 @negative
  Scenario: Terms with content outside the allow list are refused
    Given a new negotiation
    And the human-readable terms are "<p>x</p><script>alert(1)</script>"
    When the Provider creates the usage contract offer
    Then the response is a problem 400 "badRequest"
    And no usage contract is stored for the negotiation

  @AC_SIMPL-19829_AC2 @D36 @D57 @negative
  Scenario: An invalid contract definition id in the path gives 400
    Given a new negotiation
    When the connector posts the "create" body to "/credentials/agreements/{agr}/definitions/bad_def!/create"
    Then the response status is 400

  @D12 @D31 @negative
  Scenario: Creating the same offer twice gives 409
    Given a Provider usage contract that is "created"
    When the Provider creates the usage contract offer
    Then the response is a problem 409 "conflict"

  @D12 @D31 @negative
  Scenario: A contract agreement id that belongs to another usage contract gives 409
    Given a Provider usage contract that is "created"
    And another negotiation reuses the contract agreement id
    When the Provider creates the usage contract offer
    Then the response is a problem 409 "conflict"
    And no usage contract is stored for the negotiation

  @D12 @D6 @negative
  Scenario Outline: A usage contract that is terminated or past CREATED cannot get an offer
    Given a Provider usage contract that is "<state>"
    And the next create call uses a new contract agreement id
    When the Provider creates the usage contract offer
    Then the response is a problem 409 "conflict"

    Examples:
      | state               |
      | terminated-offer    |
      | terminated-by-check |
      | signed              |
      | active              |

  @AC_SIMPL-19829_AC3 @D26 @negative
  Scenario Outline: A missing or wrong API key creates no offer
    Given a new negotiation
    When <actor> calls operation "create"
    Then the response is a problem 401 "unauthorized"
    And no usage contract is stored for the negotiation

    Examples:
      | actor                        |
      | a caller without credentials |
      | a wrong key                  |
      | the writer                   |

  @AC_SIMPL-19829_AC4 @D60 @negative
  Scenario Outline: An unsupported method gives 405
    Given a new negotiation
    When the connector sends "<method>" to "/credentials/agreements/{agr}/definitions/{def}/create"
    Then the response is a problem 405 "methodNotAllowed"
    And the Allow header contains "POST"
    And no usage contract is stored for the negotiation

    Examples:
      | method |
      | GET    |
      | DELETE |

  @AC_SIMPL-19829_AC5 @D29 @D61 @negative
  Scenario Outline: An unsupported or missing Content-Type gives 415
    Given a new negotiation
    When the connector calls operation "create" with a "<kind>" body
    Then the response is a problem 415 "unsupportedMediaType"
    And no usage contract is stored for the negotiation

    Examples:
      | kind            |
      | text-plain      |
      | no-content-type |
