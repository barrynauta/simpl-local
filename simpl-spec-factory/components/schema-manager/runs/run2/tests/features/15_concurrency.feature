Feature: Concurrent writes in one scope (D54)
  The one-key rule and the at-most-one-PUBLISHED rule hold under concurrent requests. The losing
  request is answered as if it had arrived after the winner.

  @D54 @D7 @serial
  Scenario: Parallel creates of different names in a resource type with no published schema publish exactly one
    Given no resource description schema of resource type "Infrastructure" is PUBLISHED
    When I create 10 resource description schemas of resource type "Infrastructure" at the same time
    Then every answer is 201
    And exactly one of the new schemas is PUBLISHED and the others are REVOKED

  @D54 @D8 @serial @negative
  Scenario: Parallel creates of federated search schemas give one 201 and 409 for the rest
    Given no federated search schema is PUBLISHED
    When I create 10 federated search schemas at the same time
    Then exactly one answer is 201 and the other answers are 409
    And no federated search schema is listed as PUBLISHED except one

  @D54 @D4 @negative @serial
  Scenario: Parallel creates of the same key give one 201 and 409 for the rest
    Given a fresh name "A" for a resource description schema of resource type "Data"
    When I create the schema "A" 10 times at the same time
    Then exactly one answer is 201 and the other answers are 409
    And "A" has 1 versions

  @D54 @D3 @serial
  Scenario: Parallel new versions never give two versions the same number
    Given a resource description schema "A" of resource type "Data"
    When I create 5 new versions of "A" at the same time
    Then every answer is 201 or 409
    And the versions of "A" are numbered from 1 without gaps, one more for each 201
