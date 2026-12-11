@ui @SIMPL-20517
Feature: SIMPL-20517 [UI][IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure templates

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-20517_AC1
  Scenario: SIMPL-20517 AC1 GIVEN that I am authenticated with the T2IAAM role When I click on the "Edit Documents" an
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am authenticated with the T2IAAM role
      """
    When the UI user does
      """
      When I click on the "Edit Documents" and
      """
    Then the UI shows
      """
      then the "Add Documents" button Then I see a dropdown list that contains at least the default item "User Upload" (1) At the moment, only UPLOAD (always enabled) and EIDASREMOTEFETCH (enabled only if the feature is enabled at deployment time) are allowed as document types. Please refer to the Onboarding OpenAPI definition for the list of valid document template type values. More document types may be added in the future.
      """
