@ui
Feature: SIMPL-259 UI Applicant dataspace participant user access Public Dataspace Onboarding Site - access denied
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-259_AC1 @D27
  Scenario: SIMPL-259 AC1 Given that I am a user of an applicant dataspace participant without any account in the da
    Given a visitor who is not signed in opens the UI
    And the UI situation is
      """
      Given that I am a user of an applicant dataspace participant without any account in the dataspace governance authority
      """
    When the UI user does
      """
      I attempt to access the Public Dataspace Onboarding Site
      """
    Then the UI shows
      """
      I should be redirected to the keycloak login page configured into the dataspace governance authority agent (Tier 1).
      """

  @ui @AC_SIMPL-259_AC2 @D27
  Scenario: SIMPL-259 AC2 Given that I am redirected to the keycloak login page, when I enter an invalid login crede
    Given a visitor who is not signed in opens the UI
    And the UI situation is
      """
      Given that I am redirected to the keycloak login page
      """
    When the UI user does
      """
      I enter an invalid login credentials for the dataspace governance authority
      """
    Then the UI shows
      """
      I should not be authenticated successfully.
      """
