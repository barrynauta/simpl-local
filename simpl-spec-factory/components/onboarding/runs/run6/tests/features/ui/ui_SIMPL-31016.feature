@ui @SIMPL-31016
Feature: SIMPL-31016 [UI][IMPROVEMENT] Governance authority views contact email address of an onboarding request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-31016_AC1
  Scenario: SIMPL-31016 AC1 GIVEN that I am logged in with the NOTARY role And the Applicant has provided the contact
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the NOTARY role And the Applicant has provided the contact email address during the onboarding request creation
      """
    When the UI user does
      """
      When I open the onboarding request details page (identity-provider/onboarding-requests/onboardingRequestId)
      """
    Then the UI shows
      """
      Then I see the contact email provided by the applicant
      """
