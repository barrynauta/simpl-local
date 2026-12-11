@ui @SIMPL-256
Feature: SIMPL-256 [UI] Dataspace participant user view ressources/documentation

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-256_AC1
  Scenario: SIMPL-256 AC1 A dataspace participant user in the public dataspace onboarding site views a summary of th
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      A dataspace participant user in the public dataspace onboarding site views a summary of the onboarding procedure
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
