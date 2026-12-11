Feature: REG-002 The recovery job logs the attempt record it closes

  Regression scenarios: kept in every suite from now on. Source: Off-boarding run 5 suite (verbatim), see ../REGRESSIONS.md.
  Background:
    Given I am "operator1"

  # from run 5 offb03_refusals.feature
  @regression @REG-002 @AC_OFFB-3_AC15 @D134 @E123 @slow @negative @OFFB-3
  Scenario: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 500 when P is set to OFFBOARDING and reading P back fails on every try
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given reading P back works again and shows ACTIVE
    When I wait 30 seconds
    Then no attempt record of P is logged
    When I off-board P
    Then the answer is not refused with "resourceInUse"

  # from run 5 offb09_interrupted.feature
  @regression @REG-002 @AC_OFFB-9_AC11 @Q107 @E123 @slow @OFFB-9
  Scenario: the service stops while P is OFFBOARDING: the recovery job records INTERRUPTED and no e-mail
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider holds the revocation of credential "a" of P without answering
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the Identity Provider has received PUT status OFFBOARDING for P
    And I wait 3 seconds
    And the lock-test backend is killed
    And the lock-test backend is started again and answers
    And I wait 30 seconds
    Then an attempt record of P with result "INTERRUPTED" and recovered true is logged
    And no EmailNotification for P is published within 5 seconds
