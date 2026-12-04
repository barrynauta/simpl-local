@ui
Feature: SIMPL-22684 UI Applicant creates or resume onboarding process after Keycloak registration
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-22684_AC9 @D14 @D3
  Scenario: SIMPL-22684 AC9 GIVEN that the onboarding creation form is completed with all the information When I click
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
      Then the POST tier1/v2/onboardingRequests is invoked (SIMPL-22686) And the user is redirected to the newly created onboarding request
      """

  @ui @AC_SIMPL-22684_AC1 @D14 @D3
  Scenario: SIMPL-22684 AC1 DEPRECATES AC1, AC2 of SIMPL-21608. The "Access the onboarding portal" button will replace
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      DEPRECATES AC1, AC2 of SIMPL-21608. The "Access the onboarding portal" button will replace both the "Login with EIDAS". The eIDAS login button will appear in the Keycloak login/registration page
      """

  @ui @AC_SIMPL-22684_AC2 @D14 @D3
  Scenario: SIMPL-22684 AC2 I am a user wanting to create a new onboarding request on behalf of my organisation When I
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      I open the public onboarding page
      """
    Then the UI shows
      """
      Then I see a "Access the onboarding portal" button ^(1)^
      """

  @ui @AC_SIMPL-22684_AC3 @D14 @D3
  Scenario: SIMPL-22684 AC3 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given a visitor who is not signed in opens the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      I click on the "Access the onboarding portal" button
      """
    Then the UI shows
      """
      Then I am redirected to the Keycloak Login page And the page allows to log in with an existing account or register a new one And it contains the link to authenticate with an external identity provider (such as eIDAS), if configured
      """

  @ui @AC_SIMPL-22684_AC4 @D14 @D3
  Scenario: SIMPL-22684 AC4 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given a visitor who is not signed in opens the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I want to register without using any external identity provider
      """
    When the UI user does
      """
      I click on Register
      """
    Then the UI shows
      """
      Then I see the Keycloak registration form with the username, first name, last name, email and password form
      """

  @ui @AC_SIMPL-22684_AC5 @D14 @D3 @manual
  Scenario: SIMPL-22684 AC5 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    # @manual: Needs Keycloak terms and conditions switched on with custom labels; that is realm configuration outside the build (D3), not set in the test realm (E1).
    Given a visitor who is not signed in opens the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I want to register without using any external identity provider And the terms and conditions are enabled in the Keycloak administration panel And the termsText and acceptTerms labels have been customised
      """
    When the UI user does
      """
      I click on Register
      """
    Then the UI shows
      """
      Then the Keycloak registration form also shows the required terms and conditions And the terms and conditions acceptance is required to complete the registration
      """

  @ui @AC_SIMPL-22684_AC6 @D14 @D3
  Scenario: SIMPL-22684 AC6 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      I complete the registration
      """
    Then the UI shows
      """
      Then I am redirected to the new onboarding request creation page
      """

  @ui @AC_SIMPL-22684_AC7 @D14 @D3
  Scenario: SIMPL-22684 AC7 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I log out after registration
      """
    When the UI user does
      """
      I log in with my newly created credentials
      """
    Then the UI shows
      """
      Then I am redirected to the new onboarding request creation page
      """

  @ui @AC_SIMPL-22684_AC8 @D14 @D3
  Scenario: SIMPL-22684 AC8 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      I open the page to create an onboarding request
      """
    Then the UI shows
      """
      Then I see the form to insert the organisation name and the participant type
      """
