@ui
Feature: SIMPL-260 UI Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-260_AC1 @D27
  Scenario: SIMPL-260 AC1 Given that I am a user of an applicant dataspace participant with an account in the datasp
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user of an applicant dataspace participant with an account in the dataspace governance authority
      """
    When the UI user does
      """
      I attempt to access the Public Dataspace Onboarding Site
      """
    Then the UI shows
      """
      I should be redirected to the keycloak login page configured into the dataspace governance authority agent (Tier 1).
      """

  @ui @AC_SIMPL-260_AC2 @D27
  Scenario: SIMPL-260 AC2 Given that I am redirected to the keycloak login page, when I enter valid login credential
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am redirected to the keycloak login page
      """
    When the UI user does
      """
      I enter valid login credentials for the dataspace governance authority
      """
    Then the UI shows
      """
      I should be authenticated successfully.
      """

  @ui @AC_SIMPL-260_AC3 @D27
  Scenario: SIMPL-260 AC3 Given that I am authenticated successfully by the dataspace governance authority, when I a
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am authenticated successfully by the dataspace governance authority
      """
    When the UI user does
      """
      I attempt to access the Public Dataspace Onboarding Site again
      """
    Then the UI shows
      """
      I should be granted access and directed to the onboarding procedure form.
      """
