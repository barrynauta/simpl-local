Feature: Offers without a decision are terminated after the timeout

  @AC_SIMPL-35692_AC1 @AC_SIMPL-35692_AC4 @D15 @D13 @E5 @slow
  Scenario: A pending offer older than the timeout is terminated and shown as Terminated
    Given a Consumer usage contract that is "offered"
    Then within 40 seconds the Contract UI backend shows the offer with status "TERMINATED"
    And the connector is told the offer is signed "false"
    And the offer list of the Contract UI backend shows the negotiation with status "TERMINATED"
    And the usage contract shows
      | lifecycleStatus     | TERMINATED |
      | establishmentStatus | TERMINATED |
      | processStatus       | NONE       |
      | offerStatus         | REJECTED   |

  @AC_SIMPL-35692_AC2 @D15 @E5
  Scenario: A recent offer is not terminated by a scheduler run
    Given a Consumer usage contract that is "offered"
    When 8 seconds pass
    Then the Contract UI backend shows the offer with status "CREATED"
    And the connector gets no signed decision "false"

  @AC_SIMPL-35692_AC3 @D15 @E5 @slow
  Scenario: An accepted offer older than the timeout is not changed
    Given a Consumer usage contract that is "finalizing"
    When 27 seconds pass
    Then the Contract UI backend shows the offer with status "ACCEPTED"
    And the connector gets no signed decision "false"

  @D15 @D3 @D33 @E5 @slow @serial
  Scenario: A failed rejection keeps the offer pending and a later run tries again
    Given a Consumer usage contract that is "offered"
    And the neighbour "connector" is in mode "UNAVAILABLE"
    When 27 seconds pass
    Then the Contract UI backend shows the offer with status "CREATED"
    When the neighbour "connector" works again
    Then within 20 seconds the Contract UI backend shows the offer with status "TERMINATED"
