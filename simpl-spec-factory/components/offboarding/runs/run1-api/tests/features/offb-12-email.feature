Feature: OFFB-12 Offboarded participant is told by e-mail
  The published message on the Kafka topic notifications is the boundary of the component (E105); the Notification
  Service does not run. The e-mail texts are rendered with the configuration values of E107. The plain message has
  no CloudEvents envelope, a recorded deviation from API-65 (AD-13), so API-65 to API-75 are not checked.

  Background:
    Given I am "operator1"

  @AC_OFFB-12_AC1 @E105
  Scenario: A COMPLETED attempt publishes exactly one EmailNotification carrying the attempt id
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has applicantEmail "legal-{RID}@acme.example"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And exactly 1 EmailNotification for P is published within 30 seconds
    And every EmailNotification for P carries the id of the attempt in the answer

  @AC_OFFB-12_AC2 @E105 @E107
  Scenario: notification moves from QUEUED to SENT once the message is handed to Kafka
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the notification state in the answer is QUEUED or SENT
    And reading the last attempt of P within 30 seconds shows notification SENT

  @AC_OFFB-12_AC3 @E105
  Scenario Outline: STOPPED or INTERRUPTED attempts: NOT_APPLICABLE and no e-mail
    Given participant P is an ACTIVE consumer whose checks pass
    And <setup>
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is <result>
    And the answer member "notification" is "NOT_APPLICABLE"
    And no EmailNotification for P is published

    Examples:
      | result      | setup                                                                          |
      | STOPPED     | the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations |
      | INTERRUPTED | the Identity Provider answers "503" to every revocation of P                   |

  @AC_OFFB-12_AC3 @E105
  Scenario: A COMPLETED attempt without applicantEmail: NO_ADDRESS, no e-mail, still OFFBOARDED
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has no applicantEmail
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And participant.status is OFFBOARDED
    And the answer member "notification" is "NO_ADDRESS"
    And no EmailNotification for P is published
    When I invoke getOffboarding for the last attempt of P
    Then the attempt result is COMPLETED
    And the answer member "notification" is "NO_ADDRESS"

  @AC_OFFB-12_AC4 @E105 @E108 @E107 @slow @fault @ARCH-35
  Scenario: Kafka is unavailable: COMPLETED with QUEUED; once Kafka is back the message goes out and SENT follows within 30 s
    Given participant P is an ACTIVE consumer whose checks pass
    And Kafka is stopped
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    And participant.status is OFFBOARDED
    And the answer member "notification" is "QUEUED"
    When I wait 6 seconds
    And I invoke getOffboarding for the last attempt of P
    Then the answer member "notification" is "QUEUED"
    When Kafka is started again
    Then reading the last attempt of P within 30 seconds shows notification SENT
    And at least one EmailNotification for P is published within 30 seconds
    And every EmailNotification for P carries the id of the attempt in the answer

  @AC_OFFB-12_AC5 @E105 @D103
  Scenario: An INTERRUPTED attempt and a COMPLETED repeat: exactly one e-mail, from the repeat
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "503" to every revocation of P
    And an attempt for P has ended with result INTERRUPTED as "A1"
    And the credentials of P revoked by the last attempt are now REVOKED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    When I remember the last attempt as "A2"
    Then exactly 1 EmailNotification for P is published within 30 seconds
    And every EmailNotification for P carries the id of attempt "A2"

  @AC_OFFB-12_AC6 @E105 @E108 @Q107 @NFR-07 @fault
  Scenario: A restart of the service before the relay ran: the e-mail is still published, every copy with the same id
    Given participant P is an ACTIVE consumer whose checks pass
    And Kafka is stopped
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the answer member "notification" is "QUEUED"
    When I remember the last attempt as "A"
    And the backend container is killed
    And Kafka is started again
    And the backend container is started again and ready
    Then at least one EmailNotification for P is published within 60 seconds
    And every EmailNotification for P carries the id of attempt "A"

  @AC_OFFB-12_AC8 @wip
  Scenario: The AsyncAPI file is a valid AsyncAPI 3.0 document with only the channel notifications
    # A check of the artefact in the build gate, not of behaviour (the criterion says so).
    Then this criterion is not checked yet: it cannot be reached black box

  @AC_OFFB-12_AC9 @AC_OFFB-12_AC10 @E105 @E107
  Scenario: The message is the plain EmailNotification with the rendered subject and body
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has organization "ACME Corp {RID}"
    And participant P has applicantEmail "legal-{RID}@acme.example"
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I remember the last attempt as "A"
    Then exactly 1 EmailNotification for P is published within 30 seconds
    And the EmailNotification for P is the plain published message for attempt "A"

  @AC_OFFB-12_AC11 @wip
  Scenario: The service refuses to start without the data space name, authority name or contact address
    # Needs a start of the component with a changed configuration; E108 offers no control for it.
    Then this criterion is not checked yet: it cannot be reached black box

  @AC_OFFB-12_AC12 @E105 @OWASP-04
  Scenario: An organization with CR LF: no line break taken from it in the subject or the body
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has organization "ACME Corp {RID}\r\nBcc: x@evil.example"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And exactly 1 EmailNotification for P is published within 30 seconds
    And the EmailNotification for P holds no line break from the organization and the organization cut to 255 characters

  @AC_OFFB-12_AC12 @E105 @OWASP-04
  Scenario: An organization longer than 255 characters is cut to 255 characters
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has an organization of 300 characters
    When I invoke offboardParticipant for P
    Then I receive status 201
    And exactly 1 EmailNotification for P is published within 30 seconds
    And the EmailNotification for P holds no line break from the organization and the organization cut to 255 characters
