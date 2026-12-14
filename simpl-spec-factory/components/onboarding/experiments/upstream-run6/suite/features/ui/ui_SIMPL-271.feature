@ui @SIMPL-271
Feature: SIMPL-271 [UI] Onboarding administration dashboard for users without NOTARY role - access denied

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-271_AC1
  Scenario: SIMPL-271 AC1 Given that I am a dataspace governance authority user without the NOTARY role, when I atte
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a dataspace governance authority user without the NOTARY role, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into my agent (Tier 1).
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-271_AC2
  Scenario: SIMPL-271 AC2 Given that I am redirected to the keycloak login page, when I enter valid login credential
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am redirected to the keycloak login page, when I enter valid login credentials for my agent, I should be authenticated successfully.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-271_AC3
  Scenario: SIMPL-271 AC3 Given that I am authenticated successfully by my agent, when I attempt to access the admin
    Given "other1" is signed in to the UI
    And the UI situation is
      """
      Given that I am authenticated successfully by my agent, when I attempt to access the administration dashboard of the Public Dataspace Onboarding Site again, I should be denied access and presented with an "access denied" message, indicating that I do not have the necessary permissions to access the dashboard.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
