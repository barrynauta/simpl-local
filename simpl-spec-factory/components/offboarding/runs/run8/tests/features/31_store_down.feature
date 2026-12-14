Feature: The service whose store is unreachable

  Background:
    Given I am "operator1"
    And the calls go to the store-down backend

  @AC_OFFB-3_AC7 @OFFB-3 @store-down @negative
  Scenario: the start entry cannot be written: 503 and nothing changes
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    And Q has status "OFFBOARDING" at the Identity Provider
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no write call was made for P
    When I off-board Q
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no write call was made for Q
    Given the calls go to the main backend
    When I off-board Q
    Then the answer is 201
    And result is "COMPLETED"

  @AC_OFFB-11_AC10 @AC_OFFB-11_AC17 @OFFB-11 @store-down @negative
  Scenario: reading an attempt with the store down is 503
    # P exists: an unknown participant is 404 before the store is read (A29, D5 order); operator patch 13 Dec 2026
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/participants/{P}/offboardings/{RAND}"
    Then the answer is 503 with problem type "dependencyUnavailable"
