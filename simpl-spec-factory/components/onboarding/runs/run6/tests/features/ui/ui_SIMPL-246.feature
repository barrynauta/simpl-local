@ui @SIMPL-246
Feature: SIMPL-246 [UI] Onboarding administration dashboard - access granted

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-246_AC1 @D66
  Scenario: SIMPL-246 AC1 A dataspace governance authority user accesses the login page for the public dataspace onb
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      A dataspace governance authority user accesses the login page for the public dataspace onboarding site by clicking on the Keycloak login button.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes Decision reading: Only the Keycloak login part is checked here; the external identity provider part is @manual (D66 amended).
      """

  @AC_SIMPL-246_AC1 @D66 @manual
  Scenario: SIMPL-246 AC1 external identity provider part, tested by hand (D66 amended)
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      An external identity provider is linked to the realm.
      """
    When the UI user does
      """
      sign in through the external identity provider link
      """
    Then the UI shows
      """
      the outcome that the criterion above describes (external identity provider part only)
      """

  @AC_SIMPL-246_AC2
  Scenario: SIMPL-246 AC2 A dataspace governance authority user fills the login form composed of username and passwo
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      A dataspace governance authority user fills the login form composed of username and password.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-246_AC3
  Scenario: SIMPL-246 AC3 A dataspace governance authority user, with the T2IAAM role, enters into the administratio
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      A dataspace governance authority user, with the T2IAAM role, enters into the administration panel of the public dataspace onboarding site. (1) (1) As of 30/06/2025 The T2IAAM role can access only the pages to manage onboarding procedures /onboarding/administration/management/onboarding-procedures
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
