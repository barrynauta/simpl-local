Feature: Consumer validates the Provider-signed usage contract (SIMPL-21948, SIMPL-35994, SIMPL-19927)

  @D16 @D40 @D10 @D17 @D13
  Scenario Outline: A valid usage contract is finalised and stored
    Given a Consumer-side usage contract "accepted"
    When the connector submits the Provider credential "<variant>"
    Then the response status is 200
    And the response field "status" is "INITIATED"
    And the response has no validation result
    And the validation result becomes "SUCCESS"
    And the usage contract has establishmentStatus "FINALIZED"
    And the usage contract has lifecycleStatus "ACTIVE"
    And the usage contract has processStatus "NONE"
    And the wallet holds the Provider-signed usage contract
    And the usage contract expires when the Provider VC ends
    And the connector received a "USAGE_CONTRACT_CONFIRMED" notification
    And the notification payload field "contractAgreementId" is "{ca}"

    @AC_SIMPL-21948_AC1 @AC_SIMPL-21948_AC10 @AC_SIMPL-19927_AC1
    Examples: own data space
      | variant |
      | valid   |

    @AC_SIMPL-35994_AC3 @AC_SIMPL-35994_AC12 @E5 @D1
    Examples: trusted data space
      | variant          |
      | federated issuer |

  @AC_SIMPL-19927_AC1 @D19 @D54
  Scenario: The Consumer side serves the signed usage contract
    Given a Consumer-side usage contract "active"
    When connector calls "get agreement file"
    Then the response status is 200
    And the response is the signed VC as "application/json"
    And the file is the submitted Provider VC

  @D16 @D17 @D13 @OWA-API10 @negative
  Scenario Outline: A business check fails
    Given a Consumer-side usage contract "accepted"
    When the connector submits the Provider credential "<variant>"
    Then the validation result becomes "REJECTED" with reason "<reason>"
    And the usage contract has establishmentStatus "TERMINATED"
    And the usage contract has lifecycleStatus "TERMINATED"
    And the connector received a "NEGOTIATION_TERMINATED" notification
    And the notification payload field "rejectionReason" is "<reason>"
    And the connector received no "USAGE_CONTRACT_CONFIRMED" notification

    @AC_SIMPL-21948_AC2 @AC_SIMPL-35994_AC4
    Examples: signature
      | variant                              | reason                     |
      | invalid signature                    | INVALID_PROVIDER_SIGNATURE |
      | federated issuer, invalid signature  | INVALID_PROVIDER_SIGNATURE |

    @AC_SIMPL-21948_AC3 @AC_SIMPL-35994_AC5
    Examples: integrity
      | variant              | reason                     |
      | different assetId    | PAYLOAD_INTEGRITY_MISMATCH |
      | different offerHash  | PAYLOAD_INTEGRITY_MISMATCH |
      | different consumerId | PAYLOAD_INTEGRITY_MISMATCH |

    @AC_SIMPL-21948_AC4 @AC_SIMPL-35994_AC6
    Examples: validity
      | variant       | reason                  |
      | expired       | CONTRACT_VALIDITY_ISSUE |
      | not yet valid | CONTRACT_VALIDITY_ISSUE |

    @AC_SIMPL-21948_AC5 @AC_SIMPL-35994_AC7
    Examples: trust
      | variant          | reason                          |
      | revoked          | PROVIDER_CREDENTIAL_TRUST_ISSUE |
      | suspended        | PROVIDER_CREDENTIAL_TRUST_ISSUE |
      | untrusted issuer | PROVIDER_CREDENTIAL_TRUST_ISSUE |

    @AC_SIMPL-21948_AC6 @AC_SIMPL-35994_AC8
    Examples: schema
      | variant             | reason                               |
      | missing providerId  | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | wrong type assetId  | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

  @AC_SIMPL-21948_AC7 @AC_SIMPL-35994_AC9 @D16 @negative
  Scenario: The same signed usage contract arrives twice
    Given a Consumer-side usage contract "accepted"
    When the connector submits a valid credential and keeps it
    Then the usage contract has establishmentStatus "FINALIZED"
    When I keep the usage contract as it is now
    And the connector submits the same credential again
    Then the response is the problem 409
    And the usage contract is unchanged

  @AC_SIMPL-21948_AC8 @AC_SIMPL-35994_AC10 @D16 @D41 @serial @negative
  Scenario: A technical error gives FAILED and a resubmission succeeds
    Given a Consumer-side usage contract "accepted"
    And the signer stub answers in mode FAIL_500
    When the connector submits the Provider credential "valid"
    Then the validation result becomes "FAILED" with reason "TECHNICAL_VALIDATION_ERROR"
    And the usage contract has establishmentStatus "FINALIZING"
    And the connector received a "VALIDATION_FAILED" notification
    When the signer stub works again
    And the connector submits the Provider credential "valid"
    Then the validation result becomes "SUCCESS"
    And the usage contract has establishmentStatus "FINALIZED"

  @AC_SIMPL-19927_AC2 @AC_SIMPL-19927_AC3 @AC_SIMPL-19927_AC4 @D19 @D16 @D41 @serial @negative
  Scenario Outline: The wallet fails when the Consumer side stores
    Given a Consumer-side usage contract "accepted"
    And the wallet stub answers in mode <mode>
    When the connector submits the Provider credential "valid"
    Then the validation result becomes "FAILED" with reason "TECHNICAL_VALIDATION_ERROR"
    And the validation detail is "<message>"
    And the usage contract has establishmentStatus "FINALIZING"
    And the connector received no "USAGE_CONTRACT_CONFIRMED" notification
    When the wallet stub works again
    And the connector submits the Provider credential "valid"
    Then the usage contract has establishmentStatus "FINALIZED"

    @AC_SIMPL-19927_AC2
    Examples:
      | mode        | message                             |
      | UNAVAILABLE | Secure storage location unavailable |

    @AC_SIMPL-19927_AC3
    Examples:
      | mode | message                         |
      | FULL | Secure storage location is full |

    @AC_SIMPL-19927_AC4
    Examples:
      | mode      | message                              |
      | CORRUPTED | Secure storage location is corrupted |

  @D16 @negative
  Scenario: A signed usage contract before the Consumer accepted
    Given a Consumer-side usage contract "created"
    When the connector submits the Provider credential "valid"
    Then the response is the problem 409
    And the usage contract has establishmentStatus "CREATED"
