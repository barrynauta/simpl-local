@ui
Feature: SIMPL-263 UI Applicant dataspace participant user view "in progress" onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-263_AC1 @D28
  Scenario: SIMPL-263 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding
      """
    When the UI user does
      """
      I navigate to the onboarding request status summary page
      """
    Then the UI shows
      """
      I should see the onboarding request status summary page.
      """

  @ui @AC_SIMPL-263_AC2 @D28
  Scenario: SIMPL-263 AC2 Given that I am viewing the onboarding request status summary page its status should be cl
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that I am viewing the onboarding request status summary page its status
      """
    When the UI user does
      """
      (as the criterion states)
      """
    Then the UI shows
      """
      should be clearly displayed as "in progress".
      """

  @ui @AC_SIMPL-263_AC3 @D28
  Scenario: SIMPL-263 AC3 Given that my onboarding request is marked as "in progress", when I click on the request d
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that my onboarding request is marked as "in progress"
      """
    When the UI user does
      """
      I click on the request details or a specific link associated with it
      """
    Then the UI shows
      """
      I should be able to view additional information about the request, such as submission date.
      """
