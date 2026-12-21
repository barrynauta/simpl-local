Feature: Provider validates the Consumer-signed offer (SIMPL-19933)

  @AC_SIMPL-19933_AC1 @AC_SIMPL-19933_AC10 @AC_SIMPL-19934_AC1 @D16 @D18 @D40 @D13
  Scenario: A valid offer is accepted, signed and waits for the Consumer
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "valid"
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "INITIATED"
    And the response has no validation result
    And the validation result becomes "SUCCESS"
    And the VC Issuer was called for this negotiation
    And the Signer Service was called for this negotiation
    And the connector received a "USAGE_CONTRACT_SIGNED" notification
    And the VC in the notification carries the contract claims of the record
    And the usage contract has establishmentStatus "FINALIZING"
    And the usage contract has lifecycleStatus "PENDING"
    And the usage contract has a UTC providerSignatureDate

  @AC_SIMPL-19933_AC1 @D17 @E5
  Scenario Outline: A validity period inside the clock skew is accepted
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "<variant>"
    Then the validation result becomes "SUCCESS"

    Examples:
      | variant                        |
      | expired within skew            |
      | not yet valid within skew      |
      | no validUntil                  |

  @AC_SIMPL-19933_AC2 @AC_SIMPL-19933_AC3 @AC_SIMPL-19933_AC4 @AC_SIMPL-19933_AC5 @AC_SIMPL-19933_AC6 @D16 @D17 @D38 @D13 @OWT-A08 @negative
  Scenario Outline: A business check fails
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "<variant>"
    Then the response status is 200
    And the validation result becomes "REJECTED" with reason "<reason>"
    And the usage contract has establishmentStatus "TERMINATED"
    And the usage contract has lifecycleStatus "TERMINATED"
    And the usage contract has no providerSignatureDate
    And the connector received a "NEGOTIATION_TERMINATED" notification
    And the notification payload field "rejectionReason" is "<reason>"
    And the connector received no "USAGE_CONTRACT_SIGNED" notification

    @AC_SIMPL-19933_AC2
    Examples: signature
      | variant           | reason                     |
      | invalid signature | INVALID_CONSUMER_SIGNATURE |

    @AC_SIMPL-19933_AC4
    Examples: validity
      | variant       | reason                  |
      | expired       | CONTRACT_VALIDITY_ISSUE |
      | not yet valid | CONTRACT_VALIDITY_ISSUE |

    @AC_SIMPL-19933_AC5
    Examples: trust
      | variant          | reason                          |
      | revoked          | CONSUMER_CREDENTIAL_TRUST_ISSUE |
      | suspended        | CONSUMER_CREDENTIAL_TRUST_ISSUE |
      | untrusted issuer | CONSUMER_CREDENTIAL_TRUST_ISSUE |

    @AC_SIMPL-19933_AC6
    Examples: schema
      | variant            | reason                               |
      | missing assetId    | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | missing offerHash  | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | wrong type assetId | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

  # D16, D17 (check 3) and D38 say REJECTED; D66 says FAILED. Both are accepted until the owner decides.
  @AC_SIMPL-19933_AC3 @D16 @D17 @D38 @D66 @D13 @OWT-A08 @negative
  Scenario Outline: A claim that differs from the Provider's record is never signed
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "<variant>"
    Then the response status is 200
    And the validation refuses the claim mismatch
    And the usage contract has no providerSignatureDate
    And the connector received no "USAGE_CONTRACT_SIGNED" notification

    Examples:
      | variant                              |
      | different assetId                    |
      | different consumerId                 |
      | different providerId                 |
      | different contractNegotiationId      |
      | different offerHash                  |
      | different assetId, invalid signature |

  @D17 @AC_SIMPL-19933_AC3 @AC_SIMPL-19933_AC4 @negative
  Scenario Outline: The first failing check in the decided order gives the reason
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "<variant>"
    Then the validation result becomes "REJECTED" with reason "<reason>"

    Examples:
      | variant                               | reason                     |
      | expired, untrusted issuer             | CONTRACT_VALIDITY_ISSUE    |
      | untrusted issuer, invalid signature   | CONSUMER_CREDENTIAL_TRUST_ISSUE |

  @D47 @AC_SIMPL-19933_AC1 @negative
  Scenario Outline: A second usage contract for the same Consumer and resource is refused
    Given a Provider-side usage contract "<state>"
    And another Provider-side usage contract "created" for the same Consumer and resource
    When the connector submits the Consumer credential "valid"
    Then the validation result becomes "REJECTED" with reason "EXISTING_USAGE_CONTRACT"
    And the usage contract has establishmentStatus "TERMINATED"

    Examples:
      | state                 |
      | active                |
      | awaiting confirmation |

  @AC_SIMPL-19933_AC7 @D16 @negative
  Scenario: The same credential is submitted again after success
    Given a Provider-side usage contract "created"
    When the connector submits a valid credential and keeps it
    Then the validation result becomes "SUCCESS"
    And the usage contract has a UTC providerSignatureDate
    When I keep the usage contract as it is now
    And the connector submits the same credential again
    Then the response is the problem 409
    And the usage contract is unchanged

  @AC_SIMPL-19933_AC7 @D16 @serial @negative
  Scenario: A submission while a validation is running is refused
    Given a Provider-side usage contract "created"
    And the signer stub answers in mode TIMEOUT
    When the connector submits a valid credential and keeps it
    And the connector submits the same credential again
    Then the response is the problem 409
    And the validation result becomes "FAILED" with reason "TECHNICAL_VALIDATION_ERROR"

  @AC_SIMPL-19933_AC7 @D16 @negative
  Scenario: A replay after a rejection is refused
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "expired"
    Then the validation result becomes "REJECTED" with reason "CONTRACT_VALIDITY_ISSUE"
    When the connector submits the Consumer credential "valid"
    Then the response is the problem 409

  @AC_SIMPL-19933_AC8 @D16 @D41 @D13 @D32 @serial @negative
  Scenario Outline: A technical error gives FAILED and the caller may submit again
    Given a Provider-side usage contract "created"
    And the <neighbour> stub answers in mode <mode>
    When the connector submits the Consumer credential "valid"
    Then the response status is 200
    And the validation result becomes "FAILED" with reason "TECHNICAL_VALIDATION_ERROR"
    And the usage contract has establishmentStatus "FINALIZING"
    And the connector received a "VALIDATION_FAILED" notification
    And the notification payload field "rejectionReason" is "TECHNICAL_VALIDATION_ERROR"
    When the <neighbour> stub works again
    And the connector submits the Consumer credential "valid"
    Then the response status is 200
    And the validation result becomes "SUCCESS"

    Examples:
      | neighbour | mode     |
      | signer    | FAIL_500 |
      | vc-issuer | FAIL_500 |

  @AC_SIMPL-19933_AC8 @D16 @D17 @negative
  Scenario: An indeterminate signature is a technical failure
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "indeterminate signature"
    Then the validation result becomes "FAILED" with reason "TECHNICAL_VALIDATION_ERROR"
    And the usage contract has no providerSignatureDate

  @AC_SIMPL-19933_AC10 @D16 @negative
  Scenario Outline: The body is not a verifiable credential
    Given a Provider-side usage contract "created"
    When the connector submits a credential without "<field>"
    Then the response is the problem 400
    And the usage contract has establishmentStatus "CREATED"

    Examples:
      | field             |
      | @context          |
      | type              |
      | issuer            |
      | credentialSubject |

  @D16 @negative
  Scenario: A JSON array is not a verifiable credential
    Given a Provider-side usage contract "created"
    When the connector submits a JSON array as the credential
    Then the response is the problem 400

  @D16 @negative
  Scenario: A verification for an unknown negotiation
    Given a new negotiation on the Provider side
    When the connector submits the Consumer credential "valid"
    Then the response is the problem 404
    And no usage contract is stored for this negotiation

  @D16 @negative @AC_SIMPL-19933_AC10
  Scenario: A verification before the offer was created
    Given a Provider-side usage contract "initiated"
    When the connector submits the Consumer credential "valid"
    Then the response is the problem 409
    And the usage contract has establishmentStatus "INITIATED"

  @D66 @SEC-X02 @AC_SIMPL-19934_AC1
  Scenario: The Provider signs only its own claims
    Given a Provider-side usage contract "created"
    When the connector submits the Consumer credential "extra claims"
    Then the validation result becomes "SUCCESS"
    And the connector received a "USAGE_CONTRACT_SIGNED" notification
    And the VC in the notification carries the contract claims of the record
    And the signed VC in the notification carries no claim of the other party beyond the contract fields
