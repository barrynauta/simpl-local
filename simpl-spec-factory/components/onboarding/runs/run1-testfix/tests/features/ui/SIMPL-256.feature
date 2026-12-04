@ui
Feature: SIMPL-256 UI Dataspace participant user view ressources/documentation
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-256_AC1 @D3
  Scenario: SIMPL-256 AC1 A dataspace participant user in the public dataspace onboarding site views a summary of th
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      A dataspace participant user in the public dataspace onboarding site views a summary of the onboarding procedure
      """
