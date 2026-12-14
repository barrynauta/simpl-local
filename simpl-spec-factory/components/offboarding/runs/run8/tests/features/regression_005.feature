Feature: REG-005 Open attempts that cannot be closed do not hold back the recovery of newer ones

  Regression scenarios: kept in every suite from now on. Source: Off-boarding run 6 stability rerun, see ../REGRESSIONS.md.
  Background:
    Given I am "operator1"

  # 25 is more than one page of the recovery job (20) in the run 6 build
  @regression @REG-005 @AC_OFFB-9_AC11 @Q107 @slow @docker
  Scenario: open attempts whose status cannot be read do not hold back the recovery of a newer attempt
    Given the calls go to the lock-test backend
    And the store holds 25 older open attempts whose participant the Identity Provider does not know
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 60 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    Then the attempt of P has an end entry within 90 seconds
    And an attempt record of P with result "COMPLETED" and recovered true is logged
