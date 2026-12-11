@ui @SIMPL-22408
Feature: SIMPL-22408 [UI][IMPROVEMENT] Dataspace participant downloads credentials

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-22408_AC1
  Scenario: SIMPL-22408 AC1 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And the onboarding request is approved And a CSR has been uploaded
      """
    When the UI user does
      """
      When I navigate to the onboarding request summary page
      """
    Then the UI shows
      """
      Then the page displays a “Download Credentials” button.
      """

  @AC_SIMPL-22408_AC2
  Scenario: SIMPL-22408 AC2 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And the onboarding request is approved And no credential is associated with the onboarding request And I am viewing the onboarding request summary page
      """
    When the UI user does
      """
      When I click the “Download Credentials” button
      """
    Then the UI shows
      """
      Then the page invokes POST /tier1/v2/participants/participantId/credentials to issue a new credential And the returned credentialId is stored on the onboarding request via PATCH /v1/onboardingRequests/onboardingRequestId.
      """

  @AC_SIMPL-22408_AC3
  Scenario: SIMPL-22408 AC3 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And the onboarding request summary page is displayed And a credential is already associated with the onboarding request
      """
    When the UI user does
      """
      When I click the “Download Credentials” button
      """
    Then the UI shows
      """
      Then the page invokes GET /credentials/credentialId And the credential content is retrieved using the stored identifier.
      """

  @AC_SIMPL-22408_AC4
  Scenario: SIMPL-22408 AC4 GIVEN that I have clicked the “Download Credentials” button And the credential content is
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I have clicked the “Download Credentials” button And the credential content is successfully retrieved via GET /credentials/credentialId
      """
    When the UI user does
      """
      When the download is initiated by the browser
      """
    Then the UI shows
      """
      Then the browser downloads the credential file 'certificate.pem' And a success message is displayed to the user.
      """

  @AC_SIMPL-22408_AC5
  Scenario: SIMPL-22408 AC5 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And the onboarding request is pending or rejected, OR the CSR has not been uploaded
      """
    When the UI user does
      """
      When I navigate to the onboarding request summary page
      """
    Then the UI shows
      """
      Then the “Download Credentials” button is not displayed.
      """

  @AC_SIMPL-22408_AC6
  Scenario: SIMPL-22408 AC6 GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user And I am viewing the onboarding request summary page
      """
    When the UI user does
      """
      When I click the “Download Credentials” button And any backend operation fails (credential issuance, onboarding request update, or credential retrieval)
      """
    Then the UI shows
      """
      Then an error message is displayed to the user And no credential file is downloaded.
      """
