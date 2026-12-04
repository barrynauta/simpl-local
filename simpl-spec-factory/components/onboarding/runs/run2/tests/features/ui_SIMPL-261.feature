@ui
Feature: User Responsible for Onboarding Completes the Onboarding Request Form
  UI criteria of SIMPL-261. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-261_AC1 @D9
  Scenario: SIMPL-261 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # Given that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding, when I access the predefined onboarding request form, I
    # should see all required fields clearly labeled and accessible.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    Then the page shows the fields "Organisation name, contact email, Participant type"
    And the field "Organisation name" is required
    And the field "Participant type" is required

  @ui @AC_SIMPL-261_AC2 @D9
  Scenario: SIMPL-261 AC2 Given that I am filling out the predefined onboarding request form, when I input valid informat
    # Decision override (D9, D14): the form only creates the request (status 'In progress') and shows its detail; documents are uploaded there; submit is a separate button; a submit without mandatory documents shows 'Missing mandatory documents'.
    # Given that I am filling out the predefined onboarding request form, when I input
    # valid information into all required fields and submit the form, the onboarding
    # request should be successfully submitted to the system.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user fills "contact email" with "ui-{RID}@example.org"
    And the user selects "Consumer" in "Participant type"
    And the user clicks "Submit"
    Then the page shows the detail of the newest onboarding request of "applicant1"
    And the page shows the request status "In progress"
    And the user cannot submit the onboarding request
    When the user uploads the fixture "sample.pdf" to the document "Document A"
    And the user clicks "Submit"
    And the user confirms the dialog
    Then the onboarding request status becomes "IN_REVIEW"

  @ui @AC_SIMPL-261_AC3 @D9
  Scenario: SIMPL-261 AC3 Given that I have submitted the onboarding request form successfully, when the submission proce
    # Given that I have submitted the onboarding request form successfully, when the
    # submission process is complete, I should be redirected automatically to the
    # application status summary page.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Submit"
    And the user confirms the dialog
    Then the page shows the detail of the onboarding request "R"
    And the page shows the request status "In review"

  @ui @AC_SIMPL-261_AC4 @D9
  Scenario: SIMPL-261 AC4 Given that I am redirected to the application status summary page after submitting the onboardi
    # Given that I am redirected to the application status summary page after submitting
    # the onboarding request form, I should see the newly submitted request listed with
    # relevant details, confirming that it has been successfully recorded in the system.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Submit"
    And the user confirms the dialog
    Then the page shows the detail of the onboarding request "R"
    And the page shows "Consumer"
    And the page shows "contact-{RID}@example.org"
    And the page shows the request status "In review"
