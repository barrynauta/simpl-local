Feature: Q104 Backup and restore of the store (last: it drops the database)

  Background:
    Given I am "operator1"

  @D125 @E122 @Q104 @NFR-06 @docker @slow
  Scenario: an attempt survives dump, drop and restore
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    And I note the answer as "A1"
    And the database is dumped, dropped, created again and restored
    And I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification
