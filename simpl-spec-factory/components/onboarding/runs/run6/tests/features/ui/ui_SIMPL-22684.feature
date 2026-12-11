@ui @SIMPL-22684
Feature: SIMPL-22684 [UI] Applicant creates or resume onboarding process after Keycloak registration

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-22684_AC9
  Scenario: SIMPL-22684 AC9 GIVEN that the onboarding creation form is not filled out When I open the onboarding creat
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the onboarding creation form is not filled out
      """
    When the UI user does
      """
      When I open the onboarding creation page
      """
    Then the UI shows
      """
      Then the submit button is disabled (1) The "Access the onboarding portal" will work as described only by enabling the eIDAS feature in the frontend configurations, and will be implemented as the default behaviour after the implementation of SIMPL-23304 and SIMPL-23293.
      """

  @AC_SIMPL-22684_AC1
  Scenario: SIMPL-22684 AC1 [DEPRECATES AC1, AC2 of SIMPL-21608. The "Access the onboarding portal" button will replac
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      [DEPRECATES AC1, AC2 of SIMPL-21608. The "Access the onboarding portal" button will replace both the "Login with EIDAS". The eIDAS login button will appear in the Keycloak login/registration page] Given that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      When I open the public onboarding page
      """
    Then the UI shows
      """
      Then I see a "Access the onboarding portal" button ^(1)^
      """

  @AC_SIMPL-22684_AC2 @D66
  Scenario: SIMPL-22684 AC2 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      When I click on the "Access the onboarding portal" button
      """
    Then the UI shows
      """
      Then I am redirected to the Keycloak Login page And the page allows to log in with an existing account or register a new one And it contains the link to authenticate with an external identity provider (such as eIDAS), if configured Decision reading: Only the Keycloak login part is checked here; the external identity provider part is @manual (D66 amended).
      """

  @AC_SIMPL-22684_AC2 @D66 @manual
  Scenario: SIMPL-22684 AC2 external identity provider part, tested by hand (D66 amended)
    Given "eidas1" is signed in to the UI
    And the UI situation is
      """
      An external identity provider is linked to the realm.
      """
    When the UI user does
      """
      sign in through the external identity provider link
      """
    Then the UI shows
      """
      Then I am redirected to the Keycloak Login page And the page allows to log in with an existing account or register a new one And it contains the link to authenticate with an external identity provider (such as eIDAS), if configured (external identity provider part only)
      """

  @AC_SIMPL-22684_AC3
  Scenario: SIMPL-22684 AC3 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I want to register without using any external identity provider
      """
    When the UI user does
      """
      When I click on Register
      """
    Then the UI shows
      """
      Then I see the Keycloak registration form with the username, first name, last name, email and password form
      """

  @AC_SIMPL-22684_AC4
  Scenario: SIMPL-22684 AC4 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I want to register without using any external identity provider And the terms and conditions are enabled in the Keycloak administration panel And the termsText and acceptTerms labels have been customised
      """
    When the UI user does
      """
      When I click on Register
      """
    Then the UI shows
      """
      Then the Keycloak registration form also shows the required terms and conditions And the terms and conditions acceptance is required to complete the registration
      """

  @AC_SIMPL-22684_AC5 @D67
  Scenario: SIMPL-22684 AC5 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      When I complete the registration
      """
    Then the UI shows
      """
      Then I am redirected to the new onboarding request creation page Decision reading: After login the applicant lands on the request list, not on the creation page (D67 build).
      """

  @AC_SIMPL-22684_AC6 @D67
  Scenario: SIMPL-22684 AC6 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation And I log out after registration
      """
    When the UI user does
      """
      When I log in with my newly created credentials
      """
    Then the UI shows
      """
      Then I am redirected to the new onboarding request creation page Decision reading: After login the applicant lands on the request list, not on the creation page (D67 build).
      """

  @AC_SIMPL-22684_AC7
  Scenario: SIMPL-22684 AC7 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisa
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
      """
    When the UI user does
      """
      When I open the page to create an onboarding request
      """
    Then the UI shows
      """
      Then I see the form to insert the organisation name and the participant type
      """

  @AC_SIMPL-22684_AC8
  Scenario: SIMPL-22684 AC8 GIVEN that the onboarding creation form is completed with all the information When I click
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that the onboarding creation form is completed with all the information
      """
    When the UI user does
      """
      When I click on the submit button
      """
    Then the UI shows
      """
      Then the POST tier1/v2/onboardingRequests is invoked (SIMPL-22686) And the user is redirected to the newly created onboarding request
      """
