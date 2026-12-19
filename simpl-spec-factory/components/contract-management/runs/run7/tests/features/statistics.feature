Feature: Usage contract statistics

  @AC_SIMPL-34633_AC1 @D24 @D55
  Scenario: The counts are grouped by the five establishment statuses
    Given a new negotiation
    When the statistics are read
    And the existence check runs
    Then the statistics total has grown by 1

  @AC_SIMPL-34633_AC1 @D24
  Scenario: A finalised usage contract is counted as FINALIZED
    When the statistics are read
    And a Provider usage contract that is "active"
    Then the statistics count for "FINALIZED" has grown

  @AC_SIMPL-34633_AC2 @D24 @D26 @negative
  Scenario Outline: A missing or invalid key gives 401
    When <actor> calls operation "statistics"
    Then the response is a problem 401 "unauthorized"

    Examples:
      | actor                        |
      | a caller without credentials |
      | a wrong key                  |
      | the writer                   |

  @AC_SIMPL-34633_AC3 @D24 @D50 @negative
  Scenario Outline: A valid key without the statistics scope gives 403
    When <actor> calls operation "statistics"
    Then the response is a problem 403 "forbidden"

    Examples:
      | actor              |
      | the connector      |
      | the plain key      |
      | the UI backend key |
