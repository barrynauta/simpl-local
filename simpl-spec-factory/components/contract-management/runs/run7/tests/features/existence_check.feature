Feature: Existence check of a usage contract (POST /agreements/{contractNegotiationId}/search)

  @AC_SIMPL-19824_AC1 @D11 @D13
  Scenario: No active usage contract is found and establishment continues
    Given a new negotiation
    When the existence check runs
    Then the response status is 200
    And the response field "activeContractFound" is "false"
    And the response field "contractAgreementId" is absent
    And the connector receives a "EXISTENCE_CHECK_COMPLETED" notification
    And the notification payload field "activeContractFound" is "false"
    And the usage contract shows
      | field                  | value      |
      | side                   | PROVIDER   |
      | establishmentStatus    | INITIATED  |
      | lifecycleStatus        | PENDING    |
      | processStatus          | NONE       |
      | resourceDescriptionId  | {asset}    |
      | consumerId             | {consumer} |
    When the Provider creates the usage contract offer
    Then the response status is 201

  @AC_SIMPL-19824_AC2 @D11 @D13 @D6
  Scenario Outline: An active usage contract for the same Consumer and resource stops the establishment
    Given a Provider usage contract that is "<state>"
    And a second negotiation for the same Consumer and resource
    When the existence check runs
    Then the response status is 200
    And the response field "activeContractFound" is "true"
    And the response field "contractAgreementId" is "<agreement>"
    And the response field "contractDefinitionId" is "{firstDef}"
    And the connector receives a "EXISTENCE_CHECK_COMPLETED" notification
    And the notification payload field "activeContractFound" is "true"
    And the notification payload field "contractAgreementId" is "<agreement>"
    And the usage contract shows
      | establishmentStatus | TERMINATED |
      | lifecycleStatus     | TERMINATED |

    Examples:
      | state     | agreement |
      | active    | {firstAgr} |
      | suspended | {firstAgr} |

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: An active usage contract counts only for the same Consumer and the same resource
    Given a Provider usage contract that is "active"
    And a second negotiation that shares only the <shared> with the first
    When the existence check runs
    Then the response status is 200
    And the response field "activeContractFound" is "false"

    Examples:
      | shared   |
      | Consumer |
      | resource |

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: An optional filter that does not match leaves the active usage contract out
    Given a Provider usage contract that is "active"
    And a second negotiation for the same Consumer and resource
    When the connector calls operation "search" with changes
      | field   | value   |
      | <field> | <value> |
    Then the response status is 200
    And the response field "activeContractFound" is "false"

    Examples:
      | field                | value                                |
      | contractAgreementId  | 00000000-0000-4000-8000-000000000000 |
      | contractDefinitionId | def-other                            |
      | providerId           | did:web:provider-other               |

  @AC_SIMPL-19824_AC1 @D11
  Scenario Outline: A usage contract that is not active does not count
    Given a Provider usage contract that is "<state>"
    And a second negotiation for the same Consumer and resource
    When the existence check runs
    Then the response status is 200
    And the response field "activeContractFound" is "false"

    Examples:
      | state      |
      | created    |
      | signed     |
      | revoked    |
      | terminated |

  @AC_SIMPL-19824_AC1 @D11
  Scenario: A repeated check leaves an existing record as it is
    Given a Provider usage contract that is "created"
    When the existence check runs
    Then the response status is 200
    And the usage contract shows
      | establishmentStatus | CREATED |

  @AC_SIMPL-19824_AC1 @D11
  Scenario: The optional fields of the check are accepted
    Given a new negotiation
    When the connector calls operation "search" with changes
      | field                | value      |
      | contractAgreementId  | {agr}      |
      | contractDefinitionId | {def}      |
      | providerId           | {provider} |
    Then the response status is 200

  @AC_SIMPL-19824_AC3 @D11 @D27 @negative
  Scenario Outline: A missing or invalid parameter gives 400 and stores nothing
    Given a new negotiation
    When the connector calls operation "search" with changes
      | field   | value   |
      | <field> | <value> |
    Then the response is a problem 400 "badRequest"
    And the problem names the field "<field>"
    And no usage contract is stored for the negotiation

    Examples:
      | field      | value        |
      | consumerId | <remove>     |
      | assetId    | <remove>     |
      | consumerId | bad_id!      |
      | assetId    | <repeat:129> |
      | assetId    | <json:5>     |
      | unknownOne | x            |

  @AC_SIMPL-19824_AC1 @D31 @NFR-04
  Scenario: An id of 128 characters is accepted
    Given a new negotiation
    When the connector calls operation "search" with changes
      | field   | value        |
      | assetId | <repeat:128> |
    Then the response status is 200

  @AC_SIMPL-19824_AC3 @D36 @negative
  Scenario: An invalid contract negotiation id in the path gives 400
    When the connector posts the "search" body to "/agreements/bad_id!/search"
    Then the response status is 400

  @D61 @API-X02 @API-X03 @negative
  Scenario Outline: A body that cannot be read is refused and nothing is stored
    Given a new negotiation
    When the connector calls operation "search" with a "<kind>" body
    Then the response is a problem <status> "<type>"
    And a 400 answer lists its errors
    And no usage contract is stored for the negotiation

    @AC_SIMPL-19824_AC3
    Examples:
      | kind            | status | type                 |
      | not-json        | 400    | badRequest           |
      | array-root      | 400    | badRequest           |

    Examples:
      | kind            | status | type                 |
      | no-content-type | 415    | unsupportedMediaType |
      | text-plain      | 415    | unsupportedMediaType |

  @AC_SIMPL-19824_AC4 @D26 @D27 @negative
  Scenario Outline: A missing or wrong API key gives 401 and stores nothing
    Given a new negotiation
    When <actor> calls operation "search"
    Then the response is a problem 401 "unauthorized"
    And no usage contract is stored for the negotiation

    Examples:
      | actor                        |
      | a caller without credentials |
      | a wrong key                  |

  @AC_SIMPL-19824_AC5 @D27 @D60 @negative
  Scenario Outline: A method that the path does not allow gives 405
    Given a new negotiation
    When the connector sends "<method>" to "/agreements/{cn}/search"
    Then the response is a problem 405 "methodNotAllowed"
    And the Allow header contains "POST"
    And no usage contract is stored for the negotiation

    Examples:
      | method |
      | GET    |
      | PUT    |
      | DELETE |

  @AC_SIMPL-19824_AC1 @D13 @D32 @serial
  Scenario: A failing connector does not undo the check and the notification is retried
    Given a new negotiation
    And the neighbour "connector" is in mode "FAIL_500"
    When the existence check runs
    Then the response status is 200
    And the connector was tried at least 2 times with the notification
    And the usage contract shows
      | establishmentStatus | INITIATED |

  @E7 @Q7 @D13
  Scenario: The correlation id and the trace context reach the connector
    Given a new negotiation
    When the existence check runs with correlation id "trace-{uid}" and a trace context
    Then the response status is 200
    And the connector call for this negotiation carries the correlation id "trace-{uid}"
    And the connector call for this negotiation carries the same trace
