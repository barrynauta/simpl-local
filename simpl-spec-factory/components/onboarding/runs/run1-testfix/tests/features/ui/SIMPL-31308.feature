@ui
Feature: SIMPL-31308 UIIMPROVEMENT Applicant provides contact email address during onboarding
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-31308_AC1 @D14
  Scenario: SIMPL-31308 AC1 GIVEN that I am logged in with the APPLICANT role When I open the page to create a new onb
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role
      """
    When the UI user does
      """
      I open the page to create a new onboarding request (/onboarding/application/create-onboarding-request)
      """
    Then the UI shows
      """
      Then I see a "Organization contact email" input field that allows me to input a mandatory contact email address for my organisation And the label for that field has a tooltip that shows the message "This email will be used to contact your organisation once onboarded, and can differ from your own account email."
      """

  @ui @AC_SIMPL-31308_AC2 @D14
  Scenario: SIMPL-31308 AC2 GIVEN that I am logged in with the APPLICANT role When I fill all the mandatory fields, in
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role
      """
    When the UI user does
      """
      I fill all the mandatory fields, including a valid contact email
      """
    Then the UI shows
      """
      Then the "Submit" button becomes enabled
      """
