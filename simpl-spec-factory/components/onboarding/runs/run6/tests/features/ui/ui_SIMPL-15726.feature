@ui @SIMPL-15726
Feature: SIMPL-15726 [UI][IMPROVEMENT] Prevent Certificate Signing Request upload if credentials are already installed

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-15726_AC1
  Scenario: SIMPL-15726 AC1 GIVEN that I am logged in with the APPLICANT role And the participant agent associated wit
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role And the participant agent associated with my onboarding request has no installed credentials
      """
    When the UI user does
      """
      When I navigate to the approved onboarding request summary page
      """
    Then the UI shows
      """
      Then I should see an interface to upload or input a Certificate Signing Request (CSR) And the CSR input area and upload button are enabled
      """

  @AC_SIMPL-15726_AC2
  Scenario: SIMPL-15726 AC2 GIVEN that I am logged in with the APPLICANT role And the participant agent associated wit
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in with the APPLICANT role And the participant agent associated with my onboarding request has already installed an active credential
      """
    When the UI user does
      """
      When I view the onboarding request summary page
      """
    Then the UI shows
      """
      Then the CSR upload/input button is disabled And a message is displayed informing me that the credential is already installed
      """
