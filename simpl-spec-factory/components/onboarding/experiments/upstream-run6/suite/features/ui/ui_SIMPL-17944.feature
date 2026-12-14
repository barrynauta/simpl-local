@ui @SIMPL-17944
Feature: SIMPL-17944 [UI][REFACTOR] Applicant dataspace participant submits a credentials request

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-17944_AC1
  Scenario: SIMPL-17944 AC1 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user Whe
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user
      """
    When the UI user does
      """
      When I navigate to the approved onboarding request summary page
      """
    Then the UI shows
      """
      Then I should see a field to upload or input a valid CSR (Certificate Signing Request) in accordance with RFC 5967
      """

  @AC_SIMPL-17944_AC2
  Scenario: SIMPL-17944 AC2 GIVEN that I am uploading or inputting a CSR When I submit the CSR Then the page should in
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am uploading or inputting a CSR
      """
    When the UI user does
      """
      When I submit the CSR
      """
    Then the UI shows
      """
      Then the page should invoke the PUT tier1/v2/participants/ participantId/csr API with the CSR payload And the system should validate the CSR against the RFC 5967 standard
      """

  @AC_SIMPL-17944_AC3
  Scenario: SIMPL-17944 AC3 GIVEN that I upload or input an invalid CSR (e.g., malformed, incomplete, or non-compliant
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I upload or input an invalid CSR (e.g., malformed, incomplete, or non-compliant with RFC 5967)
      """
    When the UI user does
      """
      When I submit the CSR
      """
    Then the UI shows
      """
      Then the system should display an error message indicating that the CSR is invalid
      """

  @AC_SIMPL-17944_AC4
  Scenario: SIMPL-17944 AC4 GIVEN that I upload or input a valid CSR When the system validates it and the API call to
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I upload or input a valid CSR
      """
    When the UI user does
      """
      When the system validates it and the API call to PUT tier1/v2/participants/participantId/csr succeeds
      """
    Then the UI shows
      """
      Then I should see a confirmation message indicating that the CSR has been successfully processed
      """
