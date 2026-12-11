@ui @SIMPL-17750
Feature: SIMPL-17750 [UI][IMPROVEMENT] Disable Download participant credential for APPLICANT once credential is installed

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-17750_AC1
  Scenario: SIMPL-17750 AC1 GIVEN I am authenticated with the APPLICANT role And the specified onboarding request belo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am authenticated with the APPLICANT role And the specified onboarding request belongs to the participant I onboarded And the participant's agent has no installed credentials
      """
    When the UI user does
      """
      When I view the onboarding request summary page
      """
    Then the UI shows
      """
      Then a Download credential button is enabled
      """

  @AC_SIMPL-17750_AC2
  Scenario: SIMPL-17750 AC2 GIVEN I am authenticated with the APPLICANT role And the specified participant is the one
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN I am authenticated with the APPLICANT role And the specified participant is the one I onboarded And the participant already has an installed (active) credential
      """
    When the UI user does
      """
      When I view the onboarding request summary page
      """
    Then the UI shows
      """
      Then the Download credential button is disabled (non-interactive) And on hover, a tooltip/message is displayed explaining that credentials cannot be downloaded once installed, as credential management is handled by the Dataspace Governance Authority
      """
