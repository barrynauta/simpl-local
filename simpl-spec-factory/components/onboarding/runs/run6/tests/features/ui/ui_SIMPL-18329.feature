@ui @SIMPL-18329
Feature: SIMPL-18329 [UI] [IMPROVEMENT] Applicant reads application instructions on an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-18329_AC1
  Scenario: SIMPL-18329 AC1 GIVEN that I am logged in with the APPLICANT role When I open the Onboarding Request page
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role
      """
    When the UI user does
      """
      When I open the Onboarding Request page And the onboarding instructions are filled in the related onboarding procedure template
      """
    Then the UI shows
      """
      Then these onboarding instructions are displayed
      """
