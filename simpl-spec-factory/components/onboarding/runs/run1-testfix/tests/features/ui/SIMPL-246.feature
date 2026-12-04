@ui
Feature: SIMPL-246 UI Onboarding administration dashboard - access granted
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-246_AC1 @D27
  Scenario: SIMPL-246 AC1 A dataspace governance authority user accesses the login page for the public dataspace onb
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
      A dataspace governance authority user accesses the login page for the public dataspace onboarding site by clicking on the Keycloak login button.
      """

  @ui @AC_SIMPL-246_AC2 @D27
  Scenario: SIMPL-246 AC2 A dataspace governance authority user fills the login form composed of username and passwo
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
      A dataspace governance authority user fills the login form composed of username and password.
      """

  @ui @AC_SIMPL-246_AC3 @D27
  Scenario: SIMPL-246 AC3 A dataspace governance authority user, with the T2IAAM role, enters into the administratio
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
      A dataspace governance authority user, with the T2IAAM role, enters into the administration panel of the public dataspace onboarding site. (1)
      """
