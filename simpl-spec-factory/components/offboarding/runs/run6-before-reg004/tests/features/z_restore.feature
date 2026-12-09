Feature: Restore of the database from a dump (runs last)

  Background:
    Given I am "operator1"

  @D125 @E122 @Q104 @slow @docker
  Scenario: after a dump, drop, restore and restart an attempt reads back with the same body
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    And I note the answer as "before"
    And the database is dumped, dropped, recreated and restored as the schema owner and the backends are restarted
    And I read the attempt "before" of P
    Then the answer is 200
    And the attempt read equals "before" in every member except notification
