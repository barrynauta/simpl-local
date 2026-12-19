Feature: Offer timeout and establishment timeout
  SIMPL-35692 with decision D15, and decision D41(4): schedulers run every 5 seconds in the test profile; an offer
  times out after 20 seconds and an establishment that does not progress after 30 seconds.

  @AC_SIMPL-35692_AC2 @D15 @slow
  Scenario: A recent pending offer is not terminated
    Given a Consumer-side usage contract "A" in state "CREATED"
    When I wait 7 seconds
    Then the UI backend offer "A" reads "status" as "CREATED"
    And the usage contract "A" reads "offerStatus" as "CREATED"
    And the connector stub received no "false" decision for "A"

  @AC_SIMPL-35692_AC1 @AC_SIMPL-35692_AC4 @D15 @D13 @D14 @slow
  Scenario: An offer older than the timeout is terminated and the connector is told
    Given a Consumer-side usage contract "A" in state "CREATED"
    Then the UI backend offer "A" soon reads "status" as "TERMINATED" within 50 seconds
    And the connector stub received the "false" decision for "A"
    And the usage contract "A" reads "offerStatus" as "REJECTED"
    And the usage contract "A" reads "establishmentStatus" as "TERMINATED"
    And the usage contract "A" reads "lifecycleStatus" as "TERMINATED"
    And the usage contract "A" reads "processStatus" as "NONE"
    And the UI backend list shows "A" with the status "TERMINATED"
    And the available actions of "A" for "writer" exclude "ACCEPT_OFFER,REJECT_OFFER"

  @AC_SIMPL-35692_AC1 @D15 @D14 @negative @slow
  Scenario: A terminated offer can no longer be accepted
    Given a Consumer-side usage contract "A" in state "CREATED"
    And the UI backend offer "A" soon reads "status" as "TERMINATED" within 50 seconds
    When "writer" sets the offer "A" to "ACCEPTED" at the UI backend
    Then the response is a problem with status 409 and type "conflict"
    And the connector stub received no "true" decision for "A"

  @AC_SIMPL-35692_AC3 @D15 @slow
  Scenario: An accepted offer is not terminated by the scheduler
    Given a Consumer-side usage contract "A" in state "FINALIZING"
    When I wait 33 seconds
    Then the UI backend offer "A" reads "status" as "ACCEPTED"
    And the usage contract "A" reads "offerStatus" as "ACCEPTED"
    And the connector stub received no "false" decision for "A"

  @AC_SIMPL-35692_AC3 @D15 @D41 @slow
  Scenario: A finalised usage contract is not changed by either scheduler
    Given a Consumer-side usage contract "A" in state "ACTIVE/NONE"
    When I wait 33 seconds
    Then the UI backend offer "A" reads "status" as "ACCEPTED"
    And the usage contract "A" reads "lifecycleStatus" as "ACTIVE"
    And the usage contract "A" reads "establishmentStatus" as "FINALIZED"

  @D41 @D13 @D55 @slow
  Scenario: An establishment that does not progress is terminated by the Contract Manager
    Given a Provider-side usage contract "P0" in state "INITIATED"
    And a Provider-side usage contract "P1" in state "CREATED"
    And a Provider-side usage contract "P2" in state "SIGNED"
    And a Consumer-side usage contract "C" in state "FINALIZING"
    And a Provider-side usage contract "ACT" in state "ACTIVE/NONE"
    Then the usage contract "P0" soon reads "establishmentStatus" as "TERMINATED" within 55 seconds
    And the usage contract "P1" soon reads "establishmentStatus" as "TERMINATED" within 20 seconds
    And the usage contract "P2" soon reads "establishmentStatus" as "TERMINATED" within 20 seconds
    And the usage contract "C" soon reads "establishmentStatus" as "TERMINATED" within 20 seconds
    And the usage contract "P1" reads "lifecycleStatus" as "TERMINATED"
    And the connector stub received the notification "NEGOTIATION_TERMINATED" for "P1"
    And the notification payload field "rejectionReason" equals "ESTABLISHMENT_TIMEOUT"
    And the connector stub received the notification "NEGOTIATION_TERMINATED" for "C"
    And the notification payload field "rejectionReason" equals "ESTABLISHMENT_TIMEOUT"
    And the UI backend offer "C" reads "status" as "ACCEPTED"
    And the usage contract "ACT" reads "lifecycleStatus" as "ACTIVE"

  @D15 @D3 @D33 @breaker @serial @slow
  Scenario: When the Contract Manager reject fails, the offer copy stays CREATED and a later run terminates it
    Given a Consumer-side usage contract "A" in state "CREATED"
    And the connector stub is asked to answer in mode "FAIL_500" until the scenario ends
    When I wait 32 seconds
    Then the UI backend offer "A" reads "status" as "CREATED"
    And the usage contract "A" reads "offerStatus" as "CREATED"
    When the "connector" stub is set back to mode "OK"
    Then the UI backend offer "A" soon reads "status" as "TERMINATED" within 70 seconds
    And the connector stub received the "false" decision for "A"
