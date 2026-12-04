@ui
Feature: Governance Authority asks for a revision of the onboarding request to the Applicant
  UI criteria of SIMPL-6283. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-6283_AC1 @D7
  Scenario: SIMPL-6283 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I am viewing t
    # Given that I am a dataspace governance authority user with the NOTARY role, when I
    # am viewing the detailed information page for a specific onboarding request in the
    # onboarding administration dashboard, if the status is IN REVIEW there should be a
    # button "Request Revision".
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Request Revision" enabled

  @ui @AC_SIMPL-6283_AC2 @D7
  Scenario: SIMPL-6283 AC2 Given the presence of the "Request Revision" buttons, when I click on the button, the system sh
    # Given the presence of the "Request Revision" buttons, when I click on the button,
    # the system should prompt me to confirm the action before proceeding.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Request Revision"
    Then a confirmation dialog is shown
    And the onboarding request status is "IN_REVIEW"

  @ui @AC_SIMPL-6283_AC3 @D7
  Scenario: SIMPL-6283 AC3 Given that I confirm the action by clicking on the "Request Revision" button the system should
    # Given that I confirm the action by clicking on the "Request Revision" button the
    # system should process the action and update the status of the request accordingly.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Request Revision"
    And the user confirms the dialog
    Then the onboarding request "R" has the status "IN_PROGRESS"

  @ui @AC_SIMPL-6283_AC4 @D7
  Scenario: SIMPL-6283 AC4 Given that I have requested a revision, the system should provide clear feedback confirming the
    # Given that I have requested a revision, the system should provide clear feedback
    # confirming the action taken and display the updated status of the request on the
    # detailed information page.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Request Revision"
    And the user confirms the dialog
    Then the page shows the request status "In progress"

  @ui @AC_SIMPL-6283_AC5 @D7
  Scenario: SIMPL-6283 AC5 Given that the onboarding request is not in status IN REVIEW, the "Request Revision" button sho
    # Given that the onboarding request is not in status IN REVIEW, the "Request Revision"
    # button should be visibile but disabled
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Request Revision" disabled

  @ui @AC_SIMPL-6283_AC6 @D7
  Scenario: SIMPL-6283 AC6 Given that the onboarding request is not in status IN REVIEW the NOTARY cannot insert new comme
    # Decision override (D75): the applicant sees the badge 'Additional documents requested' next to the unchanged status.
    # Given that the onboarding request is not in status IN REVIEW the NOTARY cannot
    # insert new comments or request for new documents.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the comment box cannot be used
    When the user clicks "Documents"
    Then the control "additional document" is missing or disabled
