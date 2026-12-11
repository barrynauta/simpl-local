@ui @SIMPL-24271
Feature: SIMPL-24271 [UI][IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-24271_AC1
  Scenario: SIMPL-24271 AC1 [DEPRECATES AC6 of SIMPL-21608] Given that I am a user wanting to create a new onboarding
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      [DEPRECATES AC6 of SIMPL-21608] Given that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      When I open the page to create an onboarding request
      """
    Then the UI shows
      """
      Then the GET v1/user/onboardingData is NOT invoked (SIMPL-20636) And the onboarding creation form is NOT populated with the data coming from the API And the organisation name must be inserted manually by the applicant
      """
