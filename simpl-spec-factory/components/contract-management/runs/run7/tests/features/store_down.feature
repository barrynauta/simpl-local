Feature: The Contract Manager cannot reach its store

  @store-down @AC_SIMPL-19824_AC6 @AC_SIMPL-19829_AC6 @AC_SIMPL-34633_AC4 @AC_SIMPL-28846_AC4 @D27 @D33 @negative
  Scenario Outline: A system error gives 500 with a safe problem body
    Given a new negotiation
    When <actor> calls operation "<op>" on the Contract Manager without its store
    Then the response is a problem 500 "internalServerError"
    And the response field "documentId" is absent

    Examples:
      | actor                  | op         |
      | the connector          | search     |
      | the connector          | create     |
      | the monitoring key     | statistics |
      | the writer             | upload     |

  @store-down @D60 @API-X01 @negative
  Scenario: Credentials are checked before the store is needed
    Given a new negotiation
    When a caller without credentials calls operation "statistics" on the Contract Manager without its store
    Then the response is a problem 401 "unauthorized"
