@ui
Feature: Onboarding administration dashboard for users with NOTARY role - access granted
  UI criteria of SIMPL-272. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-272_AC1 @D27
  Scenario: SIMPL-272 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I attempt to a
    # Given that I am a dataspace governance authority user with the NOTARY role, when I
    # attempt to access the administration dashboard of the Public Dataspace Onboarding
    # Site, I should be redirected to the keycloak login page configured into my agent
    # (Tier 1).
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown

  @ui @AC_SIMPL-272_AC2 @D27
  Scenario: SIMPL-272 AC2 Given that I am redirected to the keycloak login page, when I enter valid login credentials for
    # Given that I am redirected to the keycloak login page, when I enter valid login
    # credentials for my agent, I should be authenticated successfully.
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "notary1"
    Then the user is back in the onboarding UI

  @ui @AC_SIMPL-272_AC3 @D27
  Scenario: SIMPL-272 AC3 Given that I am authenticated successfully by my agent, when I attempt to access the administra
    # Given that I am authenticated successfully by my agent, when I attempt to access the
    # administration dashboard of the Public Dataspace Onboarding Site again, I should be
    # granted access and directed to the main page or dashboard of the administration
    # area.
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "notary1"
    Then the user is back in the onboarding UI
    And the table shows the columns "Status, Applicant email"
    And the page does not show "Access denied"
