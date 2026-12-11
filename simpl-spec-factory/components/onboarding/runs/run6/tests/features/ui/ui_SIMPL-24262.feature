@ui @SIMPL-24262
Feature: SIMPL-24262 [UI][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-24262_AC1
  Scenario: SIMPL-24262 AC1 Given I am logged in as Tier 2 authorization Manager (T2IAAM) When I navigate to the Rules
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      Given I am logged in as Tier 2 authorization Manager (T2IAAM)
      """
    When the UI user does
      """
      When I navigate to the Rules tab of an onboarding procedure template in edit mode And a rule has already been linked to an existing onboarding request When I click on the trash icon for that rule
      """
    Then the UI shows
      """
      Then a confirmation popup appears asking to confirm the deletion operation And the rule is deleted upon confirmation
      """
