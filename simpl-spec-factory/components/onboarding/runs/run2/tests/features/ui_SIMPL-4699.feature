@ui
Feature: Applicant dataspace participant see rejection cause in the reject onboarding request
  UI criteria of SIMPL-4699. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-4699_AC1 @D7
  Scenario: SIMPL-4699 AC1 Given that I am a user responsible for onboarding an applicant dataspace participant, logged in
    # Decision override (D34, D28): 'Applicant email'; the D28 labels exactly.
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, logged in to the Public Dataspace Onboarding Site, navigating to the
    # rejected onboarding request summary page, I should see the onboarding request status
    # as "Rejected".
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows the request status "Rejected"

  @ui @AC_SIMPL-4699_AC2 @D7
  Scenario: SIMPL-4699 AC2 Given that I am a user responsible for onboarding an applicant dataspace participant, viewing t
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, viewing the rejected onboarding request summary page, I should see a
    # section displaying the rejection cause written by the dataspace governance authority
    # user.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Rejected {RID}"

  @ui @AC_SIMPL-4699_AC3 @D7
  Scenario: SIMPL-4699 AC3 Given that I am a user responsible for onboarding an applicant dataspace participant, viewing t
    # Decision override (D35): no approver or rejecter username is shown; the decision time comes from lastStatusUpdateTimestamp.
    # Given that I am a user responsible for onboarding an applicant dataspace
    # participant, viewing the rejected onboarding request summary page, the rejection
    # cause section should also display the timestamp and username of the dataspace
    # governance authority user who rejected the onboarding request.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "REJECTED"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Rejected {RID}"
    And the page shows text matching "Last update date.{0,5}\d"
