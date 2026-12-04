@ui
Feature: Applicant dataspace participant creates and submits an onboarding request
  UI criteria of SIMPL-5698. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-5698_AC1 @D14 @D9
  Scenario: SIMPL-5698 AC1 Given that the user responsible for onboarding an applicant dataspace participant is logged in
    # Given that the user responsible for onboarding an applicant dataspace participant is
    # logged in to the Public Dataspace Onboarding Site, and the UI for creating an
    # onboarding request is available, when the user selects a participant type, then the
    # UI dynamically fills the onboarding request form with the corresponding onboarding
    # procedure template related to the selected participant type.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user fills "contact email" with "ui-{RID}@example.org"
    And the user selects "Consumer" in "Participant type"
    And the user clicks "Submit"
    Then the page shows the detail of the newest onboarding request of "applicant1"
    And the page shows "Document A"
    And the page shows "Description of Document A"

  @ui @AC_SIMPL-5698_AC2 @D14 @D9
  Scenario: SIMPL-5698 AC2 Given that the user responsible for onboarding an applicant dataspace participant is logged in
    # Decision override (D9, D14, D10): create gives the 'In progress' detail; upload; separate submit; 'Missing mandatory documents' when a mandatory document is empty.
    # Given that the user responsible for onboarding an applicant dataspace participant is
    # logged in to the Public Dataspace Onboarding Site, and the UI for creating an
    # onboarding request is available, when the user selects a participant type and
    # submits the documents provided by the onboarding procedure template specification,
    # then the onboarding request is successfully created and stored in the Public
    # Dataspace Onboarding Site.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user fills "contact email" with "ui-{RID}@example.org"
    And the user selects "Consumer" in "Participant type"
    And the user clicks "Submit"
    Then the page shows the detail of the newest onboarding request of "applicant1"
    And the page shows the request status "In progress"
    When the user uploads the fixture "sample.pdf" to the document "Document A"
    And the user clicks "Submit"
    And the user confirms the dialog
    Then the onboarding request status becomes "IN_REVIEW"

  @ui @AC_SIMPL-5698_AC3 @D14 @D9
  Scenario: SIMPL-5698 AC3 Given that the user responsible for onboarding an applicant dataspace participant is logged in
    # Given that the user responsible for onboarding an applicant dataspace participant is
    # logged in to the Public Dataspace Onboarding Site, and the UI for creating an
    # onboarding request is available, when the user selects a participant type but does
    # not provide all the required documents specified by the onboarding procedure
    # template for the selected participant type, then the system does not allow to submit
    # the request.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the user cannot submit the onboarding request

  @ui @AC_SIMPL-5698_AC4 @D14 @D9
  Scenario: SIMPL-5698 AC4 Given that the user responsible for onboarding an applicant dataspace participant is logged in
    # Given that the user responsible for onboarding an applicant dataspace participant is
    # logged in to the Public Dataspace Onboarding Site, and the UI for creating an
    # onboarding request is available, when the user submits an onboarding request with
    # all the required documents specified by the onboarding procedure template for the
    # selected participant type, then the UI displays a confirmation message indicating
    # that the onboarding request has been successfully created and submitted.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Submit"
    And the user confirms the dialog
    Then the page shows text matching "submitted|success"

  @ui @AC_SIMPL-5698_AC5 @D14 @D9 @manual
  Scenario: SIMPL-5698 AC5 Given that the user responsible for onboarding an applicant dataspace participant is logged in
    # Decision override (Data (D21)): a participant type without a template is APPLICATION_PROVIDER after its template is deleted.
    # Given that the user responsible for onboarding an applicant dataspace participant is
    # logged in to the Public Dataspace Onboarding Site, and the UI for creating an
    # onboarding request is available, when the user selects a participant type but the
    # corresponding onboarding procedure template does not exist or there is an error
    # loading it, then the UI displays a message stating that "No onboarding procedure is
    # defined for the selected participant type at the moment," and the onboarding process
    # is halted, preventing the user from submitting the request.
    Given the criterion is checked by hand
