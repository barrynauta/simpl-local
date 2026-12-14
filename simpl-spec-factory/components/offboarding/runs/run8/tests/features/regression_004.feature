Feature: REG-004 A malformed Content-Type on a read answers 400, not 500

  Regression scenarios: kept in every suite from now on. Source: Off-boarding run 6 fuzzing (Schemathesis ST102), see ../REGRESSIONS.md.
  Background:
    Given I am "operator1"

  # from run 6 fuzzing, reproduced by hand on 9 Dec 2026
  @regression @REG-004 @D120 @AD-15
  Scenario: a list read with Content-Type multipart/form-data and no boundary answers 400 in the problem form
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests?states=PENDING" with the header "Content-Type" set to "multipart/form-data"
    Then the answer is 400 in the problem form
