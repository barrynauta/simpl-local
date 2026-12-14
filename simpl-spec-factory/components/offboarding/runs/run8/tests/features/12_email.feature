Feature: OFFB-12 The offboarded participant is told by e-mail

  Background:
    Given I am "operator1"

  @AC_OFFB-12_AC1 @AC_OFFB-12_AC2 @AC_OFFB-12_AC9 @E105 @E121 @D140 @D127 @D139 @OFFB-12
  Scenario: one plain EmailNotification with the rendered texts, then SENT
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published
    And the message is the plain EmailNotification to the address of P with no cc and no CloudEvents envelope
    And the subject and message are the e-mail texts rendered for P and the attempt
    And the message headers carry an eventId, a correlationId and a traceparent
    And within 30 seconds the attempt reads with notification "SENT"

  @AC_OFFB-12_AC3 @OFFB-12
  Scenario: no address: completed with NO_ADDRESS and no message
    Given P is an ACTIVE consumer whose checks pass
    And P has no applicantEmail
    When I off-board P
    Then result is "COMPLETED"
    And notification is "NO_ADDRESS"
    And participant.status is "OFFBOARDED"
    And no EmailNotification for P is published within 8 seconds

  @AC_OFFB-12_AC3 @OFFB-12
  Scenario Outline: STOPPED and INTERRUPTED send nothing
    Given P is an ACTIVE consumer whose checks pass
    And <cause>
    When I off-board P
    Then result is "<result>"
    And notification is "NOT_APPLICABLE"
    And no EmailNotification for P is published within 8 seconds

    Examples:
      | cause                                                                         | result      |
      | the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations | STOPPED     |
      | the Identity Provider answers 503 to the revocation of credential "a" of P    | INTERRUPTED |

  @AC_OFFB-12_AC4 @E108 @docker @slow @OFFB-12
  Scenario: Kafka down: the off-boarding completes and the message follows
    Given P is an ACTIVE consumer whose checks pass
    And Kafka is stopped
    When I off-board P
    Then result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And notification is "QUEUED"
    When I wait 5 seconds
    And Kafka is started again
    Then at least one EmailNotification for P is published within 60 seconds
    And every copy of the message of P has the same eventId and names the id of the last attempt
    And within 30 seconds the attempt reads with notification "SENT"

  @AC_OFFB-12_AC5 @OFFB-12
  Scenario: an interrupted attempt and its repeat send one message, from the repeat
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to setting P to OFFBOARDED
    When I off-board P
    Then result is "INTERRUPTED"
    Given the Identity Provider accepts setting P to OFFBOARDED again
    When I off-board P
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published
    And every message of P names the id of the last attempt

  @AC_OFFB-12_AC6 @Q107 @E108 @docker @slow @OFFB-12
  Scenario: the service restarts before the relay published
    Given P is an ACTIVE consumer whose checks pass
    And Kafka is stopped
    When I off-board P
    Then result is "COMPLETED"
    When the main backend is restarted
    And Kafka is started again
    Then at least one EmailNotification for P is published within 60 seconds
    And every message of P names the id of the last attempt

  @AC_OFFB-12_AC7 @OFFB-12
  Scenario: a refused repeat writes no new message
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then exactly one EmailNotification for P is published
    When I off-board P again
    Then the answer is 409 with problem type "invalidState"
    And still exactly one EmailNotification for P exists after 6 seconds

  @AC_OFFB-12_AC10 @E117 @E121 @E120 @OFFB-12
  Scenario: the date is written in the time zone of the governance authority
    Given the test clock is set to "2026-12-04T23:30:00Z"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then exactly one EmailNotification for P is published
    And the message of P says "On 5 December 2026"
    And the message of P does not say "4 December 2026"

  @AC_OFFB-12_AC12 @D138 @D151 @OWA-API10 @negative @OFFB-12
  Scenario: line breaks in the organisation name reach neither subject nor body
    Given P is an ACTIVE consumer whose checks pass
    And P has the organisation "ACME Corp\r\nBcc: x@evil.example"
    When I off-board P
    Then exactly one EmailNotification for P is published
    And no line break of the organisation reaches the subject or the message and there is no extra header
