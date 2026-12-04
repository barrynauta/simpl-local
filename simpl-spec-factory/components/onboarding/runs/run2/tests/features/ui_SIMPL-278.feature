@ui
Feature: Onboarding administration dashboard for NOTARY role - requests approval and rejection
  UI criteria of SIMPL-278. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-278_AC1 @D27
  Scenario: SIMPL-278 AC1 See SIMPL-278/AC1
    # See SIMPL-278/AC1
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the control "Approve" enabled
    And the page shows the control "Reject" enabled

  @ui @AC_SIMPL-278_AC2 @D27
  Scenario: SIMPL-278 AC2 See SIMPL-278/AC2
    # See SIMPL-278/AC2
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Approve"
    Then a confirmation dialog is shown
    And the onboarding request status is "IN_REVIEW"

  @ui @AC_SIMPL-278_AC3 @D27
  Scenario: SIMPL-278 AC3 See SIMPL-278/AC3
    # See SIMPL-278/AC3
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Approve"
    And the user confirms the dialog
    Then the onboarding request "R" has the status "APPROVED"
    And the page shows the request status "Approved"

  @ui @AC_SIMPL-278_AC4 @D27
  Scenario: SIMPL-278 AC4 See SIMPL-278/AC4
    # See SIMPL-278/AC4
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    And the user clicks "Reject"
    Then a confirmation dialog is shown
    And the onboarding request status is "IN_REVIEW"
