@ui
Feature: SIMPL-18911 UIIMPROVEMENT Prevent the deletion of a document template linked to an onboarding validation rule
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-18911_AC1 @D21
  Scenario: SIMPL-18911 AC1 GIVEN that I am authenticated with the T2IAAM (Tier 2 authorization manager) role And a do
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM (Tier 2 authorization manager) role And a document template of an onboarding procedure template is linked to a validation rule
      """
    When the UI user does
      """
      I try to delete a document template from the onboarding procedure
      """
    Then the UI shows
      """
      Then I see a message stating that the document cannot be deleted because it is linked to one or more validation rules
      """
