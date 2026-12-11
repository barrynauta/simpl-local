@ui @SIMPL-18911
Feature: SIMPL-18911 [UI][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validation rule

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-18911_AC1
  Scenario: SIMPL-18911 AC1 GIVEN that I am authenticated with the T2IAAM (Tier 2 authorization manager) role And a do
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM (Tier 2 authorization manager) role And a document template of an onboarding procedure template is linked to a validation rule
      """
    When the UI user does
      """
      When I try to delete a document template from the onboarding procedure
      """
    Then the UI shows
      """
      Then I see a message stating that the document cannot be deleted because it is linked to one or more validation rules
      """
