Feature: Authorisation, errors, check order and health (cross-cutting)

  @D50 @D26 @OWASP-02 @negative
  Scenario Outline: An API key reaches only its caller's operations
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>"
    Then the response is the problem 403

    Examples:
      | caller     | operation          |
      | plain      | existence check    |
      | plain      | create offer       |
      | plain      | get agreement      |
      | monitoring | existence check    |
      | monitoring | verification       |
      | ui-backend | create offer       |
      | ui-backend | offer receipt      |
      | ui-backend | issue              |
      | ui-backend | status update      |
      | ui-backend | agreements search  |
      | ui-backend | verification       |
      | connector  | accept             |
      | connector  | reject             |
      | monitoring | agreements search  |
      | ui-backend | lifecycle message  |

  @D26 @OWA-API2 @negative
  Scenario Outline: Service operations need an API key
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>"
    Then the response is the problem 401

    Examples:
      | caller   | operation          |
      | no key   | get agreement      |
      | no key   | agreements search  |
      | no key   | verification       |
      | no key   | offer receipt      |
      | no key   | issue              |
      | no key   | status update      |
      | no key   | lifecycle message  |
      | writer   | verification       |

  @D26 @OWA-API2 @negative
  Scenario Outline: User operations need a valid token
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>"
    Then the response is the problem 401

    Examples:
      | caller         | operation        |
      | no token       | details          |
      | tampered token | details          |
      | no token       | lifecycle action |
      | tampered token | ui offer list    |

  @D26 @E2 @OWT-A07 @slow @negative
  Scenario: An expired token is refused
    When an expired token calls the usage contract list
    Then the response is the problem 401

  @D60 @API-X01 @negative
  Scenario Outline: The first problem in the decided order is answered
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>" with <extra>
    Then the response is the problem <status>

    Examples:
      | caller | operation        | extra                                     | status |
      | no key | existence check  | method GET                                | 401    |
      | no key | existence check  | Content-Type "text/plain"                 | 401    |
      | plain  | existence check  | Content-Type "text/plain"                 | 403    |
      | plain  | existence check  | Accept "application/xml"                  | 403    |
      | plain  | existence check  | an invalid JSON body                      | 403    |
      | reader | lifecycle action | an invalid JSON body                      | 403    |
      | connector | existence check | Accept "application/xml"               | 406    |
      | connector | existence check | a body over 2 MiB                      | 413    |

  @D29 @D57 @negative
  Scenario Outline: Another Accept type is refused
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>" with Accept "application/xml"
    Then the response is the problem 406

    Examples:
      | caller    | operation     |
      | connector | get agreement |
      | reader    | list          |
      | reader    | ui offer list |

  @D29 @negative
  Scenario Outline: Allowed Accept types
    When reader calls "list" with Accept "<type>"
    Then the response status is 200

    Examples:
      | type             |
      | */*              |
      | application/json |

  @D31 @D36 @Q3 @NFR-04 @negative
  Scenario Outline: A JSON body over 2 MiB
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>" with a body over 2 MiB
    Then the response is the problem 413

    Examples:
      | caller    | operation        |
      | connector | create offer     |
      | connector | offer receipt    |
      | writer    | lifecycle action |

  @D61 @API-X03 @API-X04 @negative
  Scenario Outline: Unreadable input never gives a server error
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>" with an invalid JSON body
    Then the response is the problem 400

    Examples:
      | caller    | operation        |
      | connector | verification     |
      | connector | offer receipt    |
      | connector | status update    |
      | writer    | lifecycle action |

  @API-X04 @D36 @negative
  Scenario Outline: Odd input is answered with a client error
    When <caller> sends <method> to the Contract Manager path "<path>"
    Then the response status is not a server error

    Examples:
      | caller    | method | path                                      |
      | reader    | GET    | /usageContracts/%00                       |
      | reader    | GET    | /usageContracts/bad_id                    |
      | reader    | GET    | /usageContracts?resourceName=%27%20OR%201%3D1-- |
      | connector | GET    | /agreements/%27%20OR%201%3D1--            |

  @D60 @D63 @negative
  Scenario: An unknown path
    When connector sends GET to the Contract Manager path "/nothing/here"
    Then the response is the problem 404

  @D27 @E7
  Scenario Outline: The correlation id is echoed, also in problems
    Given a new negotiation on the Provider side
    When <caller> calls "<operation>" with the correlation id "abc"
    Then the response echoes the correlation id

    Examples:
      | caller    | operation     |
      | reader    | list          |
      | reader    | details       |
      | no key    | get agreement |

  @E7
  Scenario: A correlation id is generated when none is sent
    When reader calls "list"
    Then the response carries a generated correlation id

  @D52 @E1 @NFR-07 @OWASP-06
  Scenario Outline: Health needs no credentials and shows no details
    When anyone asks the health of the <service>
    Then the health is UP with the liveness and readiness groups and no details

    Examples:
      | service          |
      | Contract Manager |
      | UI backend       |

  @D52 @NFR-07 @store-down
  Scenario: Health shows that the store is down
    When anyone asks the health of the Contract Manager without its store
    Then the health is not UP

  @D52 @OWA-API8 @negative
  Scenario: No CORS headers
    When a browser from another origin asks for the usage contract list
    Then the response carries no CORS headers
