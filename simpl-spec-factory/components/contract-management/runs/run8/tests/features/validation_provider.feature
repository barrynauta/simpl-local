Feature: The Provider validates the offer signed by the Consumer (SIMPL-19933)

  @AC_SIMPL-19933_AC10 @AC_SIMPL-19933_AC1 @D16
  Scenario: Validation is asynchronous and successful
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with none
    Then the submission is accepted without a validation result
    And the validation ends with result SUCCESS
    And the usage contract reads establishmentStatus FINALIZING

  @AC_SIMPL-19933_AC1 @D17 @D5
  Scenario Outline: Acceptable variants pass
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with <variant>
    Then the validation ends with result SUCCESS

    Examples:
      | variant                        |
      | validity within the clock skew |
      | no validUntil                  |
      | an extra subject field         |
      | federated issuer               |

  @AC_SIMPL-19933_AC2 @AC_SIMPL-19933_AC4 @AC_SIMPL-19933_AC5 @AC_SIMPL-19933_AC6 @D16 @D17 @D6 @D13 @negative @OWA-API10
  Scenario Outline: A failed business check rejects the offer and ends the negotiation
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with <defect>
    Then the validation ends with result REJECTED and reason <reason>
    And the usage contract reads establishmentStatus TERMINATED
    And the usage contract reads lifecycleStatus TERMINATED
    And the connector is told that the negotiation is terminated with reason <reason>
    And the Provider does not sign

    Examples:
      | defect                                 | reason                               |
      | invalid signature                      | INVALID_CONSUMER_SIGNATURE           |
      | expired validity                       | CONTRACT_VALIDITY_ISSUE              |
      | future validity                        | CONTRACT_VALIDITY_ISSUE              |
      | untrusted issuer                       | CONSUMER_CREDENTIAL_TRUST_ISSUE      |
      | revoked status                         | CONSUMER_CREDENTIAL_TRUST_ISSUE      |
      | suspended status                       | CONSUMER_CREDENTIAL_TRUST_ISSUE      |
      | without offerHash                      | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | without assetId                        | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | a number as assetId                    | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | without assetId and expired validity   | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |
      | expired validity and untrusted issuer  | CONTRACT_VALIDITY_ISSUE              |
      | untrusted issuer and invalid signature | CONSUMER_CREDENTIAL_TRUST_ISSUE      |

  @AC_SIMPL-19933_AC3 @D17 @D38 @D66 @negative @SEC-X02
  Scenario Outline: A payload that differs from the stored offer is not signed
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with another <field>
    Then the validation does not succeed for a payload mismatch

    Examples:
      | field                 |
      | contractNegotiationId |
      | assetId               |
      | providerId            |
      | consumerId            |
      | offerHash             |

  @AC_SIMPL-19933_AC7 @D16 @negative
  Scenario Outline: A repeated submission after a final result gives 409 and changes nothing
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with <defect>
    Then the validation ends with result <result>
    When the connector submits the same signed credential again
    Then the answer is a 409 problem
    And the usage contract reads establishmentStatus <status>

    Examples:
      | defect            | result   | status     |
      | none              | SUCCESS  | FINALIZING |
      | invalid signature | REJECTED | TERMINATED |

  @AC_SIMPL-19933_AC7 @D16 @serial @negative
  Scenario: A submission while the validation is running gives 409
    Given a Provider-side usage contract in establishment status CREATED
    When two submissions arrive while the first validation is still running
    Then the answer is a 409 problem

  @AC_SIMPL-19933_AC8 @D16 @D41 @D32 @serial @negative
  Scenario Outline: A technical error gives FAILED and the credential can be sent again
    Given a Provider-side usage contract in establishment status CREATED
    And the <stub> stub is in mode <mode>
    When the connector submits the signed credential with none
    Then the validation ends with result FAILED and reason TECHNICAL_VALIDATION_ERROR
    And the usage contract reads establishmentStatus FINALIZING
    And the connector is told that the validation failed technically
    When the <stub> stub recovers
    And the connector submits the same signed credential again
    Then the validation ends with result SUCCESS

    Examples:
      | stub      | mode     |
      | signer    | FAIL_500 |
      | vc-issuer | FAIL_500 |

  @AC_SIMPL-19933_AC8 @D17 @negative
  Scenario: An indeterminate signature gives FAILED
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with indeterminate signature
    Then the validation ends with result FAILED and reason TECHNICAL_VALIDATION_ERROR
    And the usage contract keeps establishmentStatus FINALIZING

  @AC_SIMPL-19933_AC6 @D16 @negative
  Scenario Outline: A body that is not a credential is refused at once
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits a credential without <member>
    Then the answer is a 400 problem
    And the usage contract keeps establishmentStatus CREATED

    Examples:
      | member            |
      | @context          |
      | type              |
      | issuer            |
      | credentialSubject |

  @AC_SIMPL-19933_AC6 @D16 @API-X03 @negative
  Scenario: A JSON array instead of a credential is refused
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits a JSON array instead of a credential
    Then the answer is a 400 problem

  @D16 @D27 @negative
  Scenario: A submission for an unknown negotiation gives 404
    When the connector submits a signed credential for an unknown negotiation
    Then the answer is a 404 problem

  @D16 @negative
  Scenario Outline: A record in the wrong state gives 409
    Given a Provider-side usage contract in establishment status <status>
    When the connector submits the signed credential with none
    Then the answer is a 409 problem
    And the usage contract keeps establishmentStatus <status>

    Examples:
      | status     |
      | INITIATED  |
      | TERMINATED |
      | FINALIZED  |

  @D47 @D16 @negative
  Scenario Outline: A second usage contract for the same Consumer and resource is refused before signing
    Given another Provider-side usage contract in establishment status <first>
    And a second negotiation for the same Consumer and resource on the Provider side
    And the Provider has created the offer for this negotiation
    When the connector submits the signed credential with none
    Then the validation ends with result REJECTED and reason EXISTING_USAGE_CONTRACT
    And the usage contract reads establishmentStatus TERMINATED
    And the connector is told that the negotiation is terminated with reason EXISTING_USAGE_CONTRACT

    Examples:
      | first      |
      | FINALIZED  |
      | FINALIZING |

  @AC_SIMPL-19933_AC1 @D36 @D16
  Scenario: A credential with further top-level members stays open and passes
    Given a Provider-side usage contract in establishment status CREATED
    When the connector submits the signed credential with extra top-level members
    Then the submission is accepted without a validation result
    And the validation ends with result SUCCESS

  @D47 @D11 @negative
  Scenario: A suspended usage contract for the same Consumer and resource also blocks signing
    Given another usage contract on the Provider side in lifecycle state SUSPENDED
    And a second negotiation for the same Consumer and resource on the Provider side
    And the Provider has created the offer for this negotiation
    When the connector submits the signed credential with none
    Then the validation ends with result REJECTED and reason EXISTING_USAGE_CONTRACT
