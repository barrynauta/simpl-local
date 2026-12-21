Feature: The Provider validates the usage contract offer signed by the Consumer
  SIMPL-19933 and decisions D16, D17, D38, D47: PUT /verifications/{contractNegotiationId} starts an
  asynchronous validation; the first failing check in the order of D17 gives the reason.

  @AC_SIMPL-19933_AC1 @AC_SIMPL-19933_AC10 @D16 @D17 @D55
  Scenario: A valid signed usage contract offer is accepted for asynchronous validation
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "status" equals "INITIATED"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the usage contract "A" has the field "validation.validatedAt" as a UTC date-time
    And the usage contract "A" has no field "validation.rejectionReason"
    And the "signer" stub received at least 1 calls with the path ending "/signatures/validation"
    And the "vc-issuer" stub received at least 1 calls with the path ending "/credentials/status"

  @AC_SIMPL-19933_AC10 @D16
  Scenario: The validation result is read back from the usage contract
    Given a Provider-side usage contract "A" in state "SIGNED"
    Then the usage contract "A" reads "validation.result" as "SUCCESS"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the usage contract "A" reads "lifecycleStatus" as "PENDING"

  @AC_SIMPL-19933_AC2 @D16 @D17 @D13
  Scenario: An invalid Consumer signature rejects the validation
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "INVALID" for the credential "v1"
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "REJECTED"
    And the usage contract "A" reads "validation.rejectionReason" as "INVALID_CONSUMER_SIGNATURE"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the usage contract "A" reads "lifecycleStatus" as "TERMINATED"
    And the connector stub received the notification "NEGOTIATION_TERMINATED" for "A"
    And the notification payload field "rejectionReason" equals "INVALID_CONSUMER_SIGNATURE"

  @D16 @D17 @D13
  Scenario Outline: A rejected validation names the first failing check
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the credential "v1" is modified as "<spec1>"
    And the credential "v1" is modified as "<spec2>"
    And the Signer Service answers "<signer>" for the credential "v1"
    And the VC Issuer reports the credential "v1" as "<status>"
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "REJECTED"
    And the usage contract "A" reads "validation.rejectionReason" as "<reason>"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the connector stub received the notification "NEGOTIATION_TERMINATED" for "A"
    And the notification payload field "rejectionReason" equals "<reason>"

    @AC_SIMPL-19933_AC3
    Examples: payload integrity mismatch
      | spec1                                     | spec2         | signer | status | reason                    |
      | subject.assetId=other-asset               | raw.name=t    | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.providerId=other-provider         | raw.name=t    | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.consumerId=other-consumer        | raw.name=t    | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.contractNegotiationId=other-neg   | raw.name=t    | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.offerHash=0000000000000000000000000000000000000000000000000000000000000000 | raw.name=t | VALID | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |

    @AC_SIMPL-19933_AC4
    Examples: contract offer expired or not yet valid
      | spec1             | spec2      | signer | status | reason                  |
      | validFrom=600     | raw.name=t | VALID  | ACTIVE | CONTRACT_VALIDITY_ISSUE |
      | validFrom=120     | raw.name=t | VALID  | ACTIVE | CONTRACT_VALIDITY_ISSUE |
      | validUntil=-600   | raw.name=t | VALID  | ACTIVE | CONTRACT_VALIDITY_ISSUE |
      | validUntil=-120   | raw.name=t | VALID  | ACTIVE | CONTRACT_VALIDITY_ISSUE |

    @AC_SIMPL-19933_AC5
    Examples: credential revoked or untrusted
      | spec1                                   | spec2      | signer | status    | reason                          |
      | issuer=did:web:issuer.unknown.test      | raw.name=t | VALID  | ACTIVE    | CONSUMER_CREDENTIAL_TRUST_ISSUE |
      | raw.name=t                              | raw.name=t | VALID  | REVOKED   | CONSUMER_CREDENTIAL_TRUST_ISSUE |
      | raw.name=t                              | raw.name=t | VALID  | SUSPENDED | CONSUMER_CREDENTIAL_TRUST_ISSUE |

    @AC_SIMPL-19933_AC6
    Examples: schema or content validation failure
      | spec1                        | spec2      | signer | status | reason                                |
      | drop.subject.assetId         | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | drop.subject.providerId      | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | drop.subject.consumerId      | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | drop.subject.contractNegotiationId | raw.name=t | VALID | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | drop.subject.offerHash       | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | subject.assetId=#123         | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | subject.consumerId=#5        | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

    @D17 @D28
    Examples: order of the checks
      | spec1                         | spec2                              | signer  | status  | reason                                |
      | subject.assetId=other-asset   | validFrom=600                      | INVALID | REVOKED | PAYLOAD_INTEGRITY_MISMATCH            |
      | validUntil=-600               | issuer=did:web:issuer.unknown.test | INVALID | ACTIVE  | CONTRACT_VALIDITY_ISSUE               |
      | issuer=did:web:issuer.unknown.test | raw.name=t                    | INVALID | ACTIVE  | CONSUMER_CREDENTIAL_TRUST_ISSUE       |
      | drop.subject.assetId          | subject.providerId=other-provider  | VALID   | ACTIVE  | SCHEMA_OR_CONTENT_VALIDATION_FAILURE  |

  @D16 @D17
  Scenario Outline: A credential inside the tolerances is validated successfully
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the credential "v1" is modified as "<spec>"
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"

    Examples:
      | spec                                   |
      | validFrom=30                           |
      | validUntil=-30                         |
      | drop.validUntil                        |
      | issuer=did:web:issuer.provider.test    |
      | issuer=did:web:issuer.federated.test   |

  @AC_SIMPL-19933_AC7 @D16 @negative
  Scenario: A duplicate submission after SUCCESS is refused and nothing changes
    Given a Provider-side usage contract "A" in state "SIGNED"
    And a signed usage contract offer "v2" for "A"
    And the stub journals are cleared
    When "connector" submits the credential "v2" for "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "validation.result" as "SUCCESS"
    And the "signer" stub received no calls

  @AC_SIMPL-19933_AC7 @D16 @negative
  Scenario: A replayed submission after REJECTED is refused and nothing changes
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "INVALID" for the credential "v1"
    And a signed usage contract offer "v2" for "A"
    When "connector" submits the credential "v1" for "A"
    And the usage contract "A" soon reads "validation.result" as "REJECTED"
    And "connector" submits the credential "v2" for "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "validation.result" as "REJECTED"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"

  @AC_SIMPL-19933_AC8 @D16 @D41 @D13
  Scenario: A technical error gives FAILED and the same record can be submitted again
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "INDETERMINATE" for the credential "v1"
    And a signed usage contract offer "v2" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "FAILED"
    And the usage contract "A" reads "validation.rejectionReason" as "TECHNICAL_VALIDATION_ERROR"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the connector stub received the notification "VALIDATION_FAILED" for "A"
    And the notification payload field "rejectionReason" equals "TECHNICAL_VALIDATION_ERROR"
    And the notification payload field "detail" is present
    And the connector stub received no notification "NEGOTIATION_TERMINATED" for "A"
    When "connector" submits the credential "v2" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"

  @AC_SIMPL-19933_AC9 @D17 @wip
  Scenario: Missing contract offer data gives MISSING_CONTRACT_DATA
    # A Provider-side record needs assetId, providerId, consumerId, humanReadable and hash to be created (D12, D38),
    # so no black-box input leaves stored data missing. Kept as a documented gap, see COVERAGE.md.
    Given a Provider-side usage contract "A" in state "CREATED"
    Then the usage contract "A" reads "validation.rejectionReason" as "MISSING_CONTRACT_DATA"

  @D47 @D16 @D17 @D13
  Scenario Outline: A second active usage contract for the same Consumer and resource is rejected
    Given a Provider-side usage contract "P1" in state "<state>"
    And a second Provider-side contract "P2" sharing consumer and resource with "P1" in state "CREATED"
    And a signed usage contract offer "v1" for "P2"
    When "connector" submits the credential "v1" for "P2"
    Then the response status is 200
    And the usage contract "P2" soon reads "validation.result" as "REJECTED"
    And the usage contract "P2" reads "validation.rejectionReason" as "EXISTING_USAGE_CONTRACT"
    And the usage contract "P2" reads "establishmentStatus" as "TERMINATED"
    And the connector stub received the notification "NEGOTIATION_TERMINATED" for "P2"
    And the notification payload field "rejectionReason" equals "EXISTING_USAGE_CONTRACT"
    And the usage contract "P1" reads "lifecycleStatus" as "<p1life>"

    Examples:
      | state          | p1life    |
      | ACTIVE/NONE    | ACTIVE    |
      | SUSPENDED/NONE | SUSPENDED |
      | SIGNED         | PENDING   |

  @D47 @D16
  Scenario: Two open negotiations for the same Consumer and resource are both allowed until one is signed
    Given a Provider-side usage contract "P1" in state "CREATED"
    And a second Provider-side contract "P2" sharing consumer and resource with "P1" in state "CREATED"
    Then the usage contract "P1" reads "establishmentStatus" as "CREATED"
    And the usage contract "P2" reads "establishmentStatus" as "CREATED"

  @AC_SIMPL-19933_AC1 @D16 @D28 @negative
  Scenario Outline: A request that is not a credential is refused with 400 and nothing changes
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the credential "v1" is modified as "<spec>"
    When "connector" submits the credential "v1" for "A"
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"
    And the usage contract "A" has no field "validation"

    Examples:
      | spec                    |
      | drop.@context           |
      | drop.type               |
      | drop.issuer             |
      | drop.credentialSubject  |

  @D16 @D28 @negative
  Scenario Outline: A body that is not a JSON object is refused with 400
    Given a Provider-side usage contract "A" in state "CREATED"
    When "connector" submits the JSON body <body> for "A" as a verification
    Then the response is a problem with status 400 and type "badRequest"
    And the usage contract "A" reads "establishmentStatus" as "CREATED"

    Examples:
      | body       |
      | []         |
      | "text"     |
      | 42         |
      | {}         |

  @D16 @D28 @negative
  Scenario: Text that is not JSON is refused with 400
    Given a Provider-side usage contract "A" in state "CREATED"
    And the next request has the content type "application/json"
    When "connector" submits the raw verification text "{not json" for "A"
    Then the response is a problem with status 400 and type "badRequest"

  @D16 @D28 @negative
  Scenario: A credential for an unknown usage contract answers 404
    Given an unused "PROVIDER" usage contract "A"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the response is a problem with status 404 and type "notFound"

  @D16 @D6 @negative
  Scenario Outline: A credential for a usage contract in the wrong state answers 409
    Given a Provider-side usage contract "A" in state "<state>"
    And a signed usage contract offer "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" has no field "validation"

    Examples:
      | state      |
      | INITIATED  |
      | TERMINATED |

  @D16 @D30 @OWA-API10
  Scenario: A credential is parsed as JSON data only
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the credential "v1" is modified as "raw.@type=java.lang.Runtime"
    When "connector" submits the credential "v1" for "A"
    Then the response is not a server error
