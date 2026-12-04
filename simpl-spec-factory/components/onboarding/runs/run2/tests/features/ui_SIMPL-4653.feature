@ui
Feature: Applicant dataspace participant view all the documents attached to an onboarding request
  UI criteria of SIMPL-4653. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4653_AC1 @D10
  Scenario: SIMPL-4653 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logged in
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, logged in to the Public Dataspace Onboarding Site, navigating to the
    # onboarding request summary page, I should see a section on the page that displays
    # all the documents attached to the onboarding request.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Document A"
    And the page shows "sample.pdf"

  @ui @AC_SIMPL-4653_AC2 @D10
  Scenario: SIMPL-4653 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, logged in
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, logged in to the Public Dataspace Onboarding Site, wanting to download
    # a document, I should be able to click on a download link or button and download the
    # document to my local machine.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the download of the document "Document A" gives the content of the fixture "sample.pdf"

  @ui @AC_SIMPL-4653_AC3 @D10
  Scenario: SIMPL-4653 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, logged in
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, logged in to the Public Dataspace Onboarding Site, wanting to download
    # a document, the system should provide the document in its original format and with
    # its original contents.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the download of the document "Document A" gives the content of the fixture "sample.pdf"
    And the downloaded file is named "sample.pdf"
