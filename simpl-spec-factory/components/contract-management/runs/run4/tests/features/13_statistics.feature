Feature: Usage contract statistics (GET /reporting/contractStatistics)
  SIMPL-34633 and decision D24: five establishment counts, API key with the scope 'statistics'.

  @AC_SIMPL-34633_AC1 @D24 @D55
  Scenario: The statistics list the five establishment statuses in a fixed order
    When "monitoring" reads the contract statistics
    Then the response status is 200
    And the response header "Content-Type" starts with "application/json"
    And the statistics list the five establishment statuses in order
    And the response field "generatedDate" is a UTC date-time

  @AC_SIMPL-34633_AC1 @D24
  Scenario: A new usage contract is counted by its establishment status
    Given I note the contract statistics
    And a Provider-side usage contract "A" in state "INITIATED"
    Then the statistic "INITIATED" changed by at least 1

  @AC_SIMPL-34633_AC1 @D24
  Scenario: A change of the establishment status moves the count
    Given a Provider-side usage contract "A" in state "CREATED"
    And I note the contract statistics
    When the connector sets the status of "A" to "TERMINATED"
    Then the statistic "CREATED" changed by at most -1
    And the statistic "TERMINATED" changed by at least 1

  @AC_SIMPL-34633_AC1 @D24
  Scenario: Both sides are counted and lifecycle statuses are not
    Given I note the contract statistics
    And a Consumer-side usage contract "C" in state "CREATED"
    And a Provider-side usage contract "P" in state "ACTIVE/NONE"
    Then the statistic "CREATED" changed by at least 1
    And the statistic "FINALIZED" changed by at least 1

  @AC_SIMPL-34633_AC2 @D24 @D26 @negative
  Scenario Outline: The statistics are refused without a valid API key
    When "<caller>" reads the contract statistics
    Then the response is a problem with status 401 and type "unauthorized"

    Examples:
      | caller        |
      | noAuth        |
      | wrongKey      |
      | writer        |
      | tamperedToken |

  @AC_SIMPL-34633_AC3 @D24 @D50 @negative
  Scenario Outline: A valid API key without the scope statistics is refused
    When "<caller>" reads the contract statistics
    Then the response is a problem with status 403 and type "forbidden"

    Examples:
      | caller    |
      | connector |
      | plain     |
      | uiBackend |
