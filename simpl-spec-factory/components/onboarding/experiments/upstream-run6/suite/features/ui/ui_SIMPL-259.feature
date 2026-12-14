@ui @SIMPL-259
Feature: SIMPL-259 [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access denied

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-259_AC1
  Scenario: SIMPL-259 AC1 Given that I am a user of an applicant dataspace participant without any account in the da
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user of an applicant dataspace participant without any account in the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into the dataspace governance authority agent (Tier 1).
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-259_AC2
  Scenario: SIMPL-259 AC2 Given that I am redirected to the keycloak login page, when I enter an invalid login crede
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am redirected to the keycloak login page, when I enter an invalid login credentials for the dataspace governance authority, I should not be authenticated successfully.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
