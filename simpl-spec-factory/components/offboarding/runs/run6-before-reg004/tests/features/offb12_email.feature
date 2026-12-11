Feature: OFFB-12 An offboarded participant is told by e-mail

  Background:
    Given I am "operator1"

  @AC_OFFB-12_AC1 @OFFB-12
  Scenario: exactly one EmailNotification for the address, with the id of the attempt
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    When I off-board P
    And I note the answer as "attempt"
    Then exactly one EmailNotification for P is published within 30 seconds
    And every EmailNotification for P carries the id of the attempt "attempt"

  @AC_OFFB-12_AC2 @OFFB-12
  Scenario: the attempt reads SENT once the message is handed to the topic
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    When I off-board P
    And I note the answer as "attempt"
    Then notification is "QUEUED" or "SENT"
    And the attempt "attempt" of P shows notification "SENT" within 30 seconds

  @AC_OFFB-12_AC3 @OFFB-12 @negative
  Scenario: a stopped attempt writes no message and the notification is NOT_APPLICABLE
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then notification is "NOT_APPLICABLE"
    And no EmailNotification for P is published within 15 seconds

  @AC_OFFB-12_AC3 @OFFB-12 @negative
  Scenario: an interrupted attempt writes no message
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to every revocation of P
    When I off-board P
    Then notification is "NOT_APPLICABLE"
    And no EmailNotification for P is published within 15 seconds

  @AC_OFFB-12_AC3 @OFFB-12 @negative
  Scenario: a completed attempt for a participant without an address: NO_ADDRESS, still COMPLETED
    Given P is an ACTIVE consumer whose checks pass
    And P has no applicantEmail
    When I off-board P
    Then result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And notification is "NO_ADDRESS"
    And no EmailNotification for P is published within 15 seconds

  @AC_OFFB-12_AC4 @OFFB-12 @negative @docker @slow
  Scenario: with Kafka down the attempt completes, the notification stays QUEUED and is sent when Kafka is back
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    And Kafka is stopped
    When I off-board P
    And I note the answer as "attempt"
    Then result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And notification is "QUEUED"
    When Kafka is started again
    Then the attempt "attempt" of P shows notification "SENT" within 30 seconds
    And exactly one EmailNotification for P is published within 30 seconds

  @AC_OFFB-12_AC5 @OFFB-12
  Scenario: an interrupted attempt and a completed repeat give exactly one message, from the repeat
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    And the Identity Provider answers 503 to every revocation of P
    When I off-board P
    Then result is "INTERRUPTED"
    Given the Identity Provider now accepts every revocation of P
    When I off-board P again
    And I note the answer as "A2"
    Then result is "COMPLETED"
    And exactly one EmailNotification for P is published within 30 seconds
    And every EmailNotification for P carries the id of the attempt "A2"

  @AC_OFFB-12_AC6 @OFFB-12 @D125 @E122 @docker @slow
  Scenario: after a restart the message is published and every copy carries the same attempt id
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    And Kafka is stopped
    When I off-board P
    And I note the answer as "attempt"
    And the lock-test backend is killed
    And Kafka is started again
    And the lock-test backend is started again and answers
    Then an EmailNotification for P is published within 90 seconds
    And every EmailNotification for P carries the id of the attempt "attempt"

  @AC_OFFB-12_AC7 @OFFB-12 @negative
  Scenario: a repeat that is refused with 409 writes no new message
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    When I off-board P
    Then exactly one EmailNotification for P is published within 30 seconds
    Given P is set to OFFBOARDED in the Identity Provider by someone else
    When I off-board P again
    Then the answer is 409 with problem type "invalidState"
    And exactly one EmailNotification for P is published within 15 seconds

  @AC_OFFB-12_AC9 @OFFB-12 @D156
  Scenario: the message is the plain EmailNotification with the rendered subject and body
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    And P has the organization "ACME Corp"
    When I off-board P
    And I note the answer as "attempt"
    Then exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification is the plain message with channel "email", the address of P and no cc
    And the EmailNotification carries the texts of the e-mail rendered for P and the attempt

  @AC_OFFB-12_AC10 @OFFB-12 @E117 @E120
  Scenario: the date in the body is in the time zone of the governance authority
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    And P has the organization "ACME Corp"
    And the test clock is set to "2026-12-04T23:30:00Z"
    When I off-board P
    Then exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification carries the texts of the e-mail rendered for P and the attempt

  @AC_OFFB-12_AC12 @OFFB-12 @negative @OWASP-04 @D138
  Scenario: line breaks in the organization do not reach the subject or the message
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    And P has the organization "ACME Corp\r\nBcc: x@evil.example"
    When I off-board P
    Then exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification has no line break taken from the organization of P
