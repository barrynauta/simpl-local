@ui
Feature: SIMPL-271 UI Onboarding administration dashboard for users without NOTARY role - access denied
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-271_AC1 @D27
  Scenario: SIMPL-271 AC1 Given that I am a dataspace governance authority user without the NOTARY role, when I atte
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user without the NOTARY role
      """
    When the UI user does
      """
      I attempt to access the administration dashboard of the Public Dataspace Onboarding Site
      """
    Then the UI shows
      """
      I should be redirected to the keycloak login page configured into my agent (Tier 1).
      """

  @ui @AC_SIMPL-271_AC2 @D27
  Scenario: SIMPL-271 AC2 Given that I am redirected to the keycloak login page, when I enter valid login credential
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am redirected to the keycloak login page
      """
    When the UI user does
      """
      I enter valid login credentials for my agent
      """
    Then the UI shows
      """
      I should be authenticated successfully.
      """

  @ui @AC_SIMPL-271_AC3 @D27
  Scenario: SIMPL-271 AC3 Given that I am authenticated successfully by my agent, when I attempt to access the admin
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am authenticated successfully by my agent
      """
    When the UI user does
      """
      I attempt to access the administration dashboard of the Public Dataspace Onboarding Site again
      """
    Then the UI shows
      """
      I should be denied access and presented with an "access denied" message, indicating that I do not have the necessary permissions to access the dashboard.
      """
