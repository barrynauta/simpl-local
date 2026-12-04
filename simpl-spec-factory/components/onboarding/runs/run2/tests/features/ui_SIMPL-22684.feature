@ui
Feature: Applicant creates or resume onboarding process after Keycloak registration
  UI criteria of SIMPL-22684. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-22684_AC9 @D66 @D67
  Scenario: SIMPL-22684 AC9 GIVEN that the onboarding creation form is not filled out When I open the onboarding creation p
    # GIVEN that the onboarding creation form is not filled out When I open the onboarding
    # creation page Then the submit button is disabled (1) The "Access the onboarding
    # portal" will work as described only by enabling the eIDAS feature in the frontend
    # configurations, and will be implemented as the default behaviour after the
    # implementation of SIMPL-23304 and SIMPL-23293.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    Then the page shows the request creation form
    And the page shows the control "Submit" disabled

  @ui @AC_SIMPL-22684_AC1 @D66 @D67
  Scenario: SIMPL-22684 AC1 [DEPRECATES AC1, AC2 of SIMPL-21608. The "Access the onboarding portal" button will replace bot
    # [DEPRECATES AC1, AC2 of SIMPL-21608. The "Access the onboarding portal" button will
    # replace both the "Login with EIDAS". The eIDAS login button will appear in the
    # Keycloak login/registration page] Given that I am a user wanting to create a new
    # onboarding request on behalf of my organisation When I open the public onboarding
    # page Then I see a "Access the onboarding portal" button ^(1)^
    Given a visitor without a session opens the start page
    Then the page shows the control "Access the onboarding portal"

  @ui @AC_SIMPL-22684_AC2 @D66 @D67
  Scenario: SIMPL-22684 AC2 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation When I click on the "Access the onboarding portal" button Then I am
    # redirected to the Keycloak Login page And the page allows to log in with an existing
    # account or register a new one And it contains the link to authenticate with an
    # external identity provider (such as eIDAS), if configured
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown
    And the page shows the field "Username or email"
    And the page shows the control "Register"

  @ui @AC_SIMPL-22684_AC3 @D66 @D67
  Scenario: SIMPL-22684 AC3 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation And I want to register without using any external identity provider
    # When I click on Register Then I see the Keycloak registration form with the
    # username, first name, last name, email and password form
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user clicks "Register"
    Then the page shows the fields "Username, First name, Last name, Email, Password"

  @ui @AC_SIMPL-22684_AC4 @D66 @D67 @manual
  Scenario: SIMPL-22684 AC4 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation And I want to register without using any external identity provider And
    # the terms and conditions are enabled in the Keycloak administration panel And the
    # termsText and acceptTerms labels have been customised When I click on Register Then
    # the Keycloak registration form also shows the required terms and conditions And the
    # terms and conditions acceptance is required to complete the registration
    Given the criterion is checked by hand

  @ui @AC_SIMPL-22684_AC5 @D66 @D67
  Scenario: SIMPL-22684 AC5 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # Decision override (Data (D67)): state the request count of the user (0, 1 or more).
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation When I complete the registration Then I am redirected to the new
    # onboarding request creation page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user registers a new account on the Keycloak page
    Then the user is back in the onboarding UI
    And the page shows the request creation form

  @ui @AC_SIMPL-22684_AC6 @D66 @D67
  Scenario: SIMPL-22684 AC6 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # Decision override (Data (D67)): state the request count of the user (0, 1 or more).
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation And I log out after registration When I log in with my newly created
    # credentials Then I am redirected to the new onboarding request creation page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    When the user logs out
    And the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "newuser2"
    Then the user is back in the onboarding UI
    And the page shows the request creation form

  @ui @AC_SIMPL-22684_AC7 @D66 @D67
  Scenario: SIMPL-22684 AC7 GIVEN that I am a user wanting to create a new onboarding request on behalf of my organisation
    # GIVEN that I am a user wanting to create a new onboarding request on behalf of my
    # organisation When I open the page to create an onboarding request Then I see the
    # form to insert the organisation name and the participant type
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    Then the page shows the fields "Organisation name, Participant type"

  @ui @AC_SIMPL-22684_AC8 @D66 @D67
  Scenario: SIMPL-22684 AC8 GIVEN that the onboarding creation form is completed with all the information When I click on t
    # GIVEN that the onboarding creation form is completed with all the information When I
    # click on the submit button Then the POST tier1/v2/onboardingRequests is invoked
    # (SIMPL-22686) And the user is redirected to the newly created onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser1" has no onboarding request
    And "newuser1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user fills "contact email" with "ui-{RID}@example.org"
    And the user selects "Consumer" in "Participant type"
    And the user clicks "Submit"
    Then the browser sent "POST" to a path ending in "/tier1/v2/onboardingRequests"
    And the page shows the detail of the newest onboarding request of "newuser1"
