Feature: OFFB-12 The offboarded participant is told by e-mail

  Background:
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass

  @AC_OFFB-12_AC1 @AC_OFFB-12_AC2 @AC_OFFB-12_AC9 @E105 @D140
  Scenario: one plain EmailNotification is published and the attempt shows SENT
    When I off-board P
    Then result is "COMPLETED"
    And notification is QUEUED or SENT
    And exactly one EmailNotification for P is published
    And the message is the plain EmailNotification to the applicantEmail of P
    And the message carries the id of the attempt
    And subject and message are the e-mail texts rendered for P and the attempt
    And reading the attempt shows notification SENT within 20 seconds

  @AC_OFFB-12_AC10 @E121 @E117
  Scenario: the date is written in the time zone of the governance authority
    Given P has the organization "ACME Corp"
    And the test clock is set to "2026-12-04T23:30:00Z"
    When I off-board P
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published
    And subject and message are the e-mail texts rendered for P and the attempt
    And the message names the date "5 December 2026"

  @D127 @D139 @D140 @NFR-08
  Scenario: the message carries the event id, correlation id and trace context as Kafka headers
    When I off-board P
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published
    And the message has the Kafka headers eventId, correlationId and traceparent

  @AC_OFFB-12_AC3
  Scenario: without an applicantEmail the participant is offboarded and no e-mail is written
    Given P has no applicantEmail
    When I off-board P
    Then result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And notification is "NO_ADDRESS"
    And no EmailNotification for P is published within 8 seconds

  @AC_OFFB-12_AC3
  Scenario: a stopped attempt sends nothing
    Given the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    And notification is "NOT_APPLICABLE"
    And no EmailNotification for P is published within 8 seconds

  @AC_OFFB-12_AC4 @docker @slow
  Scenario: Kafka is down: the off-boarding completes and the e-mail follows
    Given Kafka is stopped
    When I off-board P
    Then result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And notification is "QUEUED"
    When I wait 8 seconds
    And I read the attempt of the last off-boarding of P
    Then notification is "QUEUED"
    When Kafka is started again
    Then reading the attempt shows notification SENT within 30 seconds
    And at least one EmailNotification for P is published within 30 seconds

  @AC_OFFB-12_AC5
  Scenario: after an interrupted attempt and a completed repeat there is one e-mail, from the repeat
    Given the Identity Provider answers 503 to the revocation of credential "a" of P
    When I off-board P
    Then result is "INTERRUPTED"
    Given the Identity Provider now accepts every revocation of P
    When I off-board P again
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published
    And the message carries the id of the attempt

  @AC_OFFB-12_AC6 @Q107 @docker @slow
  Scenario: the service restarts before the message could be published: it is published afterwards
    Given the calls go to the lock-test backend
    And Kafka is stopped
    When I off-board P
    Then result is "COMPLETED"
    When the lock-test backend is killed
    And the backend is asked to stop with SIGTERM and exits within 20 seconds
    And Kafka is started again
    And the backend is started again and answers
    And the lock-test backend is started again and answers
    Then at least one EmailNotification for P is published within 90 seconds
    And every copy of the message carries the id of the attempt

  @AC_OFFB-12_AC7 @D148
  Scenario: a call on the offboarded participant sends no second e-mail
    When I off-board P
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published
    When I off-board P again
    Then the answer is 409 with problem type "invalidState"
    And exactly one EmailNotification for P is published

  @AC_OFFB-12_AC12 @D138 @D151 @OWASP-04 @negative
  Scenario: line breaks in the organization name add no header and no line
    Given P has the organization "ACME Corp\r\nBcc: x@evil.example"
    When I off-board P
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published
    And the subject holds no line break and the organization adds no line to the message
