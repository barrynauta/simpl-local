Feature: The Provider validates the usage contract offer signed by the Consumer

  @AC_SIMPL-19933_AC1 @AC_SIMPL-19933_AC10 @D16 @D17 @D40
  Scenario: A valid signed offer is validated asynchronously and the result is persisted
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted
    Then the validation is accepted
    And the validation result becomes "SUCCESS"
    And the usage contract shows
      | establishmentStatus | FINALIZING |
      | lifecycleStatus     | PENDING    |
    And the Signer Service checks the proof for this negotiation

  @AC_SIMPL-19933_AC1 @D17
  Scenario Outline: A validity period within the clock skew or without an end passes
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted with defect "<defect>"
    Then the validation is accepted
    And the validation result becomes "SUCCESS"

    Examples:
      | defect      |
      | within-skew |
      | ended-within-skew |
      | no-end      |

  @D17 @negative @D16 @D13
  Scenario Outline: A failing business check rejects the offer
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted with defect "<defect>"
    Then the validation is accepted
    And the validation result becomes "REJECTED"
    And the rejection reason is "<reason>"
    And the usage contract shows
      | establishmentStatus   | TERMINATED |
      | lifecycleStatus       | TERMINATED |
      | providerSignatureDate | <absent>   |
    And the connector receives a "NEGOTIATION_TERMINATED" notification
    And the notification payload field "rejectionReason" is "<reason>"
    And nothing shows that the wallet stores for this negotiation

    @AC_SIMPL-19933_AC2
    Examples: signature
      | defect            | reason                     |
      | invalid-signature | INVALID_CONSUMER_SIGNATURE |

    @AC_SIMPL-19933_AC3 @D38
    Examples: integrity
      | defect               | reason                     |
      | asset-mismatch       | PAYLOAD_INTEGRITY_MISMATCH |
      | consumer-mismatch    | PAYLOAD_INTEGRITY_MISMATCH |
      | provider-mismatch    | PAYLOAD_INTEGRITY_MISMATCH |
      | negotiation-mismatch | PAYLOAD_INTEGRITY_MISMATCH |
      | offerhash-mismatch   | PAYLOAD_INTEGRITY_MISMATCH |

    @AC_SIMPL-19933_AC4
    Examples: validity
      | defect        | reason                  |
      | expired       | CONTRACT_VALIDITY_ISSUE |
      | not-yet-valid | CONTRACT_VALIDITY_ISSUE |
      | starts-after-skew | CONTRACT_VALIDITY_ISSUE |

    @AC_SIMPL-19933_AC5 @E5
    Examples: trust
      | defect           | reason                          |
      | untrusted-issuer | CONSUMER_CREDENTIAL_TRUST_ISSUE |
      | revoked          | CONSUMER_CREDENTIAL_TRUST_ISSUE |
      | suspended        | CONSUMER_CREDENTIAL_TRUST_ISSUE |

    @AC_SIMPL-19933_AC6
    Examples: structure
      | defect        | reason                             |
      | missing-field | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | wrong-type    | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

    @AC_SIMPL-19933_AC3 @AC_SIMPL-19933_AC4
    Examples: the first failing check in the order of D17 gives the reason
      | defect                        | reason                     |
      | mismatch-and-expired          | PAYLOAD_INTEGRITY_MISMATCH |
      | expired-and-invalid-signature | CONTRACT_VALIDITY_ISSUE    |

  @AC_SIMPL-19933_AC6 @D16 @negative
  Scenario Outline: A body without a required member gives 400 and changes nothing
    Given a Provider usage contract that is "created"
    When a credential without "<member>" is submitted
    Then the response is a problem 400 "badRequest"
    And the usage contract shows
      | establishmentStatus | CREATED  |
      | validation          | <absent> |

    Examples:
      | member            |
      | @context          |
      | type              |
      | issuer            |
      | credentialSubject |

  @D16 @D36
  Scenario: Unknown members of a credential are allowed
    Given a Provider usage contract that is "created"
    When a credential with an additional unknown member is submitted
    Then the response status is 200

  @D16 @negative
  Scenario: An unknown negotiation gives 404
    Given a new negotiation
    When the Consumer-signed credential is submitted
    Then the response is a problem 404 "notFound"

  @D16 @negative
  Scenario Outline: A record that does not expect a validation gives 409
    Given a Provider usage contract that is "<state>"
    When the Consumer-signed credential is submitted
    Then the response is a problem 409 "conflict"

    Examples:
      | state            |
      | initiated        |
      | terminated-offer |
      | active           |

  @AC_SIMPL-19933_AC7 @D16 @negative
  Scenario: The same signed offer received again is refused and changes nothing
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted
    Then the validation is accepted
    When the same credential is submitted again
    Then the response is a problem 409 "conflict"
    And the validation result becomes "SUCCESS"
    When the same credential is submitted again
    Then the response is a problem 409 "conflict"

  @AC_SIMPL-19933_AC8 @D16 @D17 @D41 @serial @negative
  Scenario Outline: A technical error gives FAILED and the offer can be submitted again
    Given a Provider usage contract that is "created"
    And the neighbour "<neighbour>" is in mode "<mode>"
    When the Consumer-signed credential is submitted
    Then the validation is accepted
    And the validation result becomes "FAILED"
    And the rejection reason is "TECHNICAL_VALIDATION_ERROR"
    And the usage contract shows
      | establishmentStatus   | FINALIZING |
      | providerSignatureDate | <absent>   |
    And the connector receives a "VALIDATION_FAILED" notification
    And the notification payload field "rejectionReason" is "TECHNICAL_VALIDATION_ERROR"
    When the neighbour "<neighbour>" works again
    And the Consumer-signed credential is submitted
    Then the validation result becomes "SUCCESS"

    Examples:
      | neighbour | mode        |
      | signer    | UNAVAILABLE |
      | vc-issuer | FAIL_500    |

  @AC_SIMPL-19933_AC8 @D17 @negative
  Scenario: A Signer Service that cannot decide gives FAILED
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted with defect "indeterminate"
    Then the validation result becomes "FAILED"
    And the rejection reason is "TECHNICAL_VALIDATION_ERROR"

  @AC_SIMPL-19933_AC9 @wip
  Scenario: Missing contract offer data rejects the offer
    # A Provider-side record is only created with all data (D12, D38), so this cannot be set up from outside.
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted
    Then the rejection reason is "MISSING_CONTRACT_DATA"

  @D47 @D11 @negative
  Scenario: A second usage contract for the same Consumer and resource is rejected before signing
    Given a Provider usage contract that is "active"
    And a second negotiation for the same Consumer and resource
    When the Provider creates the usage contract offer
    Then the response status is 201
    When the Consumer-signed credential is submitted
    Then the validation result becomes "REJECTED"
    And the rejection reason is "EXISTING_USAGE_CONTRACT"
    And the usage contract shows
      | establishmentStatus   | TERMINATED |
      | providerSignatureDate | <absent>   |

  @D47 @D11
  Scenario Outline: A usage contract for another Consumer or another resource does not block
    Given a Provider usage contract that is "active"
    And a second negotiation that shares only the <shared> with the first
    When the Provider creates the usage contract offer
    And the Consumer-signed credential is submitted
    Then the validation result becomes "SUCCESS"

    Examples:
      | shared   |
      | Consumer |
      | resource |

  @D47
  Scenario: A signed but unconfirmed usage contract also blocks a second one
    Given a Provider usage contract that is "signed"
    And a second negotiation for the same Consumer and resource
    When the Provider creates the usage contract offer
    And the Consumer-signed credential is submitted
    Then the validation result becomes "REJECTED"
    And the rejection reason is "EXISTING_USAGE_CONTRACT"
