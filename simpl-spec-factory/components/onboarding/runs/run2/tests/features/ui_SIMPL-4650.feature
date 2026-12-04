@ui
Feature: Applicant dataspace participant fill the request of more documents
  UI criteria of SIMPL-4650. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4650_AC1 @D10
  Scenario: SIMPL-4650 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logged in
    # Decision override (D10, D25): comments only in the D10 windows; plain text, markup shown literally.
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, logged in to the Public Dataspace Onboarding Site, navigating to the
    # onboarding request summary page of a request where a Dataspace Governance Authority
    # user with Tier2 authorization operator role requested more documents for an
    # onboarding request, I should see a section on the summary page that shows the
    # document descriptions and the submission form for those documents.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Extra {RID}"
    And the document "Extra {RID}" has an enabled file input

  @ui @AC_SIMPL-4650_AC2 @D10
  Scenario: SIMPL-4650 AC2 Given that I am viewing the document descriptions and submission form, I should see a list of t
    # Given that I am viewing the document descriptions and submission form, I should see
    # a list of the documents requested by the Dataspace Governance Authority user,
    # including the expected mime type and comment for each document.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the document "Extra {RID}" shows "application/pdf"

  @ui @AC_SIMPL-4650_AC3 @D10
  Scenario: SIMPL-4650 AC3 Given that I am attempting to upload a document, the system should display only the documents t
    # Given that I am attempting to upload a document, the system should display only the
    # documents that have the expected mime type, not permitting the upload of an
    # unsupported document.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the document "Extra {RID}" accepts only "application/pdf" files

  @ui @AC_SIMPL-4650_AC4 @D10
  Scenario: SIMPL-4650 AC4 Given that I have successfully uploaded a document, the system should display that the document
    # Given that I have successfully uploaded a document, the system should display that
    # the document has been successfully uploaded by showing the upload date and the
    # attachment name in the document upload section
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user uploads the fixture "sample.pdf" to the document "Extra {RID}"
    Then the document "Extra {RID}" shows "sample.pdf"
    And the document "Extra {RID}" shows text matching "\d{1,4}[/.-]\d{1,2}[/.-]\d{1,4}"

  @ui @AC_SIMPL-4650_AC5 @D10
  Scenario: SIMPL-4650 AC5 Given that I have uploaded all the required documents, I should be able to submit the documents
    # Given that I have uploaded all the required documents, I should be able to submit
    # the documents for review by the Dataspace Governance Authority user.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user uploads the fixture "sample.pdf" to the document "Extra {RID}"
    Then the document "Extra {RID}" shows "sample.pdf"
    When the user clicks "Submit"
    And the user confirms the dialog
    Then the onboarding request status becomes "IN_REVIEW"

  @ui @AC_SIMPL-4650_AC6 @D10
  Scenario: SIMPL-4650 AC6 Given that I am attempting to upload a document with the correct mime type and something goes w
    # Given that I am attempting to upload a document with the correct mime type and
    # something goes wrong during file upload, I should see an error message saying "Error
    # uploading file, try again"
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Extra {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the API call "PATCH /v1/onboardingRequests/*/documents" fails with status 500
    And the user uploads the fixture "sample.pdf" to the document "Extra {RID}"
    Then the page shows "Error uploading file, try again"
