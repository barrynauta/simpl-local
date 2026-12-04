@ui
Feature: Applicant submits onboarding request for review
  UI criteria of SIMPL-6284. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-6284_AC1 @D9
  Scenario: SIMPL-6284 AC1 See SIMPL-6284/AC1
    # See SIMPL-6284/AC1
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Submit"

  @ui @AC_SIMPL-6284_AC2 @D9
  Scenario: SIMPL-6284 AC2 See SIMPL-6284/AC2
    # See SIMPL-6284/AC2
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Submit"
    Then a confirmation dialog is shown
    And the onboarding request status is "IN_PROGRESS"
