@ui
Feature: Onboarding request summary page
  UI criteria of SIMPL-4637. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4637_AC1 @D28
  Scenario: SIMPL-4637 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # Decision override (D18, D35): no CSR link and no credential download; no approving authority name.
    # Given that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding an applicant dataspace participant, when I navigate to
    # the onboarding request summary page, I should see the onboarding request summary
    # page with the following information: Participant type specified Status of the
    # onboarding request ("in progress", "approved", "rejected") Link to the CSR document,
    # if the onboarding request is approved and the user uploaded, with subject
    # information shown for better readability (nothing if is pending, rejected or the CSR
    # is not uploaded) Dataspace Authority username that manages the onboarding request
    # (if any) Last update date of the onboarding request The complete list of additional
    # documents: the ones requested during the onboarding request creation and
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Consumer"
    And the page shows the request status "In progress"
    And the page shows text matching "Last update date.{0,5}\d"
    And the page shows "Document A"
    And the page shows "sample.pdf"
    And the page does not show text matching "\bCSR\b"

  @ui @AC_SIMPL-4637_AC3 @D28
  Scenario: SIMPL-4637 AC3 Given that I am viewing the onboarding request summary page, if the onboarding request is rejec
    # Given that I am viewing the onboarding request summary page, if the onboarding
    # request is rejected, I should see the reason for the rejection.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Rejected {RID}"

  @ui @AC_SIMPL-4637_AC4 @D28
  Scenario: SIMPL-4637 AC4 Given that I am viewing the onboarding request summary page, I should see a text input field an
    # Decision override (D10): the applicant comments and uploads only while 'In progress'; the NOTARY comments only while 'In review'.
    # Given that I am viewing the onboarding request summary page, I should see a text
    # input field and a submit button to allow me to submit a rich text comment to trace
    # any communication related to the onboarding request.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the field "comment"
    And the field "comment" is editable

  @ui @AC_SIMPL-4637_AC5 @D28
  Scenario: SIMPL-4637 AC5 Given that I have submitted a comment, when I save the comment, I should see the comment displa
    # Given that I have submitted a comment, when I save the comment, I should see the
    # comment displayed below the onboarding request details with a timestamp.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user writes the comment "Applicant note {RID}"
    And the user sends the comment
    Then the comment "Applicant note {RID}" is shown with a timestamp
