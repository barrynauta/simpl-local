@ui
Feature: SIMPL-21608 UI Applicant creates or resumes onboarding process after eIDAS login
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-21608_AC3 @D24 @manual
  Scenario: SIMPL-21608 AC3 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    # @manual: Conflicts with the newer SIMPL-23302/AC1 and D14 (first name, last name and e-mail come from the token and are not asked). Question: retire SIMPL-21608/AC3.
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      I complete the eIDAS Login
      """
    Then the UI shows
      """
      Then I am redirected to the new onboarding request creation page And the page contains a form that requires the input of first name, last name, email, organisation name and participant type
      """

  @ui @AC_SIMPL-21608_AC4 @D24
  Scenario: SIMPL-21608 AC4 GIVEN that I am an applicant user wanting to resume an onboarding request created in the p
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am an applicant user wanting to resume an onboarding request created in the past using my eID account
      """
    When the UI user does
      """
      I complete the eIDAS Login
      """
    Then the UI shows
      """
      Then I am redirected to the onboarding request details page
      """

  @ui @AC_SIMPL-21608_AC5 @D24 @manual
  Scenario: SIMPL-21608 AC5 GIVEN that I am an applicant user wanting to create a new onboarding request on behalf of
    # @manual: Conflicts with D15 (an applicant may hold several requests) and the newer SIMPL-22676/AC2 (a button to create a new request). Question: retire SIMPL-21608/AC5.
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am an applicant user wanting to create a new onboarding request on behalf of my organisation And I am authenticated with an authentication method different from eIDAS
      """
    When the UI user does
      """
      I navigate to the new onboarding request creation page
      """
    Then the UI shows
      """
      Then I am redirected to my onboarding request
      """

  @ui @AC_SIMPL-21608_AC7 @D24
  Scenario: SIMPL-21608 AC7 GIVEN that the onboarding creation form is completed with all the information When I click
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the onboarding creation form is completed with all the information
      """
    When the UI user does
      """
      I click on the submit button
      """
    Then the UI shows
      """
      Then the POST tier1/v2/onboardingRequests is invoked (SIMPL-21602) And the user is redirected to the newly created onboarding request
      """
