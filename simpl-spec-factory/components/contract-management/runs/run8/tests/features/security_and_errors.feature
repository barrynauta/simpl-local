Feature: Authentication, authorisation, media types, limits and error format

  @D26 @D27 @OWA-API2 @OWA-API5 @OWASP-02 @negative
  Scenario Outline: Every operation needs credentials
    When nobody calls the operation <operation>
    Then the answer is a 401 problem

    Examples:
      | operation         |
      | search            |
      | agreements-search |
      | agreement         |
      | agreement-file    |
      | create            |
      | issue             |
      | status            |
      | verification      |
      | offer-receipt     |
      | lifecycle-message |
      | cm-decide         |
      | statistics        |
      | list              |
      | details           |
      | action            |
      | upload            |
      | ui-create         |
      | ui-list           |
      | ui-get            |
      | ui-decide         |

  @D26 @E3 @OWA-API2 @negative
  Scenario Outline: The wrong kind of credential gives 401
    When <caller> calls the operation <operation>
    Then the answer is a 401 problem

    Examples:
      | caller               | operation     |
      | wrong-key            | create        |
      | wrong-key            | ui-create     |
      | contract-manager-key | search        |
      | connector-key        | ui-create     |
      | cm-writer            | search        |
      | cm-writer            | create        |
      | cm-writer            | ui-create     |
      | connector-key        | list          |
      | connector-key        | action        |
      | connector-key        | ui-list       |
      | ui-backend-key       | ui-decide     |
      | tampered-token       | list          |
      | tampered-token       | ui-list       |
      | unsigned-token       | list          |
      | unsigned-token       | action        |

  @D26 @E2 @OWT-A07 @slow @negative
  Scenario: An expired token gives 401
    Given an access token of cm-writer that has expired
    When the expired token calls the operation list
    Then the answer is a 401 problem
    When the expired token calls the operation ui-list
    Then the answer is a 401 problem

  @D50 @E3 @OWA-API5 @negative
  Scenario Outline: An API key reaches only its caller's operations
    When <caller> calls the operation <operation>
    Then the answer is a 403 problem

    Examples:
      | caller         | operation         |
      | plain-key      | search            |
      | plain-key      | agreements-search |
      | plain-key      | agreement         |
      | plain-key      | create            |
      | plain-key      | issue             |
      | plain-key      | status            |
      | plain-key      | verification      |
      | plain-key      | offer-receipt     |
      | plain-key      | lifecycle-message |
      | plain-key      | cm-decide         |
      | ui-backend-key | search            |
      | ui-backend-key | create            |
      | ui-backend-key | offer-receipt     |
      | ui-backend-key | lifecycle-message |
      | monitoring-key | agreement         |
      | monitoring-key | verification      |
      | connector-key  | cm-decide         |

  @D26 @OWA-API5 @negative
  Scenario Outline: A user without the role gets 403
    When <caller> calls the operation <operation>
    Then the answer is a 403 problem

    Examples:
      | caller    | operation |
      | cm-norole | action    |
      | cm-norole | upload    |
      | cm-norole | ui-decide |
      | cm-reader | action    |
      | cm-reader | upload    |
      | cm-reader | ui-decide |

  @D26
  Scenario Outline: A reader may read
    Given a Consumer-side usage contract in establishment status CREATED
    When cm-reader calls the operation <operation>
    Then the response status is 200

    Examples:
      | operation |
      | list      |
      | details   |
      | ui-list   |
      | ui-get    |

  @D26
  Scenario: API key header names are case-insensitive
    When the operation statistics is called with a lower case API key header
    Then the response status is 200

  @D29 @D60 @API-X01 @negative
  Scenario Outline: An unacceptable Accept header gives 406
    When the allowed caller calls the operation <operation> with Accept text/xml
    Then the answer is a 406 problem

    Examples:
      | operation     |
      | search        |
      | create        |
      | offer-receipt |
      | statistics    |
      | list          |
      | ui-list       |
      | ui-create     |

  @D29 @D61 @API-X02 @negative
  Scenario Outline: A wrong or missing Content-Type gives 415
    When the allowed caller calls the operation <operation> with <variant>
    Then the answer is a 415 problem

    Examples:
      | operation         | variant                 |
      | search            | no Content-Type         |
      | search            | Content-Type text/plain |
      | agreements-search | Content-Type text/plain |
      | status            | Content-Type text/plain |
      | verification      | no Content-Type         |
      | offer-receipt     | Content-Type text/plain |
      | lifecycle-message | no Content-Type         |
      | action            | Content-Type text/plain |
      | ui-create         | Content-Type text/plain |

  @D61 @D36 @D27 @API-X03 @API-X04 @negative
  Scenario Outline: Unreadable and unknown input gives 400
    When the allowed caller calls the operation <operation> with <variant>
    Then the answer is a 400 problem

    Examples:
      | operation         | variant                    |
      | search            | invalid JSON               |
      | create            | invalid JSON               |
      | verification      | invalid JSON               |
      | offer-receipt     | invalid JSON               |
      | action            | invalid JSON               |
      | lifecycle-message | invalid JSON               |
      | ui-create         | invalid JSON               |
      | create            | a JSON array as body       |
      | search            | a JSON array as body       |
      | status            | an unknown field           |
      | agreements-search | an unknown field           |
      | lifecycle-message | an unknown field           |
      | agreement         | an unknown query parameter |
      | statistics        | an unknown query parameter |
      | ui-get            | an unknown query parameter |

  @D31 @D36 @NFR-04 @Q3 @OWA-API4 @negative
  Scenario Outline: A JSON body over 2 MiB gives 413
    When the allowed caller calls the operation <operation> with a body over 2 MiB
    Then the answer is a 413 problem

    Examples:
      | operation     |
      | search        |
      | create        |
      | offer-receipt |
      | verification  |
      | ui-create     |

  @D60 @API-X01 @negative
  Scenario Outline: The first problem in the order of checks is answered
    When <caller> calls <operation> using <variant>
    Then the answer is a <status> problem

    Examples:
      | caller        | operation    | variant                                      | status |
      | nobody        | create       | invalid JSON                                 | 401    |
      | plain-key     | create       | invalid JSON                                 | 403    |
      | plain-key     | create       | Accept text/xml                              | 403    |
      | plain-key     | create       | Content-Type text/plain                      | 403    |
      | cm-reader     | action       | invalid JSON                                 | 403    |
      | cm-norole     | list         | an unknown query parameter                   | 403    |
      | connector-key | create       | Accept text/xml and Content-Type text/plain  | 406    |
      | connector-key | create       | Content-Type text/plain and invalid JSON     | 415    |
      | connector-key | status       | invalid JSON                                 | 400    |

  @D60 @D63 @negative
  Scenario Outline: A method the path does not declare gives 405
    When <caller> sends <method> to the path of <operation>
    Then the answer is a 405 problem
    And the response has the Allow header

    Examples:
      | caller        | method | operation     |
      | connector-key | DELETE | create        |
      | connector-key | GET    | issue         |
      | connector-key | PUT    | status        |
      | connector-key | DELETE | verification  |
      | connector-key | DELETE | agreement     |
      | cm-writer     | DELETE | details       |
      | cm-writer     | GET    | action        |
      | cm-writer     | DELETE | ui-get        |

  @D37 @D63 @D57 @negative
  Scenario Outline: The retired update operation answers 405 to every authenticated caller
    When <caller> sends PUT to the retired update path
    Then the answer is a 405 problem

    Examples:
      | caller         |
      | connector-key  |
      | ui-backend-key |
      | plain-key      |

  @D27 @E7 @OWASP-10 @negative
  Scenario: A problem repeats the generated correlation id
    When nobody calls the operation search
    Then the answer is a 401 problem
    And the response has a generated correlation id which the problem repeats

  @E7 @Q7
  Scenario: Correlation id and trace context reach the connector
    Given a new negotiation on the Provider side
    When the connector runs the existence check with correlation id and trace context
    Then the response echoes the correlation id
    And the connector notification carries the same correlation id and trace

  @Q7
  Scenario Outline: Request metrics are exposed for Prometheus
    Then the Prometheus metrics of the <service> show request figures

    Examples:
      | service             |
      | Contract Manager    |
      | Contract UI backend |

  @D52 @E1 @NFR-07 @BLG-hlth-res
  Scenario Outline: Health needs no credentials and shows no details
    When the <service> health is read
    Then health is UP with the liveness and readiness groups and no component details

    Examples:
      | service             |
      | Contract Manager    |
      | Contract UI backend |

  @D52 @OWA-API8
  Scenario Outline: No CORS headers are sent
    When a browser origin calls <operation> of another site
    Then no CORS header is sent

    Examples:
      | operation |
      | list      |
      | ui-list   |

  @D27 @store-down @negative @BLG-err-sanit
  Scenario Outline: Every operation that needs the store answers 500 without it
    When the operation <operation> is called on the Contract Manager without its store
    Then the answer is a 500 problem

    Examples:
      | operation         |
      | list              |
      | details           |
      | action            |
      | agreement         |
      | agreements-search |
      | verification      |
