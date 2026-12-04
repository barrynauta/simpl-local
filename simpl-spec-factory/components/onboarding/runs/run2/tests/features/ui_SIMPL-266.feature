@ui
Feature: Applicant dataspace participant user view "rejected" onboarding request
  UI criteria of SIMPL-266. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-266_AC1 @D28
  Scenario: SIMPL-266 AC1 See SIMPL-266/AC1
    # See SIMPL-266/AC1
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the detail of the onboarding request "R"

  @ui @AC_SIMPL-266_AC2 @D28
  Scenario: SIMPL-266 AC2 See SIMPL-266/AC2
    # Decision override (D34, D28): 'Applicant email'; the D28 labels exactly.
    # See SIMPL-266/AC2
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the request status "In review"
    Given the NOTARY has rejected the onboarding request with the cause "Rejected {RID}"
    When the user reloads the page
    Then the page shows the request status "Rejected"

  @ui @AC_SIMPL-266_AC3 @D28
  Scenario: SIMPL-266 AC3 See SIMPL-266/AC3
    # See SIMPL-266/AC3
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Rejected {RID}"
    And the page shows text matching "Last update date.{0,5}\d"
