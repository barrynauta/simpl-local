Feature: Authentication, authorisation, errors, limits and health

  @D26 @negative
  Scenario Outline: Every operation refuses a caller without credentials
    Given a new negotiation
    When a caller without credentials calls operation "<op>"
    Then the response is a problem 401 "unauthorized"

    Examples:
      | op              |
      | search          |
      | billing-search  |
      | create          |
      | issue           |
      | status          |
      | agreement       |
      | file            |
      | verification    |
      | offer-receipt   |
      | cm-accept       |
      | message         |
      | list            |
      | details         |
      | action          |
      | statistics      |
      | upload          |
      | ui-offer-create |
      | ui-list         |
      | ui-get          |
      | ui-accept       |

  @D26 @negative
  Scenario Outline: A wrong kind of credential or a wrong key is refused
    Given a new negotiation
    When <actor> calls operation "<op>"
    Then the response is a problem 401 "unauthorized"

    Examples:
      | actor                          | op              |
      | a wrong key                    | create          |
      | the writer                     | search          |
      | the writer                     | message         |
      | the connector                  | details         |
      | the connector                  | action          |
      | a wrong key                    | ui-offer-create |
      | the writer                     | ui-offer-create |
      | the Contract Manager key       | ui-list         |
      | a caller with a tampered token | action          |
      | a caller with a tampered token | ui-list         |
      | a caller with a garbage token  | ui-get          |

  @D26 @E2 @slow @negative
  Scenario: An expired token gives 401
    When a caller with an expired token calls operation "list"
    Then the response is a problem 401 "unauthorized"

  @D26 @BLG-hdr-case
  Scenario: Header names are case-insensitive
    Given a new negotiation
    When a caller without credentials calls operation "statistics" with header "x-api-key" set to "{monitoringKey}"
    Then the response status is 200

  @D50 @negative
  Scenario Outline: An API key reaches only the operations of its caller
    Given a new negotiation
    When <actor> calls operation "<op>"
    Then the response is a problem 403 "forbidden"

    Examples:
      | actor              | op             |
      | the plain key      | search         |
      | the plain key      | billing-search |
      | the plain key      | create         |
      | the plain key      | cm-accept      |
      | the monitoring key | search         |
      | the monitoring key | agreement      |
      | the monitoring key | verification   |
      | the UI backend key | create         |
      | the UI backend key | issue          |
      | the UI backend key | status         |
      | the UI backend key | file           |
      | the UI backend key | offer-receipt  |
      | the UI backend key | message        |
      | the connector      | cm-accept      |
      | the connector      | cm-reject      |

  @D26 @negative
  Scenario Outline: A user without a role gets 403 on every user operation
    Given a new negotiation
    When the user without a role calls operation "<op>"
    Then the response is a problem 403 "forbidden"

    Examples:
      | op        |
      | list      |
      | details   |
      | action    |
      | upload    |
      | ui-list   |
      | ui-get    |
      | ui-accept |
      | ui-reject |

  @D26 @negative
  Scenario Outline: A reader gets 403 on every change
    Given a new negotiation
    When the reader calls operation "<op>"
    Then the response is a problem 403 "forbidden"

    Examples:
      | op        |
      | action    |
      | upload    |
      | ui-accept |
      | ui-reject |

  @D60 @API-X01 @negative
  Scenario Outline: The first problem in the order of checks is answered
    Given a new negotiation
    When <actor> calls operation "<op>" with a "<kind>" body
    Then the response is a problem <status> "<type>"

    Examples:
      | actor                        | op     | kind                 | status | type                 |
      | a caller without credentials | search | text-plain           | 401    | unauthorized         |
      | the plain key                | search | text-plain           | 403    | forbidden            |
      | the plain key                | search | not-json             | 403    | forbidden            |
      | the reader                   | action | not-json             | 403    | forbidden            |
      | the connector                | search | oversized-text-plain | 415    | unsupportedMediaType |
      | the connector                | search | oversized            | 413    | payloadTooLarge      |
      | the connector                | status | not-json             | 400    | badRequest           |

  @D60 @API-X01 @negative
  Scenario: A method that is not declared is answered before the Accept header
    Given a new negotiation
    When the connector sends "DELETE" to "/agreements/{cn}/search" accepting "application/xml"
    Then the response is a problem 405 "methodNotAllowed"

  @D60 @API-X01 @negative
  Scenario: Validation comes before the missing object and the missing object before the state
    Given a new negotiation
    When the writer calls operation "action" with changes
      | field  | value    |
      | reason | <remove> |
    Then the response is a problem 400 "badRequest"
    When the writer calls operation "action"
    Then the response is a problem 404 "notFound"

  @D60 @D63 @API-X01 @negative
  Scenario Outline: An unknown path gives 404 to a caller with credentials and 401 without
    When <actor> sends "GET" to "<path>"
    Then the response is a problem <status> "<type>"

    Examples:
      | actor                        | path               | status | type         |
      | the connector                | /nothing-here      | 404    | notFound     |
      | the writer                   | ui:/nothing-here   | 404    | notFound     |
      | a caller without credentials | /nothing-here      | 401    | unauthorized |

  @D37 @D63 @D57 @negative
  Scenario Outline: The retired update operation answers 405 to every authenticated caller
    Given a new negotiation
    When <actor> sends "PUT" to "/contractOffers/{cn}/update"
    Then the response is a problem 405 "methodNotAllowed"
    And the Allow header contains "PATCH"

    Examples:
      | actor              |
      | the connector      |
      | the UI backend key |
      | the plain key      |

  @D37 @D63 @negative
  Scenario: The retired update operation without credentials gives 401
    Given a new negotiation
    When a caller without credentials sends "PUT" to "/contractOffers/{cn}/update"
    Then the response is a problem 401 "unauthorized"

  @D29 @D36 @API-37 @negative
  Scenario Outline: An Accept header that cannot be served gives 406
    Given a new negotiation
    When <actor> calls operation "<op>" with header "Accept" set to "application/xml"
    Then the response is a problem 406 "notAcceptable"

    Examples:
      | actor              | op            |
      | the connector      | search        |
      | the connector      | agreement     |
      | the connector      | offer-receipt |
      | the writer         | list          |
      | the writer         | ui-list       |
      | the monitoring key | statistics    |

  @D29 @D61 @negative
  Scenario Outline: A wrong Content-Type gives 415
    Given a new negotiation
    When <actor> calls operation "<op>" with a "text-plain" body
    Then the response is a problem 415 "unsupportedMediaType"

    Examples:
      | actor         | op             |
      | the connector | billing-search |
      | the connector | status         |
      | the connector | verification   |
      | the connector | offer-receipt  |
      | the connector | message        |
      | the writer    | action         |

  @D31 @Q3 @NFR-04 @negative
  Scenario Outline: A JSON body above 2 MiB gives 413
    Given a new negotiation
    When <actor> calls operation "<op>" with a "oversized" body
    Then the response is a problem 413 "payloadTooLarge"

    Examples:
      | actor                    | op              |
      | the connector            | create          |
      | the connector            | verification    |
      | the connector            | offer-receipt   |
      | the writer               | action          |
      | the Contract Manager key | ui-offer-create |

  @D36 @negative
  Scenario Outline: An invalid contract negotiation id in a path gives 400
    When <actor> sends "<method>" to "<path>"
    Then the response is a problem 400 "badRequest"

    Examples:
      | actor      | method | path                       |
      | the writer | GET    | /usageContracts/bad_id!    |
      | the writer | GET    | ui:/contractOffers/bad_id! |

  @D27 @BLG-err-problem @BLG-err-sanit @API-X03 @negative
  Scenario: A problem is complete and does not leak internals
    Given a new negotiation
    When the connector calls operation "search" with a "not-json" body
    Then the response is a problem 400 "badRequest"
    And a 400 answer lists its errors

  @E7 @D27 @MSV-09
  Scenario: A given correlation id is returned in the header and in the problem
    Given a new negotiation
    When the usual caller calls operation "agreement" with header "X-Correlation-Id" set to "given-{uid}"
    Then the response header "X-Correlation-Id" equals the sent value
    And the response is a problem 404 "notFound"

  @E7 @negative
  Scenario Outline: A missing or invalid correlation id is replaced
    Given a new negotiation
    When the usual caller calls operation "agreement" with header "X-Correlation-Id" set to "<value>"
    Then the response carries a new correlation id
    And the response is a problem 404 "notFound"

    Examples:
      | value        |
      |              |
      | bad_value!   |
      | <repeat:65>  |

  @E1 @D52 @NFR-07 @BLG-hlth-res @MACH-08
  Scenario Outline: Health is public, shows no details and sends no CORS headers
    When health is asked from the <service>
    Then health is up without details
    And the response has no CORS headers

    Examples:
      | service             |
      | Contract Manager    |
      | Contract UI backend |

  @D52 @OWA-API8
  Scenario: No operation sends CORS headers
    When a browser of another origin reads the usage contracts
    Then the response has no CORS headers
