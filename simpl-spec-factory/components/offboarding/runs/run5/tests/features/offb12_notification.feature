@OFFB-12
Feature: OFFB-12 The participant is told by e-mail that it has been offboarded

  Background:
    Given I am "operator1"

  @AC_OFFB-12_AC1 @AC_OFFB-12_AC9 @E105 @D140 @MSV-04
  Scenario: one plain EmailNotification is published for a COMPLETED attempt
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal-{RID}@acme.example"
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification for P carries the id of the attempt
    And the EmailNotification for P is addressed to its applicantEmail without cc
    And the EmailNotification for P is the plain published message without a CloudEvents envelope
    And the EmailNotification for P has the rendered offb.email subject and body with the reference line last
    And the EmailNotification for P carries the Kafka header "eventId" as a UUID

  @AC_OFFB-12_AC2
  Scenario: once the message is on the topic the attempt reads notification SENT
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And notification is one of "QUEUED, SENT"
    And exactly one EmailNotification for P is published within 30 seconds
    When I wait 2 seconds
    And I read the last attempt of P
    Then the answer is 200
    And notification is "SENT"

  @AC_OFFB-12_AC3
  Scenario: a COMPLETED attempt without applicantEmail is NO_ADDRESS and writes no e-mail
    Given P is an ACTIVE consumer whose checks pass
    And P has no applicantEmail
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And notification is "NO_ADDRESS"
    And participant.status is "OFFBOARDED"
    And no EmailNotification for P is published within 8 seconds

  @AC_OFFB-12_AC3
  Scenario Outline: STOPPED and INTERRUPTED attempts write no e-mail
    Given P is an ACTIVE consumer whose checks pass
    And <setup>
    When I off-board P
    Then the answer is 201
    And result is "<result>"
    And notification is "NOT_APPLICABLE"
    And no EmailNotification for P is published within 8 seconds

    Examples:
      | setup                                                                    | result      |
      | the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations | STOPPED     |
      | the Identity Provider answers 503 to every revocation of P               | INTERRUPTED |

  @AC_OFFB-12_AC4 @E108 @slow
  Scenario: Kafka is down: the attempt completes, notification stays QUEUED, and is SENT within 30 seconds after Kafka is back
    Given P is an ACTIVE consumer whose checks pass
    When Kafka is stopped
    And I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And participant.status is "OFFBOARDED"
    And notification is "QUEUED"
    When I wait 5 seconds
    And I read the last attempt of P
    Then notification is "QUEUED"
    When Kafka is started again
    Then the last attempt of P reads notification "SENT" within 30 seconds
    And at least one EmailNotification for P is published within 10 seconds, every copy with the same attempt id

  @AC_OFFB-12_AC5
  Scenario: an INTERRUPTED attempt followed by a COMPLETED repeat gives one e-mail, from the repeat
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to PUT status OFFBOARDED for P
    And P has an earlier attempt that ended INTERRUPTED
    Given the Identity Provider now accepts PUT status OFFBOARDED for P
    When I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification for P carries the id of the attempt

  @AC_OFFB-12_AC6 @Q107 @slow
  Scenario: a restart before the relay published still gives the e-mail, every copy with the same attempt id
    Given P is an ACTIVE consumer whose checks pass
    When Kafka is stopped
    And I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    When the backend is killed
    And Kafka is started again
    And the backend is started again and answers
    Then at least one EmailNotification for P is published within 60 seconds, every copy with the same attempt id
    And the EmailNotification for P carries the id of the attempt

  @AC_OFFB-12_AC10 @E121 @E117
  Scenario: the notice is rendered with the stack values and the local date of the governance authority
    Given P is an ACTIVE consumer whose checks pass
    And P has the organization "ACME Corp"
    When the test clock is set to 2026-12-04T23:30:00Z
    And I off-board P
    Then the answer is 201
    And exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification for P has the rendered offb.email subject and body with the reference line last
    And the EmailNotification for P names the date "5 December 2026" and not "4 December 2026"

  @AC_OFFB-12_AC12 @D138 @D151 @negative
  Scenario: line breaks in the organization do not reach the subject or the message
    Given P is an ACTIVE consumer whose checks pass
    And P has the organization "ACME Corp\r\nBcc: x@evil.example"
    When I off-board P
    Then the answer is 201
    And exactly one EmailNotification for P is published within 30 seconds
    And the subject and message of the EmailNotification for P hold no carriage return or line feed from the organization
