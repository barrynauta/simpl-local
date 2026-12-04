@ui
Feature: SIMPL-266 UI Applicant dataspace participant user view "rejected" onboarding request
  Generated from the live criteria by tools/gen_ui_features.py. Step 60 binds each
  scenario to the browser check of its criterion in support/ui_checks.py.

  @ui @AC_SIMPL-266_AC1 @D28 @D35
  Scenario: SIMPL-266 AC1 I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboardin
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding
      """
    When the UI user does
      """
      I navigate to the onboarding request status summary page
      """
    Then the UI shows
      """
      I should see the onboarding request status summary page.
      """

  @ui @AC_SIMPL-266_AC2 @D28 @D35
  Scenario: SIMPL-266 AC2 a dataspace governance authority user with NOTARY role has rejected my onboarding request
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      that a dataspace governance authority user with NOTARY role has rejected my onboarding request
      """
    When the UI user does
      """
      I refresh the onboarding request status summary page, the status of my request
      """
    Then the UI shows
      """
      should be updated to "rejected".
      """

  @ui @AC_SIMPL-266_AC3 @D28 @D35
  Scenario: SIMPL-266 AC3 my onboarding request is marked as "rejected", when I click on the request details or a sp
    Given "applicant1" is signed in to the UI
    And the UI situation is
      """
      that my onboarding request is marked as "rejected"
      """
    When the UI user does
      """
      I click on the request details or a specific link associated with it
      """
    Then the UI shows
      """
      I should be able to view additional information about the rejection reason provided by the approving authority user, and any relevant timestamps.
      """
