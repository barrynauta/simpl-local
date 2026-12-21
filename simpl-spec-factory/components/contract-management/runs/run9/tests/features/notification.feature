Feature: Email notification after a failed validation (SIMPL-21966)

  @AC_SIMPL-21966_AC1 @AC_SIMPL-21966_AC2 @AC_SIMPL-21966_AC4 @D20 @D51 @E4
  Scenario Outline: A rejected validation notifies the Consumer
    Given a Provider-side usage contract "created" with a Consumer of its own
    And the participant directory knows the email of the Consumer
    When the connector submits the Consumer credential "<variant>" with a correlation id
    Then the validation result becomes "REJECTED" with reason "<reason>"
    And an email notification for this negotiation is published
    And the email notification is addressed to the Consumer and names the reason "<reason>"
    And the email notification is a CloudEvent with the correlation id
    And the email notification carries the correlation id of the request

    Examples:
      | variant           | reason                          |
      | invalid signature | INVALID_CONSUMER_SIGNATURE      |
      | untrusted issuer  | CONSUMER_CREDENTIAL_TRUST_ISSUE |

  @D20 @AC_SIMPL-21966_AC1 @negative
  Scenario: A rejection on the Consumer side does not notify
    Given a Consumer-side usage contract "accepted" with a Consumer of its own
    And the participant directory knows the email of the Consumer
    When the connector submits the Provider credential "invalid signature"
    Then the validation result becomes "REJECTED" with reason "INVALID_PROVIDER_SIGNATURE"
    And no email notification for this negotiation is published

  @D20 @D16 @negative
  Scenario: A refused duplicate does not notify again
    Given a Provider-side usage contract "created" with a Consumer of its own
    And the participant directory knows the email of the Consumer
    When the connector submits the Consumer credential "expired"
    Then the validation result becomes "REJECTED" with reason "CONTRACT_VALIDITY_ISSUE"
    And an email notification for this negotiation is published
    When the connector submits the Consumer credential "expired"
    Then the response is the problem 409
    And only one email notification for this negotiation is published

  @AC_SIMPL-21966_AC3 @D20 @negative
  Scenario: The Consumer has no known email
    Given a Provider-side usage contract "created" with a Consumer of its own
    When the connector submits the Consumer credential "expired"
    Then the validation result becomes "REJECTED" with reason "CONTRACT_VALIDITY_ISSUE"
    And no email notification for this negotiation is published

  @D20 @AC_SIMPL-21966_AC1 @negative
  Scenario Outline: Success and technical failure do not notify
    Given a Provider-side usage contract "created" with a Consumer of its own
    And the participant directory knows the email of the Consumer
    When the connector submits the Consumer credential "<variant>"
    Then the validation result becomes "<result>"
    And no email notification for this negotiation is published

    Examples:
      | variant                 | result  |
      | valid                   | SUCCESS |
      | indeterminate signature | FAILED  |

  @AC_SIMPL-21966_AC3 @D20 @serial @negative
  Scenario: The participant directory fails
    Given a Provider-side usage contract "created" with a Consumer of its own
    And the participants stub answers in mode FAIL_500
    When the connector submits the Consumer credential "expired"
    Then the validation result becomes "REJECTED" with reason "CONTRACT_VALIDITY_ISSUE"
    And no email notification for this negotiation is published

  @AC_SIMPL-21966_AC5 @D20 @wip
  Scenario: The broker refuses the notification
    Given a Provider-side usage contract "created" with a Consumer of its own
    And the participant directory knows the email of the Consumer
    When the connector submits the Consumer credential "expired"
    Then the validation result becomes "REJECTED" with reason "CONTRACT_VALIDITY_ISSUE"
