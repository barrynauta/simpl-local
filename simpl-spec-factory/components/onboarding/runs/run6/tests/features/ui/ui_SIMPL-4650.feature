@ui @SIMPL-4650
Feature: SIMPL-4650 [UI] Applicant dataspace participant fill the request of more documents

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-4650_AC1
  Scenario: SIMPL-4650 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logg
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the onboarding request summary page of a request where a Dataspace Governance Authority user with Tier2 authorization operator role requested more documents for an onboarding request, I should see a section on the summary page that shows the document descriptions and the submission form for those documents.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4650_AC2
  Scenario: SIMPL-4650 AC2 Given that I am viewing the document descriptions and submission form, I should see a list
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the document descriptions and submission form, I should see a list of the documents requested by the Dataspace Governance Authority user, including the expected mime type and comment for each document.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4650_AC3
  Scenario: SIMPL-4650 AC3 Given that I am attempting to upload a document, the system should display only the docume
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am attempting to upload a document, the system should display only the documents that have the expected mime type, not permitting the upload of an unsupported document.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4650_AC4
  Scenario: SIMPL-4650 AC4 Given that I have successfully uploaded a document, the system should display that the doc
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I have successfully uploaded a document, the system should display that the document has been successfully uploaded by showing the upload date and the attachment name in the document upload section
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4650_AC5
  Scenario: SIMPL-4650 AC5 Given that I have uploaded all the required documents, I should be able to submit the docu
    Given "notary1" is signed in to the UI
    And the UI situation is
      """
      Given that I have uploaded all the required documents, I should be able to submit the documents for review by the Dataspace Governance Authority user.
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """

  @AC_SIMPL-4650_AC6
  Scenario: SIMPL-4650 AC6 Given that I am attempting to upload a document with the correct mime type and something g
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am attempting to upload a document with the correct mime type and something goes wrong during file upload, I should see an error message saying "Error uploading file, try again"
      """
    When the UI user does
      """
      follows the criterion above
      """
    Then the UI shows
      """
      the outcome that the criterion above describes
      """
