Feature: Unsigned offers are terminated after the offer timeout (SIMPL-35692)

  @AC_SIMPL-35692_AC1 @AC_SIMPL-35692_AC4 @D15 @D5 @slow @E5
  Scenario: A pending offer older than the timeout is terminated and stays visible
    Given a Consumer-side usage contract in establishment status CREATED
    Then within 40 seconds the offer is shown as TERMINATED
    And the connector received /signed/false for this negotiation
    And the offer list shows the offer with status TERMINATED
    And the usage contract has lifecycle status TERMINATED and process status NONE
    And the usage contract reads establishmentStatus TERMINATED
    And the usage contract reads offerStatus REJECTED

  @AC_SIMPL-35692_AC2 @D15 @slow
  Scenario: A recent offer is not terminated
    Given a Consumer-side usage contract in establishment status CREATED
    When 10 seconds pass
    Then the cm-writer reads the offer on the UI backend with status CREATED
    And the connector received no /signed call for this negotiation

  @AC_SIMPL-35692_AC3 @D15 @slow
  Scenario: An accepted offer is never timed out
    Given a Consumer-side usage contract in establishment status FINALIZED
    When 30 seconds pass
    Then the cm-writer reads the offer on the UI backend with status ACCEPTED
    And the usage contract keeps establishmentStatus FINALIZED
    And the connector received /signed/true for this negotiation

  @AC_SIMPL-35692_AC1 @D15 @D33 @slow @serial @negative @D3 @E5
  Scenario: A failed termination keeps the copy CREATED and the next run tries again
    Given a Consumer-side usage contract in establishment status CREATED
    And the connector stub is in mode FAIL_500
    When 30 seconds pass
    Then the cm-writer reads the offer on the UI backend with status CREATED
    And the usage contract keeps offerStatus CREATED
    When the connector stub recovers
    Then within 25 seconds the offer is shown as TERMINATED
