Feature: Authentication, roles, API-key scopes, error format and order of checks
  Decisions D26 to D29, D36, D50: API keys for services, Keycloak tokens for users, one error format,
  one status code per situation, and the fixed order of checks 401, 405, 406, 415, 413, 400, 403, 404, 409.

  @D26 @E2 @OWASP-08 @negative @slow
  Scenario: An expired access token is refused with 401 by both services
    Given I hold an access token of "writer" that has expired
    When I send "GET /usageContracts" to the service "cm" with the expired token
    Then the response is a problem with status 401 and type "unauthorized"
    When I send "GET /contractOffers" to the service "ui" with the expired token
    Then the response is a problem with status 401 and type "unauthorized"

  @D26 @D27 @OWASP-02 @OWASP-08 @API-46 @API-47 @BLG-err-problem @negative
  Scenario Outline: An operation with an API key refuses a call without a valid key
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 401 and type "unauthorized"

    Examples:
      | op               | caller    |
      | search           | noAuth    |
      | search           | wrongKey  |
      | agreementsSearch | noAuth    |
      | agreementsSearch | wrongKey  |
      | create           | noAuth    |
      | create           | wrongKey  |
      | issue            | noAuth    |
      | issue            | wrongKey  |
      | status           | noAuth    |
      | status           | wrongKey  |
      | getAgreement     | noAuth    |
      | getAgreement     | wrongKey  |
      | getFile          | noAuth    |
      | getFile          | wrongKey  |
      | verifications    | noAuth    |
      | verifications    | wrongKey  |
      | offerReceipt     | noAuth    |
      | offerReceipt     | wrongKey  |
      | cmDecide         | noAuth    |
      | cmDecide         | wrongKey  |
      | lifecycleMessage | noAuth    |
      | lifecycleMessage | wrongKey  |
      | statistics       | noAuth    |
      | statistics       | wrongKey  |
      | uiOfferPost      | noAuth    |
      | uiOfferPost      | wrongKey  |
      | uiOfferPost      | connector |

  @D26 @OWASP-08 @negative
  Scenario Outline: A user operation refuses a missing, invalid or foreign token
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 401 and type "unauthorized"

    Examples:
      | op        | caller             |
      | usageList | noAuth             |
      | usageList | tamperedToken      |
      | usageList | garbageToken       |
      | usageList | unsignedToken      |
      | usageList | foreignIssuerToken |
      | usageGet  | noAuth             |
      | usageGet  | tamperedToken      |
      | actions   | noAuth             |
      | actions   | tamperedToken      |
      | actions   | foreignIssuerToken |
      | uiList    | noAuth             |
      | uiList    | tamperedToken      |
      | uiList    | unsignedToken      |
      | uiGet     | noAuth             |
      | uiGet     | garbageToken       |
      | uiDecide  | noAuth             |
      | uiDecide  | tamperedToken      |
      | uiDecide  | foreignIssuerToken |

  @D26 @OWASP-02 @negative
  Scenario Outline: A user without a role gets 403 on every user operation
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "norole"
    Then the response is a problem with status 403 and type "forbidden"

    Examples:
      | op        |
      | usageList |
      | usageGet  |
      | actions   |
      | uiList    |
      | uiGet     |
      | uiDecide  |

  @D26 @OWASP-02 @negative
  Scenario Outline: A user with the read role only gets 403 on a change
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "reader"
    Then the response is a problem with status 403 and type "forbidden"

    Examples:
      | op       |
      | actions  |
      | uiDecide |

  @D26 @OWASP-02
  Scenario Outline: A user with a role reads
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response status is 200

    Examples:
      | op        | caller |
      | usageList | reader |
      | usageList | writer |
      | uiList    | reader |
      | uiList    | writer |

  @D50 @D26 @OWASP-02 @negative
  Scenario Outline: An API key reaches only the operations of its caller
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 403 and type "forbidden"

    Examples:
      | op               | caller     |
      | search           | plain      |
      | search           | monitoring |
      | search           | uiBackend  |
      | agreementsSearch | plain      |
      | create           | plain      |
      | create           | uiBackend  |
      | issue            | plain      |
      | status           | plain      |
      | getAgreement     | plain      |
      | getFile          | plain      |
      | verifications    | plain      |
      | verifications    | uiBackend  |
      | offerReceipt     | plain      |
      | offerReceipt     | uiBackend  |
      | cmDecide         | connector  |
      | cmDecide         | plain      |
      | cmDecide         | monitoring |
      | lifecycleMessage | plain      |
      | lifecycleMessage | uiBackend  |
      | lifecycleMessage | monitoring |
      | statistics       | connector  |
      | statistics       | plain      |
      | statistics       | uiBackend  |

  @D50 @OWASP-02
  Scenario Outline: The API key of the caller is accepted on its own operation
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response status is one of "<codes>"

    Examples:
      | op         | caller     | codes |
      | search     | connector  | 200   |
      | statistics | monitoring | 200   |
      | cmDecide   | uiBackend  | 404   |

  @D28 @D29 @API-12 @negative
  Scenario Outline: A wrong method answers 405
    Given an unused "PROVIDER" usage contract "A"
    When I call with the method "<method>" the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 405 and type "methodNotAllowed"

    Examples:
      | op               | method | caller     |
      | search           | GET    | connector  |
      | search           | PUT    | connector  |
      | search           | DELETE | connector  |
      | agreementsSearch | PUT    | connector  |
      | agreementsSearch | DELETE | connector  |
      | create           | GET    | connector  |
      | create           | DELETE | connector  |
      | issue            | GET    | connector  |
      | status           | PUT    | connector  |
      | status           | GET    | connector  |
      | getAgreement     | DELETE | connector  |
      | getAgreement     | POST   | connector  |
      | getFile          | POST   | connector  |
      | verifications    | POST   | connector  |
      | verifications    | GET    | connector  |
      | offerReceipt     | GET    | connector  |
      | offerReceipt     | DELETE | connector  |
      | cmDecide         | GET    | uiBackend  |
      | cmDecide         | POST   | uiBackend  |
      | lifecycleMessage | GET    | connector  |
      | statistics       | POST   | monitoring |
      | usageList        | POST   | reader     |
      | usageList        | DELETE | writer     |
      | usageGet         | DELETE | writer     |
      | actions          | GET    | writer     |
      | uiOfferPost      | PUT    | uiKey      |
      | uiList           | POST   | writer     |
      | uiGet            | DELETE | writer     |
      | uiDecide         | GET    | writer     |

  @D37 @D28 @negative
  Scenario Outline: The retired update operation answers 405
    Given an unused "CONSUMER" usage contract "A"
    When I send the JSON body {"status": "APPROVED", "additionalInfo": "x"} with "PUT /contractOffers/{A.neg}/update" to the service "cm" as "<caller>"
    Then the response is a problem with status 405 and type "methodNotAllowed"

    Examples:
      | caller    |
      | connector |
      | uiBackend |

  @D28 @negative
  Scenario: 401 comes before 405
    Given an unused "PROVIDER" usage contract "A"
    When I call with the method "DELETE" the operation "search" for "A" as "noAuth"
    Then the response is a problem with status 401 and type "unauthorized"

  @D29 @API-37 @D28 @negative
  Scenario Outline: An Accept header the operation cannot satisfy answers 406
    Given an unused "PROVIDER" usage contract "A"
    And the next request accepts "application/xml"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 406 and type "notAcceptable"

    Examples:
      | op               | caller     |
      | search           | connector  |
      | agreementsSearch | connector  |
      | create           | connector  |
      | issue            | connector  |
      | status           | connector  |
      | getAgreement     | connector  |
      | getFile          | connector  |
      | verifications    | connector  |
      | offerReceipt     | connector  |
      | cmDecide         | uiBackend  |
      | lifecycleMessage | connector  |
      | statistics       | monitoring |
      | usageList        | reader     |
      | usageGet         | reader     |
      | actions          | writer     |
      | uiOfferPost      | uiKey      |
      | uiList           | reader     |
      | uiGet            | reader     |
      | uiDecide         | writer     |

  @D29 @API-37
  Scenario Outline: Accept any or JSON is accepted
    Given an unused "PROVIDER" usage contract "A"
    And the next request accepts "<accept>"
    When I call the operation "search" for "A" as "connector"
    Then the response status is 200
    And the response header "Content-Type" starts with "application/json"

    Examples:
      | accept           |
      | */*              |
      | application/json |

  @D28 @D29 @API-38 @negative
  Scenario Outline: A body in another media type answers 415
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the content type "text/plain"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 415 and type "unsupportedMediaType"

    Examples:
      | op               | caller    |
      | search           | connector |
      | agreementsSearch | connector |
      | create           | connector |
      | issue            | connector |
      | status           | connector |
      | verifications    | connector |
      | offerReceipt     | connector |
      | lifecycleMessage | connector |
      | actions          | writer    |
      | uiOfferPost      | uiKey     |

  @D28 @D29 @negative
  Scenario: A PATCH without a body ignores the Content-Type
    Given an unused "CONSUMER" usage contract "A"
    And the next request has the content type "text/plain"
    When I call the operation "cmDecide" for "A" as "uiBackend"
    Then the response is a problem with status 404 and type "notFound"

  @D28 @negative
  Scenario: 406 comes before 415
    Given an unused "PROVIDER" usage contract "A"
    And the next request accepts "application/xml"
    And the next request has the content type "text/plain"
    When I call the operation "search" for "A" as "connector"
    Then the response is a problem with status 406 and type "notAcceptable"

  @D28 @negative
  Scenario: 401 comes before 406
    Given an unused "PROVIDER" usage contract "A"
    And the next request accepts "application/xml"
    When I call the operation "search" for "A" as "noAuth"
    Then the response is a problem with status 401 and type "unauthorized"

  @D28 @negative
  Scenario: 415 comes before 400
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the content type "text/plain"
    When I send the raw text "not json at all" with "POST /agreements/{A.neg}/search" to the service "cm" as "connector"
    Then the response is a problem with status 415 and type "unsupportedMediaType"

  @D61 @D29 @API-X02 @negative
  Scenario: A body without a Content-Type answers 415 and no record is created
    Given an unused "PROVIDER" usage contract "A"
    When I send the raw text "{}" with "POST /agreements/{A.neg}/search" to the service "cm" as "connector"
    Then the response is a problem with status 415 and type "unsupportedMediaType"
    And the usage contract "A" is not stored

  @D28 @D31 @NFR-04 @negative
  Scenario Outline: A body above 2 MiB answers 413
    Given an unused "PROVIDER" usage contract "A"
    And the next request body is padded with 2300000 bytes
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 413 and type "payloadTooLarge"

    Examples:
      | op               | caller    |
      | search           | connector |
      | create           | connector |
      | status           | connector |
      | verifications    | connector |
      | offerReceipt     | connector |
      | lifecycleMessage | connector |
      | actions          | writer    |
      | uiOfferPost      | uiKey     |

  @D28 @negative
  Scenario: 413 comes before 400
    Given an unused "PROVIDER" usage contract "A"
    And the next request drops the body field "assetId"
    And the next request body is padded with 2300000 bytes
    When I call the operation "create" for "A" as "connector"
    Then the response is a problem with status 413 and type "payloadTooLarge"

  @D28 @D36 @OWA-API3 @negative
  Scenario Outline: An unknown body field is refused with 400 and nothing is stored
    Given an unused "PROVIDER" usage contract "A"
    And the next request adds the body field "unexpectedField" with the value "x"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is not stored

    Examples:
      | op               | caller    |
      | search           | connector |
      | create           | connector |
      | agreementsSearch | connector |

  @D28 @D36 @OWA-API3 @negative
  Scenario Outline: An unknown body field on an existing usage contract is refused with 400 and changes nothing
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    And the next request adds the body field "unexpectedField" with the value "x"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" is unchanged in the state "ACTIVE/NONE"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZED"

    Examples:
      | op               | caller    |
      | status           | connector |
      | lifecycleMessage | connector |
      | actions          | writer    |

  @D28 @D36 @OWA-API3 @negative
  Scenario Outline: An unknown query parameter is refused with 400
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the query "unknownParam=1"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 400 and type "badRequest"

    Examples:
      | op               | caller     |
      | usageList        | reader     |
      | uiList           | reader     |
      | agreementsSearch | connector  |
      | statistics       | monitoring |

  @D60 @API-X01 @negative
  Scenario: 403 comes before 400 for a user without the write role
    Given an unused "PROVIDER" usage contract "A"
    When I send the JSON body {"action": "NOT_AN_ACTION", "reason": "x"} with "POST /usageContracts/{A.neg}/actions" to the service "cm" as "reader"
    Then the response is a problem with status 403 and type "forbidden"

  @D60 @API-X01 @negative
  Scenario: 403 comes before 415 for a user without the write role
    Given an unused "PROVIDER" usage contract "A"
    And the next request has the content type "text/plain"
    When I send the raw text "not json at all" with "POST /usageContracts/{A.neg}/actions" to the service "cm" as "reader"
    Then the response is a problem with status 403 and type "forbidden"

  @D60 @API-X01 @negative
  Scenario: 403 comes before 406 for a key outside its scope
    Given an unused "PROVIDER" usage contract "A"
    And the next request accepts "application/xml"
    When I call the operation "statistics" for "A" as "plain"
    Then the response is a problem with status 403 and type "forbidden"

  @D28 @negative
  Scenario: 403 comes before 404 for a key outside its scope
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "getAgreement" for "A" as "plain"
    Then the response is a problem with status 403 and type "forbidden"

  @D28 @D26 @negative
  Scenario: 404 comes before 409 for a missing usage contract
    Given an unused "PROVIDER" usage contract "A"
    When "writer" performs the action "REACTIVATE" with the reason "<none>" on "A"
    Then the response is a problem with status 404 and type "notFound"

  @D27 @API-12 @API-44 @negative
  Scenario Outline: An unknown object answers 404
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 404 and type "notFound"

    Examples:
      | op               | caller    |
      | issue            | connector |
      | status           | connector |
      | getAgreement     | connector |
      | getFile          | connector |
      | verifications    | connector |
      | cmDecide         | uiBackend |
      | lifecycleMessage | connector |
      | usageGet         | reader    |
      | actions          | writer    |
      | uiGet            | reader    |
      | uiDecide         | writer    |

  @D27 @OWA-API8 @BLG-err-sanit @negative
  Scenario Outline: A problem body reveals no internals
    Given an unused "PROVIDER" usage contract "A"
    When I call the operation "<op>" for "A" as "<caller>"
    Then the response status is <code>
    And the problem detail reveals no internals

    Examples:
      | op       | caller    | code |
      | usageGet | reader    | 404  |
      | search   | noAuth    | 401  |
      | cmDecide | connector | 403  |
