Feature: Usage contract statistics (SIMPL-34633)

  @AC_SIMPL-34633_AC1 @D24 @D55
  Scenario: The five establishment statuses are always listed
    Then the statistics list the five establishment statuses with non-negative counts

  @AC_SIMPL-34633_AC1 @D24
  Scenario: A new usage contract is counted
    Then one new usage contract raises the total by one and counts as INITIATED

  @AC_SIMPL-34633_AC2 @D24 @D26 @negative
  Scenario Outline: A missing or invalid key gives 401
    When <caller> calls the operation statistics
    Then the answer is a 401 problem

    Examples:
      | caller    |
      | nobody    |
      | wrong-key |
      | cm-writer |

  @AC_SIMPL-34633_AC3 @D24 @D50 @E3 @negative
  Scenario Outline: A key without the statistics scope gives 403
    When <caller> calls the operation statistics
    Then the answer is a 403 problem

    Examples:
      | caller         |
      | plain-key      |
      | connector-key  |
      | ui-backend-key |

  @AC_SIMPL-34633_AC4 @D24 @D27 @store-down @negative
  Scenario: A store failure gives 500
    When the operation statistics is called on the Contract Manager without its store
    Then the answer is a 500 problem
