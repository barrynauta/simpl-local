@ui
Feature: Onboarding administration dashboard - access denied
  UI criteria of SIMPL-255. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-255_AC1 @D27
  Scenario: SIMPL-255 AC1 A dataspace governance authority user accesses the keycloak login page for the public dataspace
    # A dataspace governance authority user accesses the keycloak login page for the
    # public dataspace onboarding site by clicking on the login button.
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown

  @ui @AC_SIMPL-255_AC2 @D27
  Scenario: SIMPL-255 AC2 A dataspace governance authority user fills the login form composed of username and password
    # A dataspace governance authority user fills the login form composed of username and
    # password
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown
    And the page shows the fields "Username or email, Password"

  @ui @AC_SIMPL-255_AC3 @D27
  Scenario: SIMPL-255 AC3 A dataspace governance authority user without T2IAA M role access to the administration panel o
    # A dataspace governance authority user without T2IAA M role access to the
    # administration panel of the Public Dataspace Onboarding Site is rejected.
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "other1"
    Then the user is back in the onboarding UI
    And the page shows "Access denied"
