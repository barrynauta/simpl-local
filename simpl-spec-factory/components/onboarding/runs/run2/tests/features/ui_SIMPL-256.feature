@ui
Feature: Dataspace participant user view ressources/documentation
  UI criteria of SIMPL-256. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-256_AC1 @D66
  Scenario: SIMPL-256 AC1 See SIMPL-256/AC1
    # See SIMPL-256/AC1
    Given a visitor without a session opens the start page
    Then the page shows text matching "onboarding"
    And the page shows the control "Access the onboarding portal"
