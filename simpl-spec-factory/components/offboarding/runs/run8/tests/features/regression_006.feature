Feature: REG-006 A store lost while a transaction opens answers 503, never 500

  Regression scenarios: kept in every suite from now on. Source: Off-boarding run 7 suite, see ../REGRESSIONS.md.
  Background:
    Given I am "operator1"

  @regression @REG-006 @AC_OFFB-11_AC18 @Q104 @E115 @docker @slow @negative
  Scenario: the store is lost after the changes: 503, and the recovery job writes the record later
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the store is stopped
    And the background call has answered
    Then the answer is 503 with problem type "dependencyUnavailable"
    When the store is started again
    Then an attempt record of P with result "COMPLETED" and recovered true is logged within 160 seconds
