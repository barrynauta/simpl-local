@ui @SIMPL-17945
Feature: SIMPL-17945 [UI][REFACTOR] Dataspace participant downloads credentials

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-17945_AC1
  Scenario: SIMPL-17945 AC1 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And the onboarding request I followed is approved And the CSR has been uploaded
      """
    When the UI user does
      """
      When I navigate to the onboarding request summary page
      """
    Then the UI shows
      """
      Then the page displays a "Download Credentials" button
      """

  @AC_SIMPL-17945_AC2
  Scenario: SIMPL-17945 AC2 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And that the onboarding request is approved
      """
    When the UI user does
      """
      When I click the "Download Credentials" button
      """
    Then the UI shows
      """
      Then the page should invoke the POST tier1/v2/participants/participantId/credentials API to retrieve the credential And the credential is downloaded
      """

  @AC_SIMPL-17945_AC3
  Scenario: SIMPL-17945 AC3 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And that the onboarding request is either pending or rejected, OR the CSR has not been uploaded
      """
    When the UI user does
      """
      When I view the onboarding request summary page
      """
    Then the UI shows
      """
      Then the "Download Credentials" button is disabled
      """

  @AC_SIMPL-17945_AC4
  Scenario: SIMPL-17945 AC4 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And that I click the "Download Credentials" button
      """
    When the UI user does
      """
      When the system successfully retrieves the credential through the API call
      """
    Then the UI shows
      """
      Then the credential file is downloaded And a success message is displayed to the user
      """
