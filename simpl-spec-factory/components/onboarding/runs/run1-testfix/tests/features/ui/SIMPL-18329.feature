@ui
Feature: SIMPL-18329 UI IMPROVEMENT Applicant reads application instructions on an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-18329_AC1 @D21
  Scenario: SIMPL-18329 AC1 GIVEN that I am logged in with the APPLICANT role When I open the Onboarding Request page
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role
      """
    When the UI user does
      """
      I open the Onboarding Request page And the onboarding instructions are filled in the related onboarding procedure template
      """
    Then the UI shows
      """
      Then these onboarding instructions are displayed
      """
