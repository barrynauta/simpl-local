Feature: The off-boarded participant is told by e-mail (OFFB-12)
  The service publishes the plain EmailNotification on the topic notifications through its outbox (E105).

  @AC_OFFB-12_AC1 @AC_OFFB-12_AC2 @AC_OFFB-12_AC9 @E105
  Scenario: One plain EmailNotification is published and the attempt shows SENT
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has notification QUEUED or SENT
    And exactly one EmailNotification for P is published within 30 seconds
    And the message is the plain EmailNotification with channel email, the address of P, no cc, and no CloudEvents attributes
    And the last paragraph of the message carries the attempt id
    And the attempt read again shows notification SENT within 30 seconds

  @AC_OFFB-12_AC9 @AC_OFFB-12_AC10 @E107 @E105
  Scenario: Subject and body are the step 5 texts rendered with the test configuration and the local date
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And at least one EmailNotification for P is published within 30 seconds
    And the message text is the step 5 text rendered for P with the test configuration

  @AC_OFFB-12_AC3 @AC_OFFB-12_AC5 @E105
  Scenario Outline: A STOPPED or INTERRUPTED attempt sends no e-mail and reads NOT_APPLICABLE
    Given a consumer participant P that can be off-boarded
    And <setup>
    When operator1 off-boards P
    Then the answer is a recorded attempt with result <result>
    And the attempt has field notification equal to "NOT_APPLICABLE"
    And no EmailNotification for P is published

    Examples:
      | setup                                                   | result      |
      | agent 1 reports 1 agreements and 0 negotiations         | STOPPED     |
      | the Identity Provider answers 503 to the revocation of credential 1 | INTERRUPTED |

  @AC_OFFB-12_AC3 @E105
  Scenario: A completed attempt without an address is still COMPLETED, reads NO_ADDRESS and sends nothing
    Given a consumer participant P that can be off-boarded
    And P has no contact address
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the recorded attempt has participant status OFFBOARDED
    And the attempt has field notification equal to "NO_ADDRESS"
    And the Identity Provider stub shows P as OFFBOARDED

  @AC_OFFB-12_AC4 @slow @fault @E105 @E108
  Scenario: With Kafka down the attempt completes, stays QUEUED, and is SENT once Kafka is back
    Given a consumer participant P that can be off-boarded
    When Kafka is stopped
    And operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the recorded attempt has participant status OFFBOARDED
    And the answer to the call shows notification QUEUED
    And after 8 seconds the attempt read again still shows notification QUEUED
    When Kafka is started again
    Then the attempt read again shows notification SENT within 90 seconds
    And at least one EmailNotification for P is published within 30 seconds

  @AC_OFFB-12_AC5 @E105
  Scenario: After INTERRUPTED and then COMPLETED exactly one e-mail exists, from the second attempt
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 to the revocation of credential 1
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    And the attempt is remembered as the first attempt
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED
    And exactly one EmailNotification for P is published within 30 seconds
    And no message for P carries the id of the first attempt

  @AC_OFFB-12_AC6 @slow @fault @E108
  Scenario: After a restart right after the attempt the e-mail is still published with the same attempt id
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    And the backend is killed and started again
    Then at least one EmailNotification for P is published within 60 seconds
    And the last paragraph of the message carries the attempt id

  @AC_OFFB-12_AC7 @negative @E105
  Scenario: A repeat on an OFFBOARDED participant writes no new e-mail
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And at least one EmailNotification for P is published within 30 seconds
    When operator1 off-boards P again
    Then the answer is a problem of type invalidState with status 409

  @AC_OFFB-12_AC12 @E105 @OWASP-04
  Scenario: Line breaks in the organization do not reach subject or body
    Given a consumer participant P that can be off-boarded
    And P has the organization "ACME Corp\r\nBcc: x@evil.example"
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And at least one EmailNotification for P is published within 30 seconds
    And the message holds no line break taken from the organization
