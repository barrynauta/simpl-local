Feature: The Provider notifies the Consumer about a signed offer that failed validation (SIMPL-21966)

  @AC_SIMPL-21966_AC1 @AC_SIMPL-21966_AC2 @AC_SIMPL-21966_AC4 @D20 @D51 @E7 @E4
  Scenario Outline: A rejected validation publishes one email notification
    Given a new negotiation on the Provider side
    And the participant directory knows the Consumer's email address
    And the Provider has created the offer for this negotiation
    When the connector submits the signed credential with <defect> under a known correlation id
    Then the validation ends with result REJECTED and reason <reason>
    And one email notification for the Consumer is published with reason <reason>
    And the participant directory was asked for the Consumer

    Examples:
      | defect            | reason                               |
      | invalid signature | INVALID_CONSUMER_SIGNATURE           |
      | untrusted issuer  | CONSUMER_CREDENTIAL_TRUST_ISSUE      |
      | without offerHash | SCHEMA_OR_CONTENT_VALIDATION_FAILURE |

  @AC_SIMPL-21966_AC3 @D20 @negative
  Scenario: An unknown recipient means nothing is published
    Given a new negotiation on the Provider side
    And the participant directory does not know the Consumer
    And the Provider has created the offer for this negotiation
    When the connector submits the signed credential with invalid signature
    Then the validation ends with result REJECTED
    And no email notification is published for this negotiation

  @AC_SIMPL-21966_AC3 @D20 @negative @serial
  Scenario: A failing participant directory means nothing is published
    Given a new negotiation on the Provider side
    And the participant directory knows the Consumer's email address
    And the Provider has created the offer for this negotiation
    And the participants stub is in mode FAIL_500
    When the connector submits the signed credential with invalid signature
    Then the validation ends with result REJECTED and reason INVALID_CONSUMER_SIGNATURE
    And no email notification is published for this negotiation

  @AC_SIMPL-21966_AC1 @D20 @negative
  Scenario Outline: Success and technical errors send no email
    Given a new negotiation on the Provider side
    And the participant directory knows the Consumer's email address
    And the Provider has created the offer for this negotiation
    When the connector submits the signed credential with <defect>
    Then the validation ends with result <result>
    And no email notification is published for this negotiation

    Examples:
      | defect                  | result  |
      | none                    | SUCCESS |
      | indeterminate signature | FAILED  |

  @AC_SIMPL-21966_AC1 @D20 @D16 @negative
  Scenario: A duplicate submission sends no second email
    Given a new negotiation on the Provider side
    And the participant directory knows the Consumer's email address
    And the Provider has created the offer for this negotiation
    When the connector submits the signed credential with invalid signature
    Then the validation ends with result REJECTED
    When the connector submits the same signed credential again
    Then the answer is a 409 problem
    And exactly one email notification stays published for this negotiation
