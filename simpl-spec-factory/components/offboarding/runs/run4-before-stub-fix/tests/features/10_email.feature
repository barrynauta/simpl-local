Feature: E-mail notice after the off-boarding (OFFB-12)
  The notice goes through the outbox to the Kafka topic notifications. It is a plain EmailNotification (decision 6, deviation from API-65).

  @AC_OFFB-12_AC1 @AC_OFFB-12_AC2 @AC_OFFB-12_AC9 @D140
  Scenario: A completed attempt publishes exactly one plain EmailNotification and the attempt shows SENT
    Given a consumer P that passes its check
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result COMPLETED
    And exactly one e-mail notice for the attempt is published within 30 seconds
    And the notice is addressed to P's applicant e-mail with the channel email and no cc
    And the notice subject and body are the rendered texts of the e-mail screen
    And the notice carries the header eventId as a UUID
    And the attempt notification becomes SENT within 30 seconds

  @AC_OFFB-12_AC3
  Scenario: A STOPPED attempt sends no notice
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P reports 1 agreements and 0 negotiations
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt member "notification" is "NOT_APPLICABLE"
    And no e-mail notice for P is published within 8 seconds

  @AC_OFFB-12_AC3
  Scenario: An INTERRUPTED attempt sends no notice
    Given a consumer P that passes its check
    And P holds the credentials "VALID"
    And the Identity Provider answers 503 to every revocation of P
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result INTERRUPTED
    And the attempt member "notification" is "NOT_APPLICABLE"
    And no e-mail notice for P is published within 8 seconds

  @AC_OFFB-12_AC3
  Scenario: A completed attempt without applicant e-mail shows NO_ADDRESS and stays COMPLETED
    Given a consumer P that passes its check
    And P has no applicant e-mail
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt member "notification" is "NO_ADDRESS"
    And the participant P has status OFFBOARDED in the Identity Provider
    And no e-mail notice for P is published within 8 seconds

  @AC_OFFB-12_AC4 @slow @fault
  Scenario: Kafka is down, the attempt completes, the notice stays QUEUED and is published when Kafka is back
    Given a consumer P that passes its check
    When the Kafka container is stopped
    And I off-board P
    Then the attempt has result COMPLETED
    And the attempt participant is P with status OFFBOARDED
    And the attempt member "notification" is "QUEUED"
    When the Kafka container is started again
    And I listen for e-mail notices from the start of the topic
    Then at least one e-mail notice for the attempt is published within 60 seconds
    And all copies of the notice carry the same attempt id
    And the attempt notification becomes SENT within 30 seconds

  @AC_OFFB-12_AC5
  Scenario: An INTERRUPTED attempt and a repeat that completes give exactly one notice, from the second attempt
    Given a consumer P that passes its check
    And P holds the credentials "VALID"
    And the Identity Provider answers 503 to every revocation of P
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result INTERRUPTED
    When the revocation faults of the Identity Provider for P are removed
    And I off-board P again
    Then the attempt has result COMPLETED
    And exactly one e-mail notice for the attempt is published within 30 seconds
    And exactly one e-mail notice for P is published within 10 seconds

  @AC_OFFB-12_AC6 @slow @fault @crash
  Scenario: The backend restarts before the relay published, the notice is published later with the same attempt id
    Given a consumer P that passes its check
    When the Kafka container is stopped
    And I off-board P
    Then the attempt has result COMPLETED
    When the backend is killed
    And the Kafka container is started again
    And the backend has come back
    And I listen for e-mail notices from the start of the topic
    Then at least one e-mail notice for the attempt is published within 90 seconds
    And all copies of the notice carry the same attempt id

  @AC_OFFB-12_AC7
  Scenario: A repeated call on an OFFBOARDED participant writes no new notice
    Given a consumer P that passes its check
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result COMPLETED
    And exactly one e-mail notice for the attempt is published within 30 seconds
    When I off-board P again
    Then the response is a problem 409 of type "invalidState"
    And exactly one e-mail notice for P is published within 10 seconds

  @AC_OFFB-12_AC10 @E117 @E120 @E121 @slow
  Scenario: The date in the notice is the date in Brussels, not the date in UTC
    Given a consumer P that passes its check
    And P has the organization "ACME Corp"
    And the test clock is set to "2026-12-04T23:30:00Z"
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result COMPLETED
    And the attempt finished on 4 December UTC and the local date in Brussels is 5 December
    And exactly one e-mail notice for the attempt is published within 30 seconds
    And the notice names the date "5 December 2026"
    And the notice subject and body are the rendered texts of the e-mail screen

  @AC_OFFB-12_AC12 @D138 @OWASP-04 @negative
  Scenario: Line breaks in the organization never reach the subject or headers of the notice
    Given a consumer P that passes its check
    And P has the organization "ACME Corp\r\nBcc: x@evil.example"
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result COMPLETED
    And exactly one e-mail notice for the attempt is published within 30 seconds
    And the notice subject and message hold no carriage return or line feed from the organization

  @AC_OFFB-12_AC12 @D138 @OWASP-04 @Q103
  Scenario: An organization longer than 255 characters is cut to 255 characters
    Given a consumer P that passes its check
    And P has an organization of 300 characters
    And I listen for e-mail notices
    When I off-board P
    Then the attempt has result COMPLETED
    And exactly one e-mail notice for the attempt is published within 30 seconds
    And the notice shows the organization cut to 255 characters
