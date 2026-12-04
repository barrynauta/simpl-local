@ui
Feature: Onboarding administration dashboard - access granted
  UI criteria of SIMPL-246. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-246_AC1 @D27
  Scenario: SIMPL-246 AC1 A dataspace governance authority user accesses the login page for the public dataspace onboardi
    # A dataspace governance authority user accesses the login page for the public
    # dataspace onboarding site by clicking on the Keycloak login button.
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown

  @ui @AC_SIMPL-246_AC2 @D27
  Scenario: SIMPL-246 AC2 A dataspace governance authority user fills the login form composed of username and password
    # A dataspace governance authority user fills the login form composed of username and
    # password.
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown
    And the page shows the fields "Username or email, Password"

  @ui @AC_SIMPL-246_AC3 @D27
  Scenario: SIMPL-246 AC3 A dataspace governance authority user, with the T2IAA M role, enters into the administration pa
    # A dataspace governance authority user, with the T2IAA M role, enters into the
    # administration panel of the public dataspace onboarding site. (1) (1) As of
    # 30/06/2025 The T2IAA M role can access only the pages to manage onboarding
    # procedures /onboarding/administration/management/onboarding-procedures
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "manager1"
    Then the user is back in the onboarding UI
    And the page shows text matching "onboarding procedures?"
    And the page shows the control "Consumer"
    And the page does not show "Access denied"
