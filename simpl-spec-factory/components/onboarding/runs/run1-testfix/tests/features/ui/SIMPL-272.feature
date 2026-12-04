@ui
Feature: SIMPL-272 UI Onboarding administration dashboard for users with NOTARY role - access granted
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-272_AC1 @D27
  Scenario: SIMPL-272 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I attempt
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user with the NOTARY role
      """
    When the UI user does
      """
      I attempt to access the administration dashboard of the Public Dataspace Onboarding Site
      """
    Then the UI shows
      """
      I should be redirected to the keycloak login page configured into my agent (Tier 1).
      """

  @ui @AC_SIMPL-272_AC2 @D27
  Scenario: SIMPL-272 AC2 Given that I am redirected to the keycloak login page, when I enter valid login credential
    Given "notary1" is signed in to the UI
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

  @ui @AC_SIMPL-272_AC3 @D27
  Scenario: SIMPL-272 AC3 Given that I am authenticated successfully by my agent, when I attempt to access the admin
    Given "notary1" is signed in to the UI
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
      I should be granted access and directed to the main page or dashboard of the administration area.
      """
