Feature: The Provider notifies the Consumer about a signed offer that cannot be validated

  @AC_SIMPL-21966_AC1 @AC_SIMPL-21966_AC2 @AC_SIMPL-21966_AC4 @D20 @D51 @E7
  Scenario: A rejected validation publishes an email notification for the Consumer
    Given a Provider usage contract that is "created"
    And the participant directory knows the Consumer email address
    And the notification topic is watched
    When the Consumer-signed credential with an invalid signature is submitted with correlation id
    Then the validation result becomes "REJECTED"
    And an email notification with reason "INVALID_CONSUMER_SIGNATURE" is published for the Consumer
    And the notification is a CloudEvent in binary mode
    And the notification carries the correlation id of the submission
    And the participant directory was asked for the Consumer

  @AC_SIMPL-21966_AC1 @D20
  Scenario: A payload mismatch also notifies, and only once
    Given a Provider usage contract that is "created"
    And the participant directory knows the Consumer email address
    And the notification topic is watched
    When the Consumer-signed credential is submitted with defect "asset-mismatch"
    Then an email notification with reason "PAYLOAD_INTEGRITY_MISMATCH" is published for the Consumer
    When the same credential is submitted again
    Then the response status is 409
    And no further email notification is published

  @AC_SIMPL-21966_AC3 @D20 @negative
  Scenario: Without an email address nothing is published
    Given a Provider usage contract that is "created"
    And the notification topic is watched
    When the Consumer-signed credential is submitted with defect "invalid-signature"
    Then the validation result becomes "REJECTED"
    And no email notification is published

  @AC_SIMPL-21966_AC3 @D20 @D32 @serial @negative
  Scenario: A failing participant directory publishes nothing and keeps the result
    Given a Provider usage contract that is "created"
    And the participant directory knows the Consumer email address
    And the notification topic is watched
    And the neighbour "participants" is in mode "FAIL_500"
    When the Consumer-signed credential is submitted with defect "invalid-signature"
    Then the validation result becomes "REJECTED"
    And no email notification is published

  @D20 @D16 @negative
  Scenario: A FAILED validation publishes nothing
    Given a Provider usage contract that is "created"
    And the participant directory knows the Consumer email address
    And the notification topic is watched
    When the Consumer-signed credential is submitted with defect "indeterminate"
    Then the validation result becomes "FAILED"
    And no email notification is published

  @D20 @negative
  Scenario: A successful validation publishes nothing
    Given a Provider usage contract that is "created"
    And the participant directory knows the Consumer email address
    And the notification topic is watched
    When the Consumer-signed credential is submitted
    Then the validation result becomes "SUCCESS"
    And no email notification is published

  @D20 @negative
  Scenario: A rejection on the Consumer side publishes nothing
    Given a Consumer usage contract that is "finalizing"
    And the participant directory knows the Consumer email address
    And the notification topic is watched
    When the Provider-signed credential is submitted with defect "invalid-signature"
    Then the validation result becomes "REJECTED"
    And no email notification is published

  @AC_SIMPL-21966_AC5 @D20 @wip
  Scenario: A failed hand-over to the broker is logged and does not change the result
    # The suite cannot stop the broker, and the log line is not visible from outside.
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted with defect "invalid-signature"
    Then the validation result becomes "REJECTED"
