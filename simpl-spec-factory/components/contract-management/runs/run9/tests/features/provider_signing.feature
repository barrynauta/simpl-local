Feature: Provider signing, confirmation and storage (SIMPL-19934, SIMPL-19938, D40)

  @AC_SIMPL-19934_AC1 @D40 @D6 @D13
  Scenario: The Consumer confirmation makes the Provider side active
    Given a Provider-side usage contract "awaiting confirmation"
    When the connector sets the agreement status to FINALIZED
    Then the response status is 200
    And the response field "status" is "FINALIZED"
    And the usage contract has establishmentStatus "FINALIZED"
    And the usage contract has lifecycleStatus "ACTIVE"
    And the usage contract has a UTC expirationDate
    When the connector sets the agreement status to FINALIZED
    Then the response status is 200

  @D40 @D6 @negative
  Scenario: A confirmation before the Provider signed
    Given a Provider-side usage contract "created"
    When the connector sets the agreement status to FINALIZED
    Then the response is the problem 409
    And the usage contract has establishmentStatus "CREATED"

  @D40 @D6 @serial @negative
  Scenario: A confirmation while the Provider signing has not succeeded
    Given automatic signing of the Provider fails because the wallet is in mode FAIL_500
    When the connector sets the agreement status to FINALIZED
    Then the response is the problem 409
    And the usage contract has establishmentStatus "FINALIZING"
    And the usage contract has lifecycleStatus "PENDING"
    And the usage contract has no providerSignatureDate

  @D6 @D41
  Scenario Outline: The connector terminates an open establishment
    Given a Provider-side usage contract "<state>"
    When the connector sets the agreement status to TERMINATED
    Then the response status is 200
    And the usage contract has establishmentStatus "TERMINATED"
    And the usage contract has lifecycleStatus "TERMINATED"

    Examples:
      | state                 |
      | created               |
      | awaiting confirmation |

  @D6 @negative
  Scenario: A finalised usage contract cannot be terminated by a status update
    Given a Provider-side usage contract "active"
    When the connector sets the agreement status to TERMINATED
    Then the response is the problem 409
    And the usage contract has lifecycleStatus "ACTIVE"

  @D6 @D40 @negative
  Scenario: The Consumer side does not finalise by status update
    Given a Consumer-side usage contract "accepted"
    When the connector sets the agreement status to FINALIZED
    Then the response is the problem 409

  @D36 @negative
  Scenario Outline: A status update that cannot be applied
    Given a Provider-side usage contract "created"
    When connector calls "status update" with the body field "status" set to "<value>"
    Then the response is the problem 400
    And the usage contract has establishmentStatus "CREATED"

    Examples:
      | value     |
      | CREATED   |
      | SOMETHING |

  @D36 @negative
  Scenario: A status update for an unknown agreement
    Given a new negotiation on the Provider side
    When connector calls "status update"
    Then the response is the problem 404

  @AC_SIMPL-19938_AC1.2 @D10 @D19 @D54 @D57
  Scenario: The signed usage contract is stored and retrievable
    Given a Provider-side usage contract "awaiting confirmation"
    Then the wallet was called for this negotiation
    When connector calls "get agreement file"
    Then the response status is 200
    And the response is the signed VC as "application/json"
    And the file is the VC that the Provider signed
    When connector calls "get agreement file" with Accept "text/plain"
    Then the response status is 200
    And the response is the signed VC as "text/plain"
    And the file is the VC that the Provider signed

  @AC_SIMPL-19938_AC1.2 @D19 @D26 @negative
  Scenario Outline: The file is restricted to authorised callers
    Given a Provider-side usage contract "awaiting confirmation"
    When <caller> calls "get agreement file"
    Then the response is the problem <status>

    Examples:
      | caller     | status |
      | no key     | 401    |
      | wrong key  | 401    |
      | plain      | 403    |
      | monitoring | 403    |

  @D19 @D36 @negative @AC_SIMPL-19938_AC1.2
  Scenario: No file before the usage contract is signed
    Given a Provider-side usage contract "created"
    When connector calls "get agreement file"
    Then the response is the problem 404

  @D22 @D36 @D55 @D46
  Scenario: The agreement data carries the lifecycle status
    Given a Provider-side usage contract "active"
    When connector calls "get agreement"
    Then the response status is 200
    And the response field "status" is "FINALIZED"
    And the response field "lifecycleStatus" is "ACTIVE"
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "assetId" is "{asset}"
    And the response field "consumerSignatureDate" is a UTC time when present
    And the response field "providerSignatureDate" is a UTC time

  @D36 @negative
  Scenario Outline: Unknown or invalid agreement ids
    Given a new negotiation on the Provider side
    When connector sends GET to the Contract Manager path "<path>"
    Then the response is the problem <status>

    Examples:
      | path                          | status |
      | /agreements/{random-uuid}     | 404    |
      | /agreements/{random-uuid}/file | 404   |
      | /agreements/not-a-uuid        | 400    |

  @AC_SIMPL-19934_AC2 @D18 @D19 @D32 @D64 @slow @serial @negative
  Scenario: Failed signing keeps FINALIZING and issue reports the error
    Given automatic signing of the Provider fails because the wallet is in mode FAIL_500
    When I wait out the circuit breaker
    And the connector calls issue
    Then the response is the problem 500
    And the usage contract has establishmentStatus "FINALIZING"
    And the usage contract has no providerSignatureDate

  @AC_SIMPL-19938_AC2.2 @AC_SIMPL-19938_AC3.2 @AC_SIMPL-19938_AC4.2 @AC_SIMPL-19934_AC2 @D19 @slow @serial @negative
  Scenario Outline: A wallet failure names the storage problem
    Given automatic signing of the Provider fails because the wallet is in mode <mode>
    When I wait out the circuit breaker
    And the connector calls issue
    Then the response is the problem 500
    And the problem detail is "<message>"
    And the usage contract has no providerSignatureDate

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |

  @AC_SIMPL-19934_AC1 @AC_SIMPL-19934_AC2 @D18 @D40 @D41 @D53 @D32 @slow @serial
  Scenario: The signing is retried 3 times and issue can sign later
    Given automatic signing of the Provider fails because the wallet is in mode FAIL_500
    And the automatic signing retries are used up
    When the wallet works again and the connector calls issue as soon as the breaker allows
    Then the response status is 201
    And the response field "status" is "FINALIZING"
    And the usage contract has a UTC providerSignatureDate
    And the connector received a "USAGE_CONTRACT_SIGNED" notification
    When the connector calls issue
    Then the response is the problem 409

  @D53 @D18 @D41 @slow @serial
  Scenario: A valid issue body does not change what is signed
    Given automatic signing of the Provider fails because the wallet is in mode FAIL_500
    And the automatic signing retries are used up
    When the wallet works again and the connector calls issue with another consumerId as soon as the breaker allows
    Then the response status is 201
    And the connector received a "USAGE_CONTRACT_SIGNED" notification
    And the VC in the notification carries the contract claims of the record

  @D18 @D53 @negative
  Scenario Outline: Issue on a record that is not ready
    Given a Provider-side usage contract "<state>"
    When the connector calls issue
    Then the response is the problem 409

    Examples:
      | state                 |
      | created               |
      | awaiting confirmation |
      | active                |

  @D18 @D53 @D12 @negative
  Scenario: Issue with an invalid body
    Given a Provider-side usage contract "created"
    When connector calls "issue" with the body field "consumerId" set to "bad id"
    Then the response is the problem 400

  @D18 @negative
  Scenario: Issue for an unknown agreement
    Given a new negotiation on the Provider side
    When the connector calls issue
    Then the response is the problem 404
