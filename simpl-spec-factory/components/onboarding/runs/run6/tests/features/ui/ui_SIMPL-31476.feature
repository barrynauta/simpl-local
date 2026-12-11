@ui @SIMPL-31476
Feature: SIMPL-31476 [UI] Applicant views contact email address of an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-31476_AC1
  Scenario: SIMPL-31476 AC1 GIVEN that I am logged in with the APPLICANT role And I have provided the contact email ad
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role And I have provided the contact email address during the onboarding request creation
      """
    When the UI user does
      """
      When I open the onboarding request details page (onboarding/onboarding-requests/onboardingRequestId)
      """
    Then the UI shows
      """
      Then I see the contact email I provided when I created the onboarding request under the "Organisation contact email" label
      """
