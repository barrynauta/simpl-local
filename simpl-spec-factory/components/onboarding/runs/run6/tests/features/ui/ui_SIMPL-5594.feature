@ui @SIMPL-5594
Feature: SIMPL-5594 [UI] Dataspace participant downloads credentials

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-5594_AC1
  Scenario: SIMPL-5594 AC1 Given that the user is logged in to the Public Dataspace Onboarding Site and navigating th
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the user is logged in to the Public Dataspace Onboarding Site and navigating the onboarding request summary page
      """
    When the UI user does
      """
      when the onboarding request is approved, the Certificate Signing Request (CSR) has been uploaded and the participant's credentials have been renewed
      """
    Then the UI shows
      """
      then the page displays a "Download Credentials" button, allowing the user to download the credential
      """

  @AC_SIMPL-5594_AC3
  Scenario: SIMPL-5594 AC3 Given that the onboarding request is either pending or rejected, or the CSR has not been u
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the onboarding request is either pending or rejected, or the CSR has not been uploaded
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      then the "Download Credentials" button is not displayed on the onboarding request summary page.
      """

  @AC_SIMPL-5594_AC4
  Scenario: SIMPL-5594 AC4 Given that the user clicks the "Download Credentials" button, when the system successfully
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that the user clicks the "Download Credentials" button
      """
    When the UI user does
      """
      when the system successfully retrieves the credential
      """
    Then the UI shows
      """
      then the credential file is downloaded, and a success message is displayed to the user.
      """
