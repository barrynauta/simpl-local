Feature: Email notification after a failed Provider-side validation
  SIMPL-21966 and decision D20: only a Provider-side result REJECTED publishes an EmailNotification to the
  Kafka topic as a CloudEvent; the recipient comes from the participant directory.

  @AC_SIMPL-21966_AC1 @AC_SIMPL-21966_AC2 @AC_SIMPL-21966_AC4 @D20 @API-65 @API-66 @API-67 @API-68 @API-69 @API-70 @API-71 @API-72 @API-73
  Scenario: A rejected validation publishes an email notification to the Consumer
    Given a Provider-side usage contract "A" in state "CREATED"
    And the participant directory knows the email "consumer-{run}@example.test" for the consumer of "A"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "INVALID" for the credential "v1"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "REJECTED"
    And an email notification for "A" is published to "consumer-{run}@example.test" with the reason "INVALID_CONSUMER_SIGNATURE"
    And the participant directory was asked for the consumer of "A"

  @AC_SIMPL-21966_AC1 @D20
  Scenario Outline: Every rejection reason is named in the message
    Given a Provider-side usage contract "A" in state "CREATED"
    And the participant directory knows the email "consumer-{run}@example.test" for the consumer of "A"
    And a signed usage contract offer "v1" for "A"
    And the credential "v1" is modified as "<spec>"
    When "connector" submits the credential "v1" for "A"
    Then an email notification for "A" is published to "consumer-{run}@example.test" with the reason "<reason>"

    Examples:
      | spec                               | reason                                |
      | subject.assetId=other-asset        | PAYLOAD_INTEGRITY_MISMATCH            |
      | validUntil=-600                    | CONTRACT_VALIDITY_ISSUE               |
      | issuer=did:web:issuer.unknown.test | CONSUMER_CREDENTIAL_TRUST_ISSUE       |
      | drop.subject.assetId               | SCHEMA_OR_CONTENT_VALIDATION_FAILURE  |

  @AC_SIMPL-21966_AC1 @D20 @D47
  Scenario: A rejection because of another active usage contract is notified as well
    Given a Provider-side usage contract "P1" in state "ACTIVE/NONE"
    And a second Provider-side contract "P2" sharing consumer and resource with "P1" in state "CREATED"
    And the participant directory knows the email "consumer-{run}@example.test" for the consumer of "P2"
    And a signed usage contract offer "v1" for "P2"
    When "connector" submits the credential "v1" for "P2"
    Then an email notification for "P2" is published to "consumer-{run}@example.test" with the reason "EXISTING_USAGE_CONTRACT"

  @AC_SIMPL-21966_AC3 @D20
  Scenario: A recipient that cannot be resolved publishes nothing and keeps the validation result
    Given a Provider-side usage contract "A" in state "CREATED"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "INVALID" for the credential "v1"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "REJECTED"
    And no email notification for "A" is published
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"

  @AC_SIMPL-21966_AC5 @D20 @wip
  Scenario: A broker that fails keeps the validation result
    # The test environment has one Kafka broker that the suite cannot stop (E4); the producer retry of 30 s
    # and the ERROR line are not observable from outside. Documented in COVERAGE.md.
    Given a Provider-side usage contract "A" in state "CREATED"

  @D20 @AC_SIMPL-21966_AC1
  Scenario Outline: No other validation outcome publishes an email notification
    Given a Provider-side usage contract "A" in state "CREATED"
    And the participant directory knows the email "consumer-{run}@example.test" for the consumer of "A"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "<signer>" for the credential "v1"
    When "connector" submits the credential "v1" for "A"
    Then the usage contract "A" soon reads "validation.result" as "<result>"
    And no email notification for "A" is published

    Examples:
      | signer        | result  |
      | INDETERMINATE | FAILED  |
      | VALID         | SUCCESS |

  @D20 @AC_SIMPL-21966_AC1 @negative
  Scenario: A duplicate submission publishes nothing more
    Given a Provider-side usage contract "A" in state "CREATED"
    And the participant directory knows the email "consumer-{run}@example.test" for the consumer of "A"
    And a signed usage contract offer "v1" for "A"
    And the Signer Service answers "INVALID" for the credential "v1"
    And a signed usage contract offer "v2" for "A"
    When "connector" submits the credential "v1" for "A"
    And the usage contract "A" soon reads "validation.result" as "REJECTED"
    And "connector" submits the credential "v2" for "A"
    Then the response is a problem with status 409 and type "conflict"
    And exactly 1 email notification for "A" is published

  @D20 @AC_SIMPL-21966_AC6 @wip
  Scenario: Delivery of the email is the Notification Service's work
    # AC6 is a design constraint checked by review (D1, D20); no behaviour of this component to test.
    Given a Provider-side usage contract "A" in state "CREATED"
