@ui
Feature: [IMPROVEMENT] Applicant reads application instructions on an onboarding request
  UI criteria of SIMPL-18329. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-18329_AC1 @D21
  Scenario: SIMPL-18329 AC1 GIVEN that I am logged in with the APPLICANT role When I open the Onboarding Request page And t
    # GIVEN that I am logged in with the APPLICANT role When I open the Onboarding Request
    # page And the onboarding instructions are filled in the related onboarding procedure
    # template Then these onboarding instructions are displayed
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the onboarding procedure template for "CONSUMER" has the application instructions "Bring the statutes {RID}"
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Bring the statutes {RID}"
