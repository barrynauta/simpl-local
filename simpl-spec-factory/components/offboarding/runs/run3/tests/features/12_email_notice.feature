Feature: The off-boarded participant is told by e-mail (OFFB-12)

  @AC_OFFB-12_AC1 @AC_OFFB-12_AC9 @D103 @E105
  Scenario: A completed off-boarding publishes exactly one plain notice with the attempt id
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And exactly one e-mail notice for "P" is published within 60 seconds
    And the e-mail notice is plain, with the channel "email" and no cc
    And every e-mail notice for "P" carries the attempt id in its last paragraph

  @AC_OFFB-12_AC2
  Scenario: The attempt read again shows SENT once the notice is handed to the topic
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the attempt notification is "QUEUED" or "SENT"
    And exactly one e-mail notice for "P" is published within 60 seconds
    Then the attempt of "P" shows the notification "SENT" within 20 seconds

  @AC_OFFB-12_AC3 @negative
  Scenario: A STOPPED attempt writes no notice and shows NOT_APPLICABLE
    Given participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the attempt has result "STOPPED"
    And the attempt notification is "NOT_APPLICABLE"
    And no e-mail notice for "P" is published

  @AC_OFFB-12_AC3 @negative
  Scenario: An INTERRUPTED attempt writes no notice and shows NOT_APPLICABLE
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 to every revocation of "P"
    When I off-board "P"
    Then the attempt has result "INTERRUPTED"
    And the attempt notification is "NOT_APPLICABLE"
    And no e-mail notice for "P" is published

  @AC_OFFB-12_AC3 @negative
  Scenario: A participant without a contact address is still off-boarded and shows NO_ADDRESS
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has no contact address
    When I off-board "P"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt notification is "NO_ADDRESS"
    And no e-mail notice for "P" is published

  @AC_OFFB-12_AC4 @fault @slow @D125
  Scenario: With Kafka stopped the notice stays QUEUED and goes out when Kafka is back
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Kafka is stopped
    When I off-board "P"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"
    And the attempt notification is "QUEUED"
    When I wait 10 seconds
    And I read the attempt of "P"
    Then the attempt notification is "QUEUED"
    When Kafka is started again
    Then the attempt of "P" shows the notification "SENT" within 30 seconds
    And exactly one e-mail notice for "P" is published within 30 seconds

  @AC_OFFB-12_AC5 @slow
  Scenario: Repeated attempts give exactly one notice, from the completed attempt
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 to every revocation of "P"
    When I off-board "P"
    Then the attempt has result "INTERRUPTED"
    Given the Identity Provider no longer fails the credential calls of "P"
    When I off-board "P" again
    Then the attempt has result "COMPLETED"
    And exactly one e-mail notice for "P" is published within 60 seconds
    And every e-mail notice for "P" carries the attempt id in its last paragraph

  @AC_OFFB-12_AC6 @fault @slow @D125
  Scenario: A restart before the relay has published still gives the notice, with the same attempt id
    Given participant "P" is ACTIVE and ready to be off-boarded
    And Kafka is stopped
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    When the backend is restarted
    And Kafka is started again
    Then at least one e-mail notice for "P" is published within 90 seconds
    And every e-mail notice for "P" carries the attempt id in its last paragraph

  @AC_OFFB-12_AC7 @negative
  Scenario: A refused repeat writes no new notice
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And exactly one e-mail notice for "P" is published within 60 seconds
    When I off-board "P" again
    Then the answer is a problem 409 of type "invalidState"
    And no second e-mail notice for "P" is published

  @AC_OFFB-12_AC9 @AC_OFFB-12_AC10 @E107 @U6
  Scenario: The notice is rendered from the step 5 texts with the date in the time zone of the authority
    Given the service clock is set to "2026-12-04T23:30:00Z"
    And participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has the organization "ACME Corp"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And exactly one e-mail notice for "P" is published within 60 seconds
    And the e-mail notice for "P" is rendered from the texts with the date "5 December 2026"
    And the e-mail notice carries the Kafka header correlationId

  @AC_OFFB-12_AC12 @negative @OWASP-04
  Scenario: Line breaks in the organization do not reach the subject or the body
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has the organization "ACME Corp\r\nBcc: x@evil.example"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And exactly one e-mail notice for "P" is published within 60 seconds
    And the e-mail notice holds no carriage return or line feed from the organization of "P"

  @AC_OFFB-12_AC12 @negative @OWASP-04 @wip
  Scenario: A long organization appears cut to 255 characters
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the organization in the e-mail notice is cut to 255 characters
