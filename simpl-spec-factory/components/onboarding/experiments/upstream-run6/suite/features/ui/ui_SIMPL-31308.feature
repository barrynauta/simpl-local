@ui @SIMPL-31308
Feature: SIMPL-31308 [UI][IMPROVEMENT] Applicant provides contact email address during onboarding

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-31308_AC1
  Scenario: SIMPL-31308 AC1 GIVEN that I am logged in with the APPLICANT role When I open the page to create a new onb
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role
      """
    When the UI user does
      """
      When I open the page to create a new onboarding request (/onboarding/application/create-onboarding-request)
      """
    Then the UI shows
      """
      Then I see a "Organization contact email" input field that allows me to input a mandatory contact email address for my organisation And the label for that field has a tooltip that shows the message "This email will be used to contact your organisation once onboarded, and can differ from your own account email."
      """

  @AC_SIMPL-31308_AC2
  Scenario: SIMPL-31308 AC2 GIVEN that I am logged in with the APPLICANT role When I fill all the mandatory fields, in
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role
      """
    When the UI user does
      """
      When I fill all the mandatory fields, including a valid contact email
      """
    Then the UI shows
      """
      Then the "Submit" button becomes enabled
      """
