Feature: The Consumer validates the usage contract signed by the Provider
  SIMPL-21948, SIMPL-35994 (AC3 to AC12 are the SIMPL-21948 tests with a Provider whose issuer is trusted, D1, E5),
  SIMPL-19927 and decisions D16, D17, D19, D40, D41.

  @AC_SIMPL-21948_AC1 @AC_SIMPL-21948_AC10 @AC_SIMPL-19927_AC1 @D16 @D17 @D19 @D40 @D55
  Scenario: A valid signed usage contract is validated, stored in the wallet and finalised
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the stub journals are cleared
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the response field "contractNegotiationId" equals "{A.neg}"
    And the response field "status" equals "INITIATED"
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the usage contract "A" soon reads "establishmentStatus" as "FINALIZED"
    And the usage contract "A" reads "lifecycleStatus" as "ACTIVE"
    And the usage contract "A" has the field "expirationDate" as a UTC date-time
    And the "wallet" stub received exactly 1 calls for "A" with the path ending "/credentials"
    And the "signer" stub received at least 1 calls with the path ending "/signatures/validation"
    And the connector stub received the notification "USAGE_CONTRACT_CONFIRMED" for "A"
    And the notification payload field "contractAgreementId" equals "{A.agr}"

  @AC_SIMPL-19927_AC1 @D10 @D17
  Scenario: The expiration date is the end of validity of the Provider's credential
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "validUntil=864000"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "establishmentStatus" as "FINALIZED"
    And the usage contract "A" expires about 864000 seconds from now

  @AC_SIMPL-21948_AC10 @D16
  Scenario: The Consumer side answers at once and validates asynchronously
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the usage contract "A" has the field "validation.result" as a text
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"

  @AC_SIMPL-21948_AC2 @D16 @D17 @D40 @D13
  Scenario: An invalid Provider signature rejects the validation and ends the establishment
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the Signer Service answers "INVALID" for the credential "v1"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "REJECTED"
    And the usage contract "A" reads "validation.rejectionReason" as "INVALID_PROVIDER_SIGNATURE"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the usage contract "A" reads "lifecycleStatus" as "TERMINATED"
    And the connector stub received the notification "NEGOTIATION_TERMINATED" for "A"
    And the notification payload field "rejectionReason" equals "INVALID_PROVIDER_SIGNATURE"
    And no email notification for "A" is published

  @D16 @D17 @D13
  Scenario Outline: A rejected validation names the first failing check
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "<spec1>"
    And the credential "v1" is modified as "<spec2>"
    And the Signer Service answers "<signer>" for the credential "v1"
    And the VC Issuer reports the credential "v1" as "<status>"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "REJECTED"
    And the usage contract "A" reads "validation.rejectionReason" as "<reason>"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the connector stub received the notification "NEGOTIATION_TERMINATED" for "A"

    @AC_SIMPL-21948_AC3
    Examples: payload integrity mismatch
      | spec1                                   | spec2      | signer | status | reason                     |
      | subject.assetId=other-asset             | raw.name=t | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.providerId=other-provider       | raw.name=t | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.consumerId=other-consumer       | raw.name=t | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.contractNegotiationId=other-neg | raw.name=t | VALID  | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |
      | subject.offerHash=0000000000000000000000000000000000000000000000000000000000000000 | raw.name=t | VALID | ACTIVE | PAYLOAD_INTEGRITY_MISMATCH |

    @AC_SIMPL-21948_AC4
    Examples: contract expired or not yet valid
      | spec1           | spec2      | signer | status | reason                  |
      | validFrom=600   | raw.name=t | VALID  | ACTIVE | CONTRACT_VALIDITY_ISSUE |
      | validUntil=-600 | raw.name=t | VALID  | ACTIVE | CONTRACT_VALIDITY_ISSUE |
      | validUntil=-120 | raw.name=t | VALID  | ACTIVE | CONTRACT_VALIDITY_ISSUE |

    @AC_SIMPL-21948_AC5
    Examples: credential revoked or untrusted
      | spec1                              | spec2      | signer | status    | reason                          |
      | issuer=did:web:issuer.unknown.test | raw.name=t | VALID  | ACTIVE    | PROVIDER_CREDENTIAL_TRUST_ISSUE |
      | raw.name=t                         | raw.name=t | VALID  | REVOKED   | PROVIDER_CREDENTIAL_TRUST_ISSUE |
      | raw.name=t                         | raw.name=t | VALID  | SUSPENDED | PROVIDER_CREDENTIAL_TRUST_ISSUE |

    @AC_SIMPL-21948_AC6
    Examples: schema or content validation failure
      | spec1                              | spec2      | signer | status | reason                               |
      | drop.subject.assetId               | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | drop.subject.offerHash             | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | subject.providerId=#7              | raw.name=t | VALID  | ACTIVE | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

    @D17 @D28
    Examples: order of the checks
      | spec1                       | spec2                              | signer  | status  | reason                               |
      | subject.assetId=other-asset | validFrom=600                      | INVALID | REVOKED | PAYLOAD_INTEGRITY_MISMATCH           |
      | validUntil=-600             | issuer=did:web:issuer.unknown.test | INVALID | ACTIVE  | CONTRACT_VALIDITY_ISSUE              |
      | issuer=did:web:issuer.unknown.test | raw.name=t                  | INVALID | ACTIVE  | PROVIDER_CREDENTIAL_TRUST_ISSUE      |
      | drop.subject.assetId        | subject.providerId=other-provider  | VALID   | ACTIVE  | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

  @D17 @D16
  Scenario Outline: The Consumer's own offer hash is compared with the one in the signed usage contract
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "subject.offerHash=<hash>"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "REJECTED"
    And the usage contract "A" reads "validation.rejectionReason" as "PAYLOAD_INTEGRITY_MISMATCH"

    Examples:
      | hash                                                             |
      | ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff |

  @D16 @D17
  Scenario Outline: A credential inside the tolerances or from another trusted issuer is validated successfully
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "<spec>"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the usage contract "A" soon reads "establishmentStatus" as "FINALIZED"

    Examples:
      | spec                                 |
      | validFrom=30                         |
      | validUntil=-30                       |
      | drop.validUntil                      |
      | issuer=did:web:issuer.consumer.test  |

  @AC_SIMPL-35994_AC3 @AC_SIMPL-35994_AC12 @D1 @E5
  Scenario: A Provider of a trusted federation is validated successfully
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    When "connector" submits the credential "v1" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the usage contract "A" soon reads "establishmentStatus" as "FINALIZED"

  @AC_SIMPL-35994_AC4 @D1 @E5
  Scenario: An invalid signature of a federated Provider is rejected
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    And the Signer Service answers "INVALID" for the credential "v1"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.rejectionReason" as "INVALID_PROVIDER_SIGNATURE"

  @AC_SIMPL-35994_AC5 @D1 @E5
  Scenario: A payload mismatch of a federated Provider is rejected
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    And the credential "v1" is modified as "subject.assetId=other-asset"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.rejectionReason" as "PAYLOAD_INTEGRITY_MISMATCH"

  @AC_SIMPL-35994_AC6 @D1 @E5
  Scenario: An expired credential of a federated Provider is rejected
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    And the credential "v1" is modified as "validUntil=-600"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.rejectionReason" as "CONTRACT_VALIDITY_ISSUE"

  @AC_SIMPL-35994_AC7 @D1 @E5
  Scenario: A revoked credential of a federated Provider is rejected
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    And the VC Issuer reports the credential "v1" as "REVOKED"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.rejectionReason" as "PROVIDER_CREDENTIAL_TRUST_ISSUE"

  @AC_SIMPL-35994_AC8 @D1 @E5
  Scenario: A schema failure of a federated Provider is rejected
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    And the credential "v1" is modified as "drop.subject.consumerId"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.rejectionReason" as "SCHEMA_OR_CONTENT_VALIDATION_FAILURE"

  @AC_SIMPL-35994_AC9 @D1 @E5 @negative
  Scenario: A replay for a federated Provider is refused
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    And a signed usage contract "v2" for "A"
    When "connector" submits the credential "v1" for "A"
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And "connector" submits the credential "v2" for "A"
    Then the response is a problem with status 409 and type "conflict"

  @AC_SIMPL-35994_AC10 @D1 @E5
  Scenario: A technical error for a federated Provider gives FAILED
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "issuer=did:web:issuer.federated.test"
    And the Signer Service answers "INDETERMINATE" for the credential "v1"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "FAILED"
    And the usage contract "A" reads "validation.rejectionReason" as "TECHNICAL_VALIDATION_ERROR"

  @AC_SIMPL-35994_AC11 @AC_SIMPL-21948_AC9 @D17 @wip
  Scenario: Missing contract data gives MISSING_CONTRACT_DATA
    # Accepting an offer needs the stored data to build the signing payload (D14), so a Consumer-side record
    # cannot reach FINALIZING with stored data missing. Kept as a documented gap, see COVERAGE.md.
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    Then the usage contract "A" reads "validation.rejectionReason" as "MISSING_CONTRACT_DATA"

  @AC_SIMPL-35994_AC1 @AC_SIMPL-35994_AC2 @AC_SIMPL-35994_AC13 @D1 @wip
  Scenario: Gateway and trust-removal criteria belong to other components
    # AC1, AC2 and AC13 belong to the Catalogue UI, the connector and the Tier 2 gateway (D1).
    Given a Consumer-side usage contract "A" in state "FINALIZING"

  @AC_SIMPL-21948_AC7 @D16 @negative
  Scenario: A duplicate submission after SUCCESS is refused and nothing changes
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And a signed usage contract "v2" for "A"
    When "connector" submits the credential "v1" for "A"
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the stub journals are cleared
    And "connector" submits the credential "v2" for "A"
    Then the response is a problem with status 409 and type "conflict"
    And the usage contract "A" reads "validation.result" as "SUCCESS"
    And the "wallet" stub received no calls

  @AC_SIMPL-21948_AC8 @D16 @D41 @D13
  Scenario: A technical error gives FAILED and the caller may submit again
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    And a signed usage contract "v1" for "A"
    And the Signer Service answers "INDETERMINATE" for the credential "v1"
    And a signed usage contract "v2" for "A"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "FAILED"
    And the usage contract "A" reads "validation.rejectionReason" as "TECHNICAL_VALIDATION_ERROR"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZING"
    And the connector stub received the notification "VALIDATION_FAILED" for "A"
    And the notification payload field "rejectionReason" equals "TECHNICAL_VALIDATION_ERROR"
    When "connector" submits the credential "v2" for "A"
    Then the response status is 200
    And the usage contract "A" soon reads "validation.result" as "SUCCESS"
    And the usage contract "A" soon reads "establishmentStatus" as "FINALIZED"

  @AC_SIMPL-21948_AC1 @D16 @D28 @negative
  Scenario Outline: A Consumer-side submission with an invalid body or in the wrong state is refused
    Given a Consumer-side usage contract "A" in state "<state>"
    And a signed usage contract "v1" for "A"
    And the credential "v1" is modified as "<spec>"
    When "connector" submits the credential "v1" for "A"
    Then the response is a problem with status <code> and type "<ptype>"
    And the usage contract "A" has no field "validation"

    Examples:
      | state      | spec           | code | ptype      |
      | FINALIZING | drop.issuer    | 400  | badRequest |
      | FINALIZING | drop.@context  | 400  | badRequest |
      | CREATED    | raw.name=t     | 409  | conflict   |
      | TERMINATED | raw.name=t     | 409  | conflict   |
