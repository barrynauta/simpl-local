@ui
Feature: Applicant dataspace participant user view "in progress" onboarding request
  UI criteria of SIMPL-263. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-263_AC1 @D28
  Scenario: SIMPL-263 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # Given that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding, when I navigate to the onboarding request status summary
    # page, I should see the onboarding request status summary page.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the detail of the onboarding request "R"

  @ui @AC_SIMPL-263_AC2 @D28
  Scenario: SIMPL-263 AC2 Given that I am viewing the onboarding request status summary page its status should be clearly
    # Decision override (D34, D28): 'Applicant email'; the D28 labels exactly.
    # Given that I am viewing the onboarding request status summary page its status should
    # be clearly displayed as "in progress".
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the request status "In progress"

  @ui @AC_SIMPL-263_AC3 @D28
  Scenario: SIMPL-263 AC3 Given that my onboarding request is marked as "in progress", when I click on the request detail
    # Given that my onboarding request is marked as "in progress", when I click on the
    # request details or a specific link associated with it, I should be able to view
    # additional information about the request, such as submission date.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows text matching "Request date.{0,5}\d"
