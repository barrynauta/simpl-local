@ui @SIMPL-255
Feature: SIMPL-255 [UI] Onboarding administration dashboard - access denied

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-255_AC1 @D66
  Scenario: SIMPL-255 AC1 A dataspace governance authority user accesses the keycloak login page for the public data
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      A dataspace governance authority user accesses the keycloak login page for the public dataspace onboarding site by clicking on the login button.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes Decision reading: Only the Keycloak login part is checked here; the external identity provider part is @manual (D66 amended).
      """

  @AC_SIMPL-255_AC1 @D66 @manual
  Scenario: SIMPL-255 AC1 external identity provider part, tested by hand (D66 amended)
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

  @AC_SIMPL-255_AC2
  Scenario: SIMPL-255 AC2 A dataspace governance authority user fills the login form composed of username and passwo
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      A dataspace governance authority user fills the login form composed of username and password
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-255_AC3
  Scenario: SIMPL-255 AC3 A dataspace governance authority user without T2IAAM role access to the administration pan
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      A dataspace governance authority user without T2IAAM role access to the administration panel of the Public Dataspace Onboarding Site is rejected.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
