@ui
Feature: Applicant dataspace participant user view "approved" onboarding request
  UI criteria of SIMPL-264. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-264_AC1 @D28
  Scenario: SIMPL-264 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onb
    # Given that I am logged in to the Public Dataspace Onboarding Site as a user
    # responsible for onboarding, when I navigate to the onboarding request status summary
    # page, I should see the onboarding request status summary page.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the detail of the onboarding request "R"

  @ui @AC_SIMPL-264_AC2 @D28
  Scenario: SIMPL-264 AC2 Given that a dataspace governance authority user with NOTARY role has approved my onboarding re
    # Decision override (D34, D28): 'Applicant email'; the D28 labels exactly.
    # Given that a dataspace governance authority user with NOTARY role has approved my
    # onboarding request, when I navigate into the onboarding request status summary page,
    # the status of my request should be updated to "approved".
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the request status "Approved"

  @ui @AC_SIMPL-264_AC3 @D28
  Scenario: SIMPL-264 AC3 Given that my onboarding request is marked as "approved", when I click on the request details o
    # Decision override (D35): no approver, rejecter or managing username is shown; the decision time comes from lastStatusUpdateTimestamp.
    # Given that my onboarding request is marked as "approved", when I click on the
    # request details or a specific link associated with it, I should be able to view
    # additional information about the approval process, such as the name and role of the
    # approving authority user, and any relevant timestamps.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows text matching "Last update date.{0,5}\d"
    And the page does not show "notary1"
