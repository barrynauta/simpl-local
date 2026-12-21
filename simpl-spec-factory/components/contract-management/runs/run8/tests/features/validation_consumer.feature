Feature: The Consumer validates the usage contract signed by the Provider (SIMPL-21948, 19927, 35994)

  @AC_SIMPL-21948_AC1 @AC_SIMPL-21948_AC10 @AC_SIMPL-35994_AC3 @AC_SIMPL-35994_AC12 @AC_SIMPL-19927_AC1 @D16 @D19 @D40 @D10
  Scenario Outline: A valid signed usage contract is stored and finalized
    Given a Consumer-side usage contract in establishment status FINALIZING
    When the connector submits the signed credential with <issuer>
    Then the submission is accepted without a validation result
    And the validation ends with result SUCCESS
    And the usage contract reads establishmentStatus FINALIZED
    And the usage contract reads lifecycleStatus ACTIVE
    And the Consumer wallet holds the Provider's signed usage contract
    And the Consumer confirmation is sent to the connector
    And the expiration date is the validUntil of the Provider's credential

    Examples:
      | issuer           |
      | none             |
      | federated issuer |

  @AC_SIMPL-21948_AC2 @AC_SIMPL-21948_AC3 @AC_SIMPL-21948_AC4 @AC_SIMPL-21948_AC5 @AC_SIMPL-21948_AC6 @AC_SIMPL-35994_AC4 @AC_SIMPL-35994_AC5 @AC_SIMPL-35994_AC6 @AC_SIMPL-35994_AC7 @AC_SIMPL-35994_AC8 @D16 @D17 @D6 @negative
  Scenario Outline: A failed business check rejects the signed usage contract
    Given a Consumer-side usage contract in establishment status FINALIZING
    When the connector submits the signed credential with federated issuer and <defect>
    Then the validation ends with result REJECTED and reason <reason>
    And the usage contract reads establishmentStatus TERMINATED
    And the usage contract reads lifecycleStatus TERMINATED
    And the connector is told that the negotiation is terminated with reason <reason>
    And no email notification is published for this negotiation
    And the Consumer wallet does not hold the rejected credential

    Examples:
      | defect                        | reason                               |
      | invalid signature             | INVALID_PROVIDER_SIGNATURE           |
      | another assetId               | PAYLOAD_INTEGRITY_MISMATCH           |
      | another consumerId            | PAYLOAD_INTEGRITY_MISMATCH           |
      | another offerHash             | PAYLOAD_INTEGRITY_MISMATCH           |
      | expired validity              | CONTRACT_VALIDITY_ISSUE              |
      | future validity               | CONTRACT_VALIDITY_ISSUE              |
      | untrusted issuer              | PROVIDER_CREDENTIAL_TRUST_ISSUE      |
      | revoked status                | PROVIDER_CREDENTIAL_TRUST_ISSUE      |
      | without offerHash             | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

  @AC_SIMPL-21948_AC7 @AC_SIMPL-35994_AC9 @D16 @negative
  Scenario: The same signed usage contract is refused the second time
    Given a Consumer-side usage contract in establishment status FINALIZING
    When the connector submits the signed credential with none
    Then the validation ends with result SUCCESS
    When the connector submits the same signed credential again
    Then the answer is a 409 problem
    And the usage contract reads establishmentStatus FINALIZED

  @AC_SIMPL-21948_AC8 @AC_SIMPL-35994_AC10 @D16 @D41 @serial @negative
  Scenario: A technical error gives FAILED and the credential can be sent again
    Given a Consumer-side usage contract in establishment status FINALIZING
    And the signer stub is in mode FAIL_500
    When the connector submits the signed credential with federated issuer
    Then the validation ends with result FAILED and reason TECHNICAL_VALIDATION_ERROR
    And the usage contract reads establishmentStatus FINALIZING
    And the connector is told that the validation failed technically
    When the signer stub recovers
    And the connector submits the same signed credential again
    Then the validation ends with result SUCCESS
    And the usage contract reads establishmentStatus FINALIZED

  @AC_SIMPL-19927_AC2 @AC_SIMPL-19927_AC3 @AC_SIMPL-19927_AC4 @D19 @D41 @serial @negative
  Scenario Outline: A wallet failure after validation can be retried
    Given a Consumer-side usage contract in establishment status FINALIZING
    And the wallet stub is in mode <mode>
    When the connector submits the signed credential with none
    Then the validation ends with result FAILED and reason TECHNICAL_VALIDATION_ERROR
    And the validation detail says <message>
    And the usage contract reads establishmentStatus FINALIZING
    When the wallet stub recovers
    And the connector submits the same signed credential again
    Then the validation ends with result SUCCESS
    And the usage contract reads establishmentStatus FINALIZED
    And the Consumer wallet holds the Provider's signed usage contract

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |

  # D17 check 1 needs a stored record that lacks data. The optional ids of the offer delivery could
  # produce one, but no decision says whether accept still works then. See COVERAGE.md.
  @AC_SIMPL-21948_AC9 @AC_SIMPL-35994_AC11 @D17 @negative @wip
  Scenario: Missing stored contract data rejects the validation
    Given a new negotiation on the Consumer side
    When the connector delivers the usage contract offer with assetId set to <missing>
    And the user accepts the offer
    And the connector submits the signed credential with none
    Then the validation ends with result REJECTED and reason MISSING_CONTRACT_DATA

  @D55 @D17
  Scenario: Credential dates with another offset are accepted and returned in UTC
    Given a Consumer-side usage contract in establishment status FINALIZING
    When the connector submits the signed credential with dates with an offset
    Then the validation ends with result SUCCESS
    And the expiration date is the validUntil of the Provider's credential
