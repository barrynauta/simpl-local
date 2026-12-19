Feature: The Consumer validates the usage contract signed by the Provider

  @D16 @D17 @D19 @D40 @D10
  Scenario Outline: A valid signed usage contract is validated, stored and confirmed
    Given a Consumer usage contract that is "finalizing"
    When the Provider-signed credential of a "<issuer>" issuer is submitted with defect "none"
    Then the validation is accepted
    And the validation result becomes "SUCCESS"
    And within 10 seconds the usage contract shows
      | establishmentStatus | FINALIZED |
      | lifecycleStatus     | ACTIVE    |
    And the expiration date equals the end of the signed usage contract
    And the wallet holds the received Provider-signed credential of this negotiation
    And the connector receives a "USAGE_CONTRACT_CONFIRMED" notification
    And the notification payload field "contractAgreementId" is "{agr}"

    @AC_SIMPL-21948_AC1 @AC_SIMPL-21948_AC10 @AC_SIMPL-19927_AC1
    Examples:
      | issuer   |
      | provider |

    @AC_SIMPL-35994_AC3 @AC_SIMPL-35994_AC12 @D1 @E5
    Examples:
      | issuer    |
      | federated |

  @D16 @D17 @negative
  Scenario Outline: A failing business check rejects the signed usage contract
    Given a Consumer usage contract that is "finalizing"
    When the Provider-signed credential of a "<issuer>" issuer is submitted with defect "<defect>"
    Then the validation is accepted
    And the validation result becomes "REJECTED"
    And the rejection reason is "<reason>"
    And the usage contract shows
      | establishmentStatus | TERMINATED |
      | lifecycleStatus     | TERMINATED |
    And the connector receives a "NEGOTIATION_TERMINATED" notification
    And the notification payload field "rejectionReason" is "<reason>"
    And the wallet has no record of the submitted credential
    And the connector receives no "USAGE_CONTRACT_CONFIRMED" notification

    @AC_SIMPL-21948_AC2
    Examples:
      | issuer   | defect            | reason                     |
      | provider | invalid-signature | INVALID_PROVIDER_SIGNATURE |

    @AC_SIMPL-35994_AC4 @D1
    Examples:
      | issuer    | defect            | reason                     |
      | federated | invalid-signature | INVALID_PROVIDER_SIGNATURE |

    @AC_SIMPL-21948_AC3 @AC_SIMPL-35994_AC5
    Examples:
      | issuer    | defect             | reason                     |
      | provider  | asset-mismatch     | PAYLOAD_INTEGRITY_MISMATCH |
      | federated | offerhash-mismatch | PAYLOAD_INTEGRITY_MISMATCH |

    @AC_SIMPL-21948_AC4 @AC_SIMPL-35994_AC6
    Examples:
      | issuer    | defect        | reason                  |
      | provider  | expired       | CONTRACT_VALIDITY_ISSUE |
      | federated | not-yet-valid | CONTRACT_VALIDITY_ISSUE |

    @AC_SIMPL-21948_AC5 @AC_SIMPL-35994_AC7
    Examples:
      | issuer    | defect           | reason                          |
      | provider  | untrusted-issuer | PROVIDER_CREDENTIAL_TRUST_ISSUE |
      | provider  | revoked          | PROVIDER_CREDENTIAL_TRUST_ISSUE |
      | federated | suspended        | PROVIDER_CREDENTIAL_TRUST_ISSUE |

    @AC_SIMPL-21948_AC6 @AC_SIMPL-35994_AC8
    Examples:
      | issuer   | defect        | reason                             |
      | provider | missing-field | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

  @AC_SIMPL-21948_AC7 @AC_SIMPL-35994_AC9 @D16 @negative
  Scenario: The same signed usage contract received again is refused
    Given a Consumer usage contract that is "finalizing"
    When the Provider-signed credential is submitted
    Then the validation result becomes "SUCCESS"
    When the same credential is submitted again
    Then the response is a problem 409 "conflict"
    And the usage contract shows
      | establishmentStatus | FINALIZED |

  @AC_SIMPL-21948_AC8 @AC_SIMPL-35994_AC10 @D16 @D41 @serial @negative
  Scenario: A technical error gives FAILED and the contract can be submitted again
    Given a Consumer usage contract that is "finalizing"
    And the neighbour "signer" is in mode "UNAVAILABLE"
    When the Provider-signed credential is submitted
    Then the validation result becomes "FAILED"
    And the rejection reason is "TECHNICAL_VALIDATION_ERROR"
    And the usage contract shows
      | establishmentStatus | FINALIZING |
      | lifecycleStatus     | PENDING    |
    And the connector receives a "VALIDATION_FAILED" notification
    When the neighbour "signer" works again
    And the Provider-signed credential is submitted
    Then the validation result becomes "SUCCESS"

  @AC_SIMPL-21948_AC9 @AC_SIMPL-35994_AC11 @D16 @D17 @negative
  Scenario: Missing data on the Consumer side rejects the signed usage contract
    Given a new negotiation on the Consumer side
    When the Consumer side receives an offer without "assetId"
    Then the response status is 200
    When the writer decides "ACCEPTED" on the offer
    Then the response status is 200
    When the Provider-signed credential is submitted
    Then the validation result becomes "REJECTED"
    And the rejection reason is "MISSING_CONTRACT_DATA"

  @AC_SIMPL-19927_AC2 @AC_SIMPL-19927_AC3 @AC_SIMPL-19927_AC4 @D19 @serial @negative
  Scenario Outline: A wallet failure after validation gives the storage message
    Given a Consumer usage contract that is "finalizing"
    And the neighbour "wallet" is in mode "<mode>"
    When the Provider-signed credential is submitted
    Then the validation result becomes "FAILED"
    And the rejection reason is "TECHNICAL_VALIDATION_ERROR"
    And the validation detail is "<message>"
    And the usage contract shows
      | establishmentStatus | FINALIZING |
    When the neighbour "wallet" works again
    And the Provider-signed credential is submitted
    Then the validation result becomes "SUCCESS"

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |

  @D40 @D6 @negative
  Scenario: On the Consumer side the status FINALIZED is only a confirmation
    Given a Consumer usage contract that is "finalizing"
    When the usage contract status "FINALIZED" is sent by the connector
    Then the response is a problem 409 "conflict"

  @D40 @D6
  Scenario: The connector can terminate a Consumer side establishment
    Given a Consumer usage contract that is "finalizing"
    When the usage contract status "TERMINATED" is sent by the connector
    Then the response status is 200
    And the usage contract shows
      | establishmentStatus | TERMINATED |

  @D41 @E9 @slow
  Scenario Outline: An establishment that does not progress is terminated
    Given <setup>
    Then within 45 seconds the usage contract shows
      | establishmentStatus | TERMINATED |
      | lifecycleStatus     | TERMINATED |
    And the connector receives a "NEGOTIATION_TERMINATED" notification
    And the notification payload field "rejectionReason" is "ESTABLISHMENT_TIMEOUT"

    Examples:
      | setup                                              |
      | a Provider usage contract that is "initiated"      |
      | a Provider usage contract that is "created"        |
      | a Provider usage contract that is "signed"         |
      | a Consumer usage contract that is "finalizing"     |
