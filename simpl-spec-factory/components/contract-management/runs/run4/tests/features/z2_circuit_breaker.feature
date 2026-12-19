Feature: The circuit breaker protects the counter-party
  Decision D32 and D33: after half of the last 10 calls fail, the breaker opens and the next calls fail fast
  without reaching the counter-party. It closes again after the wait time of the test profile (30 s).

  @D32 @D33 @serial @slow @breaker @negative
  Scenario: Ten failing calls open the breaker and the eleventh does not reach the counter-party
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    And the "counterparty" stub answers in mode "FAIL_500"
    When "writer" performs the action "SUSPEND" with the reason "Breaker test" on "A" 10 times
    Then every one of those calls answered 500
    When I note the number of calls to the "counterparty" stub
    And "writer" performs the action "SUSPEND" with the reason "Breaker test" on "A"
    Then the response is a problem with status 500 and type "internalServerError"
    And the response took less than 3 seconds
    And the "counterparty" stub received no further calls
    And the usage contract "A" is unchanged in the state "ACTIVE/NONE"

  @D32 @D33 @serial @slow @breaker
  Scenario: The breaker closes again after the wait time
    Given a "PROVIDER" usage contract "A" in the state "ACTIVE/NONE"
    And the "counterparty" stub answers in mode "FAIL_500"
    When "writer" performs the action "SUSPEND" with the reason "Breaker test" on "A" 10 times
    And the "counterparty" stub is set back to mode "OK"
    And I wait 33 seconds
    And "writer" performs the action "SUSPEND" with the reason "Breaker test" on "A"
    Then the response status is 200
    And the usage contract "A" reads "lifecycleStatus" as "SUSPENDED"
