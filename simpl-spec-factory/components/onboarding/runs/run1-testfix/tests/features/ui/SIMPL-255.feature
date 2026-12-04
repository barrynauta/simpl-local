@ui
Feature: SIMPL-255 UI Onboarding administration dashboard - access denied
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-255_AC1 @D27
  Scenario: SIMPL-255 AC1 A dataspace governance authority user accesses the keycloak login page for the public data
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      A dataspace governance authority user accesses the keycloak login page for the public dataspace onboarding site by clicking on the login button.
      """

  @ui @AC_SIMPL-255_AC2 @D27
  Scenario: SIMPL-255 AC2 A dataspace governance authority user fills the login form composed of username and passwo
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      A dataspace governance authority user fills the login form composed of username and password
      """

  @ui @AC_SIMPL-255_AC3 @D27
  Scenario: SIMPL-255 AC3 A dataspace governance authority user without T2IAAM role access to the administration pan
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      (as the criterion states)
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      A dataspace governance authority user without T2IAAM role access to the administration panel of the Public Dataspace Onboarding Site is rejected.
      """
