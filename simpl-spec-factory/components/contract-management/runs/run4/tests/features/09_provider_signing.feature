Feature: The Provider signs, stores and the Consumer confirms
  SIMPL-19934, SIMPL-19938 and decisions D18, D19, D40, D41, D53, D54: after a successful validation the Provider
  signs automatically and stays FINALIZING until the Consumer confirms; POST .../issue is the synchronous retry.

  @AC_SIMPL-19934_AC1 @AC_SIMPL-19938_AC1.2 @D18 @D40 @D10 @D55
  Scenario: After a successful validation the Provider signs automatically and stores the signed usage contract
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the usage contract "A" soon reads "establishmentStatus" as "FINALIZING"
    And the usage contract "A" has the field "providerSignatureDate" as a UTC date-time
    And the usage contract "A" reads "lifecycleStatus" as "PENDING"
    And the "vc-issuer" stub received at least 1 calls with the path ending "/credentials"
    And the "signer" stub received at least 1 calls with the path ending "/signatures"
    And the "wallet" stub received exactly 1 calls with the path ending "/credentials"

  @AC_SIMPL-19934_AC1 @D18 @D13 @D40
  Scenario: The signed usage contract goes to the connector and is the stored one
    Given a Provider-side usage contract "A" in state "SIGNED"
    Then the connector stub received the notification "USAGE_CONTRACT_SIGNED" for "A"
    And the credential sent to the connector for "A" is a JSON object with a proof
    And the wallet stub holds the credential sent to the connector
    And the stored credential of "A" equals the credential sent to the connector

  @AC_SIMPL-19938_AC1.2 @D19 @D54
  Scenario: The signed usage contract is retrievable through the API as JSON
    Given a Provider-side usage contract "A" in state "SIGNED"
    When the connector reads the file of "A"
    Then the response status is 200
    And the response header "Content-Type" starts with "application/json"
    And the file response is the credential JSON with a proof

  @AC_SIMPL-19938_AC1.2 @D19 @D54
  Scenario: The signed usage contract is also served as text on request
    Given a Provider-side usage contract "A" in state "SIGNED"
    And the next request accepts "text/plain"
    When the connector reads the file of "A"
    Then the response status is 200
    And the response header "Content-Type" starts with "text/plain"

  @AC_SIMPL-19938_AC1.2 @D19 @D36 @negative
  Scenario Outline: The signed usage contract does not exist before the Provider has signed
    Given a Provider-side usage contract "A" in state "<state>"
    When the connector reads the file of "A"
    Then the response is a problem with status 404 and type "notFound"

    Examples:
      | state     |
      | CREATED   |
      | INITIATED |

  @AC_SIMPL-19938_AC1.2 @D19 @D26 @negative
  Scenario Outline: Access to the signed usage contract needs the API key
    Given a Provider-side usage contract "A" in state "SIGNED"
    When I call the operation "getFile" for "A" as "<caller>"
    Then the response is a problem with status <code> and type "<ptype>"

    Examples:
      | caller   | code | ptype        |
      | noAuth   | 401  | unauthorized |
      | wrongKey | 401  | unauthorized |
      | plain    | 403  | forbidden    |

  @D40 @D6
  Scenario: The Provider side is FINALIZED and ACTIVE only after the Consumer confirms
    Given a Provider-side usage contract "A" in state "SIGNED"
    Then the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the usage contract "A" reads "lifecycleStatus" as "PENDING"
    When the connector sets the status of "A" to "FINALIZED"
    Then the response status is 200
    And the response field "contractAgreementId" equals "{A.agr}"
    And the response field "contractDefinitionId" equals "{A.defn}"
    And the response field "status" equals "FINALIZED"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZED"
    And the usage contract "A" reads "lifecycleStatus" as "ACTIVE"

  @D40 @D22 @D36
  Scenario: The connector reads the lifecycle status of the agreement
    Given a Provider-side usage contract "A" in state "ACTIVE/NONE"
    When the connector reads the agreement of "A"
    Then the response status is 200
    And the response field "status" equals "FINALIZED"
    And the response field "lifecycleStatus" equals "ACTIVE"
    And the response field "providerSignatureDate" is a UTC date-time

  @D40 @D6
  Scenario: A repeated confirmation answers 200 and changes nothing
    Given a Provider-side usage contract "A" in state "ACTIVE/NONE"
    When the connector sets the status of "A" to "FINALIZED"
    Then the response status is 200
    And the response field "status" equals "FINALIZED"
    And the usage contract "A" reads "lifecycleStatus" as "ACTIVE"

  @D40 @D6 @negative
  Scenario Outline: A confirmation that does not fit the state is refused
    Given a "<side>" usage contract "A" in the state "<state>"
    When the connector sets the status of "A" to "FINALIZED"
    Then the response is a problem with status 409 and type "conflict"

    Examples:
      | side     | state      |
      | PROVIDER | CREATED    |
      | PROVIDER | INITIATED  |
      | PROVIDER | TERMINATED |
      | CONSUMER | CREATED    |
      | CONSUMER | FINALIZING |

  @D40 @D6
  Scenario: A confirmation on a finalised Consumer side answers 200 without a change
    Given a Consumer-side usage contract "A" in state "ACTIVE/NONE"
    When the connector sets the status of "A" to "FINALIZED"
    Then the response status is 200
    And the usage contract "A" reads "lifecycleStatus" as "ACTIVE"

  @D6 @D40 @D41
  Scenario Outline: The connector ends an establishment that has not been finalised
    Given a "<side>" usage contract "A" in the state "<state>"
    When the connector sets the status of "A" to "TERMINATED"
    Then the response status is 200
    And the response field "status" equals "TERMINATED"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the usage contract "A" reads "lifecycleStatus" as "TERMINATED"

    Examples:
      | side     | state      |
      | PROVIDER | INITIATED  |
      | PROVIDER | CREATED    |
      | PROVIDER | SIGNED     |
      | CONSUMER | CREATED    |
      | CONSUMER | FINALIZING |

  @D6 @negative
  Scenario Outline: An establishment that is final cannot be terminated by the connector
    Given a "<side>" usage contract "A" in the state "<state>"
    When the connector sets the status of "A" to "TERMINATED"
    Then the response is a problem with status 409 and type "conflict"

    Examples:
      | side     | state       |
      | PROVIDER | ACTIVE/NONE |
      | PROVIDER | TERMINATED  |
      | CONSUMER | ACTIVE/NONE |
      | CONSUMER | TERMINATED  |

  @D6 @D36 @negative
  Scenario Outline: A status update with an invalid body is refused
    Given a Provider-side usage contract "A" in state "CREATED"
    And the next request <change>
    When I call the operation "status" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"

    Examples:
      | change                                              |
      | sets the body field "status" to the JSON value "PENDING" |
      | sets the body field "status" to the JSON value "CREATED" |
      | drops the body field "status"                       |
      | sets the body field "status" to the JSON value 5    |

  @D6 @D36 @negative
  Scenario: A status update for an unknown agreement answers 404
    Given an unused "PROVIDER" usage contract "A"
    When the connector sets the status of "A" to "TERMINATED"
    Then the response is a problem with status 404 and type "notFound"

  @AC_SIMPL-19934_AC1 @D18 @D40 @D53
  Scenario: POST issue answers 409 once the Provider has signed
    Given a Provider-side usage contract "A" in state "SIGNED"
    When the connector issues the signed usage contract for "A"
    Then the response is a problem with status 409 and type "conflict"

  @D18 @D40 @negative
  Scenario Outline: POST issue answers 409 when the usage contract is not validated
    Given a Provider-side usage contract "A" in state "<state>"
    When the connector issues the signed usage contract for "A"
    Then the response is a problem with status 409 and type "conflict"

    Examples:
      | state       |
      | CREATED     |
      | INITIATED   |
      | TERMINATED  |
      | ACTIVE/NONE |

  @D18 @D53 @D36
  Scenario Outline: The body of POST issue is optional and validated when present
    Given a Provider-side usage contract "A" in state "CREATED"
    And the next request <change>
    When I call the operation "issue" for "A" as "connector"
    Then the response is a problem with status 400 and type "badRequest"

    Examples:
      | change                                                 |
      | adds the body field "unexpectedField" with the value "x" |
      | drops the body field "assetId"                         |
      | sets the body field "hash" to the JSON value "1234"    |

  @AC_SIMPL-19934_AC2 @D18 @D41 @D32 @D33 @breaker @serial
  Scenario: A failing wallet during automatic signing keeps FINALIZING and the signing is retried
    Given the "wallet" stub answers in mode "FAIL_500"
    And a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the usage contract "A" has no field "providerSignatureDate"
    And the "wallet" stub received at least 2 calls with the path ending "/credentials"
    And the connector stub received no notification "USAGE_CONTRACT_SIGNED" for "A"

  @AC_SIMPL-19934_AC2 @D40 @D6 @negative @breaker @serial
  Scenario: A confirmation before the Provider has signed is refused
    Given the "wallet" stub answers in mode "FAIL_500"
    And a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the connector sets the status of "A" to "FINALIZED"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"

  @AC_SIMPL-19934_AC2 @AC_SIMPL-19938_AC2.2 @AC_SIMPL-19938_AC3.2 @AC_SIMPL-19938_AC4.2 @D19 @D18 @D27 @negative @breaker @serial
  Scenario Outline: A wallet failure while the Provider stores gives the message of the story
    Given the "wallet" stub answers in mode "<mode>"
    And a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And I wait 9 seconds
    And the connector issues the signed usage contract for "A"
    Then the response is a problem with status 500 and type "internalServerError"
    And the problem detail is "<message>"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the usage contract "A" has no field "providerSignatureDate"

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |
      | FAIL_500    | Secure storage location is corrupted |
      | TIMEOUT     | Secure storage location unavailable  |

  @AC_SIMPL-19934_AC2 @D18 @D41 @D53 @breaker @serial
  Scenario: POST issue is the retry of a failed automatic signing
    Given the "wallet" stub answers in mode "FAIL_500"
    And a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And I wait 5 seconds
    Then the usage contract "A" has no field "providerSignatureDate"
    Given the "wallet" stub answers in mode "OK"
    When the connector issues the signed usage contract for "A"
    Then the response status is 201
    And the response field "contractAgreementId" equals "{A.agr}"
    And the response field "contractDefinitionId" equals "{A.defn}"
    And the response field "status" equals "FINALIZING"
    And the usage contract "A" has the field "providerSignatureDate" as a UTC date-time
    And the connector stub received the notification "USAGE_CONTRACT_SIGNED" for "A"
