@ui
Feature: SIMPL-31016 UIIMPROVEMENT Governance authority views contact email address of an onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-31016_AC1 @D14
  Scenario: SIMPL-31016 AC1 GIVEN that I am logged in with the NOTARY role And the Applicant has provided the contact
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the NOTARY role And the Applicant has provided the contact email address during the onboarding request creation
      """
    When the UI user does
      """
      I open the onboarding request details page (identity-provider/onboarding-requests/onboardingRequestId)
      """
    Then the UI shows
      """
      Then I see the contact email provided by the applicant
      """
