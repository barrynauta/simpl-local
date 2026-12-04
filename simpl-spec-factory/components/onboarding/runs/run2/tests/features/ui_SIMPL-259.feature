@ui
Feature: Applicant dataspace participant user access Public Dataspace Onboarding Site - access denied
  UI criteria of SIMPL-259. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-259_AC1 @D3
  Scenario: SIMPL-259 AC1 Given that I am a user of an applicant dataspace participant without any account in the dataspa
    # Decision override (D66): / is public; only the portal pages start the Keycloak login.
    # Given that I am a user of an applicant dataspace participant without any account in
    # the dataspace governance authority, when I attempt to access the Public Dataspace
    # Onboarding Site, I should be redirected to the keycloak login page configured into
    # the dataspace governance authority agent (Tier 1).
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    Then the Keycloak login page is shown

  @ui @AC_SIMPL-259_AC2 @D3
  Scenario: SIMPL-259 AC2 Given that I am redirected to the keycloak login page, when I enter an invalid login credential
    # Given that I am redirected to the keycloak login page, when I enter an invalid login
    # credentials for the dataspace governance authority, I should not be authenticated
    # successfully.
    Given a visitor without a session opens the start page
    When the user clicks "Access the onboarding portal"
    And the user logs in on the Keycloak page as "nobody{RID}" with a wrong password
    Then the Keycloak login page is still shown with an error
