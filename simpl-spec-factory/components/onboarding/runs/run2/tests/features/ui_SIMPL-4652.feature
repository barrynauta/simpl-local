@ui
Feature: Dataspace Governace Authority view all the documents attached to an onboarding request
  UI criteria of SIMPL-4652. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4652_AC1 @D10
  Scenario: SIMPL-4652 AC1 Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific
    # Given that I am a dataspace governance authority user with the NOTARY role, viewing
    # a specific onboarding request information page, I should see a section on the page
    # that displays all the documents attached to the onboarding request.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the page shows "Document A"
    And the page shows "sample.pdf"

  @ui @AC_SIMPL-4652_AC2 @D10
  Scenario: SIMPL-4652 AC2 Given that I am a dataspace governance authority user with the NOTARY role, wanting to download
    # Given that I am a dataspace governance authority user with the NOTARY role, wanting
    # to download a document, I should be able to click on a download link or button and
    # download the document to my local machine.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the download of the document "Document A" gives the content of the fixture "sample.pdf"

  @ui @AC_SIMPL-4652_AC3 @D10
  Scenario: SIMPL-4652 AC3 Given that I am a dataspace governance authority user with the NOTARY role, wanting to download
    # Given that I am a dataspace governance authority user with the NOTARY role, wanting
    # to download a document, the system should provide the document in its original
    # format and with its original contents.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the download of the document "Document A" gives the content of the fixture "sample.pdf"
    And the downloaded file is named "sample.pdf"

  @ui @AC_SIMPL-4652_AC4 @D10
  Scenario: SIMPL-4652 AC4 Given that I am a dataspace governance authority user with the NOTARY role and I have finished
    # Given that I am a dataspace governance authority user with the NOTARY role and I
    # have finished reviewing a document, I should be able to update the onboarding
    # request status accordingly, write a new comment or ask for more documents.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Documents"
    Then the page shows the control "Approve" enabled
    And the page shows the control "Reject" enabled
    And the page shows the control "Request Revision" enabled
    And the page shows a control matching "additional document"
    And the page shows the field "comment"
