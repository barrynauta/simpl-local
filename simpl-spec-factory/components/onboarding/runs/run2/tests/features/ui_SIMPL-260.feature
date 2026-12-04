@ui
Feature: Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted
  UI criteria of SIMPL-260. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-260_AC1 @D3
  Scenario: SIMPL-260 AC1 Given that I am a user of an applicant dataspace participant with an account in the dataspace g
    # Given that I am a user of an applicant dataspace participant with an account in the
    # dataspace governance authority, when I attempt to access the Public Dataspace
    # Onboarding Site, I should be redirected to the keycloak login page configured into
    # the dataspace governance authority agent (Tier 1).
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown

  @ui @AC_SIMPL-260_AC2 @D3
  Scenario: SIMPL-260 AC2 Given that I am redirected to the keycloak login page, when I enter valid login credentials for
    # Given that I am redirected to the keycloak login page, when I enter valid login
    # credentials for the dataspace governance authority, I should be authenticated
    # successfully.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "applicant1"
    Then the user is back in the onboarding UI
    And the page shows the request creation form

  @ui @AC_SIMPL-260_AC3 @D3
  Scenario: SIMPL-260 AC3 Given that I am authenticated successfully by the dataspace governance authority, when I attemp
    # Decision override (D66): the public start page is at /, with the title, a short text and the 'Access the onboarding portal' button only.
    # Given that I am authenticated successfully by the dataspace governance authority,
    # when I attempt to access the Public Dataspace Onboarding Site again, I should be
    # granted access and directed to the onboarding procedure form.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" is logged in to the onboarding UI
    When the user opens the path "/"
    And the user clicks "Access the onboarding portal"
    Then the user is back in the onboarding UI
    And the page shows the request creation form
