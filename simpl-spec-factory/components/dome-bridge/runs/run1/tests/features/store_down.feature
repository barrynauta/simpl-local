@store_down
Feature: The store is not reachable (decisions)

  @D26 @negative @BLG-err-sanit
  Scenario: reading the discovery configuration answers 500
    When fm sends GET "/discoveryConfiguration" to the backend without its store
    Then the answer is 500 with problem internalError

  @D26 @negative
  Scenario: reading an offering record answers 500
    When publisher sends GET "/offerings/svc-1" to the backend without its store
    Then the answer is 500 with problem internalError

  @D26 @D23 @negative
  Scenario: a call without a token is still refused first
    When anonymous sends GET "/onboarding" to the backend without its store
    Then the answer is 401
