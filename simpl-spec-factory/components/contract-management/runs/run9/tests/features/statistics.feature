Feature: Usage contract statistics (SIMPL-34633)

  @AC_SIMPL-34633_AC1 @D24 @D55
  Scenario: The five establishment statuses are counted
    Given I have the current usage contract statistics
    And a Provider-side usage contract "initiated"
    And a Provider-side usage contract "created"
    And a Provider-side usage contract "terminated before agreement"
    And a Consumer-side usage contract "active"
    When monitoring calls "statistics"
    Then the response status is 200
    And the statistics list the five statuses in order
    And the statistics grew by at least "INITIATED=1,CREATED=1,TERMINATED=1,FINALIZED=1"

  @AC_SIMPL-34633_AC2 @D24 @D26 @negative
  Scenario Outline: A missing or invalid key
    When <caller> calls "statistics"
    Then the response is the problem 401

    Examples:
      | caller    |
      | no key    |
      | wrong key |
      | writer    |

  @AC_SIMPL-34633_AC3 @D24 @D50 @negative
  Scenario Outline: A valid key without the statistics scope
    When <caller> calls "statistics"
    Then the response is the problem 403

    Examples:
      | caller     |
      | plain      |
      | connector  |
      | ui-backend |

  @AC_SIMPL-34633_AC4 @D24 @D27 @store-down @negative
  Scenario: The store is down
    Given the Contract Manager without its store
    When monitoring calls "statistics"
    Then the response is the problem 500
