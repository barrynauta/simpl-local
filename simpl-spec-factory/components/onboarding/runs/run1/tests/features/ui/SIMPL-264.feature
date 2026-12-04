@ui
Feature: SIMPL-264 UI Applicant dataspace participant user view "approved" onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-264_AC1 @D28 @D35
  Scenario: SIMPL-264 AC1 Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible fo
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

  @ui @AC_SIMPL-264_AC2 @D28 @D35
  Scenario: SIMPL-264 AC2 Given that a dataspace governance authority user with NOTARY role has approved my onboardi
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that a dataspace governance authority user with NOTARY role has approved my onboarding request
      """
    When the UI user does
      """
      I navigate into the onboarding request status summary page, the status of my request
      """
    Then the UI shows
      """
      should be updated to "approved".
      """

  @ui @AC_SIMPL-264_AC3 @D28 @D35
  Scenario: SIMPL-264 AC3 Given that my onboarding request is marked as "approved", when I click on the request deta
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      Given that my onboarding request is marked as "approved"
      """
    When the UI user does
      """
      I click on the request details or a specific link associated with it
      """
    Then the UI shows
      """
      I should be able to view additional information about the approval process, such as the relevant timestamps (no name or role of the user who approved, D35).
      """
