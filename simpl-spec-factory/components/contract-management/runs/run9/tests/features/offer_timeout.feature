Feature: Unsigned offers time out (SIMPL-35692)

  @AC_SIMPL-35692_AC1 @AC_SIMPL-35692_AC4 @D15 @D5 @D13 @E5 @slow
  Scenario: A pending offer older than the timeout is terminated
    Given a Consumer-side usage contract "created"
    When I wait until the offer timeout has passed
    Then the offer in the UI backend becomes "TERMINATED"
    And the connector received the signed decision "false"
    And the usage contract has lifecycleStatus "TERMINATED"
    And the usage contract has establishmentStatus "TERMINATED"
    And the usage contract has offerStatus "REJECTED"
    And the usage contract has processStatus "NONE"
    And the UI backend list shows this offer with status "TERMINATED"

  @AC_SIMPL-35692_AC2 @D15 @E5 @slow
  Scenario: A recent offer is not terminated
    Given a Consumer-side usage contract "created"
    When I wait 8 seconds
    Then the offer in the UI backend has status "CREATED"
    And the usage contract has lifecycleStatus "PENDING"
    And the connector received no signed decision

  @AC_SIMPL-35692_AC3 @D15 @slow
  Scenario: An accepted offer is never timed out
    Given a Consumer-side usage contract "active"
    When I wait until the offer timeout has passed
    Then the offer in the UI backend has status "ACCEPTED"
    And the usage contract has lifecycleStatus "ACTIVE"

  @AC_SIMPL-35692_AC1 @D15 @D33 @slow @serial @negative
  Scenario: A failed rejection keeps the offer and the next run retries
    Given a Consumer-side usage contract "created"
    And the connector stub answers in mode FAIL_500
    When I wait until the offer timeout has passed
    Then the offer in the UI backend has status "CREATED"
    When the connector stub works again
    Then the offer in the UI backend becomes "TERMINATED"
