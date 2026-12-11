@ui @SIMPL-260
Feature: SIMPL-260 [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-260_AC1
  Scenario: SIMPL-260 AC1 Given that I am a user of an applicant dataspace participant with an account in the datasp
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user of an applicant dataspace participant with an account in the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into the dataspace governance authority agent (Tier 1).
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-260_AC2
  Scenario: SIMPL-260 AC2 Given that I am redirected to the keycloak login page, when I enter valid login credential
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am redirected to the keycloak login page, when I enter valid login credentials for the dataspace governance authority, I should be authenticated successfully.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-260_AC3
  Scenario: SIMPL-260 AC3 Given that I am authenticated successfully by the dataspace governance authority, when I a
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am authenticated successfully by the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site again, I should be granted access and directed to the onboarding procedure form.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
