Feature: A store that is down gives 500 with a problem body
  The second Contract Manager at STORE_DOWN_API_URL has an unreachable store. Every failure of the service itself
  is 500 (D27); the answer reveals no internals.

  @store-down @AC_SIMPL-19824_AC6 @D27 @negative
  Scenario: The existence check answers 500 when the store is down
    Given an unused "PROVIDER" usage contract "A"
    When on the store-down instance I call the operation "search" for "A" as "connector"
    Then the response is a problem with status 500 and type "internalServerError"
    And the problem detail reveals no internals

  @store-down @AC_SIMPL-19829_AC6 @D27 @negative
  Scenario: Create answers 500 when the store is down
    Given an unused "PROVIDER" usage contract "A"
    When on the store-down instance I call the operation "create" for "A" as "connector"
    Then the response is a problem with status 500 and type "internalServerError"
    And the problem detail reveals no internals

  @store-down @AC_SIMPL-34633_AC4 @D24 @D27 @negative
  Scenario: The statistics answer 500 when the store is down
    Given an unused "PROVIDER" usage contract "A"
    When on the store-down instance I call the operation "statistics" for "A" as "monitoring"
    Then the response is a problem with status 500 and type "internalServerError"
    And the problem detail reveals no internals

  @store-down @AC_SIMPL-28846_AC5 @D25 @D33 @negative
  Scenario: The upload answers 500 when the store is down
    Given an unused "PROVIDER" usage contract "A"
    When on the store-down instance I upload a clause document as "writer"
    Then the response is a problem with status 500 and type "internalServerError"
    And the problem detail reveals no internals

  @store-down @D27 @D28 @negative
  Scenario Outline: Operations that read the store answer 500 when the store is down
    Given an unused "PROVIDER" usage contract "A"
    When on the store-down instance I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status 500 and type "internalServerError"
    And the response field "correlationId" matches "^[A-Za-z0-9-]{1,64}$"

    Examples:
      | op            | caller    |
      | usageList     | reader    |
      | usageGet      | reader    |
      | getAgreement  | connector |
      | verifications | connector |
      | agreementsSearch | connector |
      | actions       | writer    |

  @store-down @D27 @D28 @negative
  Scenario Outline: The checks that come before the store still answer when the store is down
    Given an unused "PROVIDER" usage contract "A"
    When on the store-down instance I call the operation "<op>" for "A" as "<caller>"
    Then the response is a problem with status <code> and type "<ptype>"

    Examples:
      | op        | caller        | code | ptype        |
      | usageList | noAuth        | 401  | unauthorized |
      | search    | wrongKey      | 401  | unauthorized |
      | usageList | norole        | 403  | forbidden    |
      | search    | plain         | 403  | forbidden    |
