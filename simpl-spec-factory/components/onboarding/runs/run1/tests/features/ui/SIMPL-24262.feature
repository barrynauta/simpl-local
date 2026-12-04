@ui
Feature: SIMPL-24262 UIIMPROVEMENT Allow the deletion of a validation rule even if used in an existing onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-24262_AC1 @D8 @manual
  Scenario: SIMPL-24262 AC1 I am logged in as Tier 2 authorization Manager (T2IAAM) When I navigate to the Rules tab o
    # @manual: D5 and D36 refuse to delete a rule still used by a request (409 resourceInUse); the criterion deletes it. Question: owner answer to SR-05 (suite review).
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      I am logged in as Tier 2 authorization Manager (T2IAAM)
      """
    When the UI user does
      """
      I navigate to the Rules tab of an onboarding procedure template in edit mode And a rule has already been linked to an existing onboarding request When I click on the trash icon for that rule
      """
    Then the UI shows
      """
      Then a confirmation popup appears asking to confirm the deletion operation And the rule is deleted upon confirmation
      """
